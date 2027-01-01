package com.saitama.tsb.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.progression.SaitamaProgression;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

import java.util.Collection;

public final class SaitamaCommands {
    private static final int MAX_XP_GRANT = 2_000_000_000;   // one command can reach level 10000

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> addXp = Commands.literal("add")
                .requires(source -> source.hasPermission(2));

        // /saitama xp add 500 — grant XP to the command sender.
        addXp.then(Commands.argument("amount", IntegerArgumentType.integer(1, MAX_XP_GRANT))
                .executes(c -> {
                    ServerPlayer target = c.getSource().getPlayerOrException();
                    int amount = IntegerArgumentType.getInteger(c, "amount");
                    SaitamaProgression.addExperience(target, amount);
                    c.getSource().sendSuccess(() -> Component.literal("Added " + amount + " Saitama XP to " + target.getName().getString()), false);
                    return 1;
                }));

        // /saitama xp add @a 500 — grant XP to one or more players.
        addXp.then(Commands.argument("targets", EntityArgument.players())
                .then(Commands.argument("amount", IntegerArgumentType.integer(1, MAX_XP_GRANT))
                        .executes(c -> {
                            Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "targets");
                            int amount = IntegerArgumentType.getInteger(c, "amount");
                            for (ServerPlayer target : targets) {
                                SaitamaProgression.addExperience(target, amount);
                            }
                            c.getSource().sendSuccess(() -> Component.literal("Added " + amount + " Saitama XP to " + targets.size() + " player(s)."), false);
                            return targets.size();
                        })));

        LiteralArgumentBuilder<CommandSourceStack> xp = Commands.literal("xp").then(addXp);

        d.register(Commands.literal("saitama")
                .then(Commands.literal("trieu").requires(src -> src.hasPermission(2))
                        .then(Commands.literal("spawn").executes(c -> spawnTide(c.getSource().getPlayerOrException())))
                        .then(Commands.literal("remove").executes(c -> removeTide(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("kjboss").requires(src -> src.hasPermission(2))
                        .then(Commands.literal("spawn").executes(c -> spawnKjBoss(c.getSource().getPlayerOrException())))
                        .then(Commands.literal("remove").executes(c -> removeKjBoss(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("character")
                        .then(Commands.literal("saitama").executes(c -> character(c.getSource().getPlayerOrException(), false)))
                        .then(Commands.literal("kj").executes(c -> character(c.getSource().getPlayerOrException(), true)))
                        .then(Commands.literal("trieu").executes(c -> tideCharacter(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("enable").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (!SaitamaConfig.I.enableSaitamaMode) {
                        c.getSource().sendFailure(Component.literal("Saitama Mode is disabled in the server config"));
                        return 0;
                    }
                    SaitamaProgression.setPowered(p, true);
                    AwakeningManager.enable(p);
                    c.getSource().sendSuccess(() -> Component.literal("Saitama Mode enabled"), false);
                    return 1;
                }))
                .then(Commands.literal("disable").executes(c -> {
                    SaitamaProgression.setPowered(c.getSource().getPlayerOrException(), false);
                    AwakeningManager.disable(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.literal("Saitama Mode disabled"), false);
                    return 1;
                }))
                .then(Commands.literal("stats").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    int level = SaitamaProgression.getLevel(p);
                    int needed = SaitamaProgression.getXpToNext(p);
                    String xpText = needed == 0 ? "MAX LEVEL" : SaitamaProgression.getXp(p) + " / " + needed + " XP";
                    c.getSource().sendSuccess(() -> Component.literal("Saitama Lv." + level + " | " + xpText
                            + " | Mob KOs: " + SaitamaProgression.getKills(p)
                            + " | Iron Hearts: " + SaitamaProgression.getIronHearts(p)
                            + " (+5 armor each)"), false);
                    return 1;
                }))
                .then(xp)
                .then(Commands.literal("reset").executes(c -> {
                    AwakeningManager.reset(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.literal("Saitama state reset"), false);
                    return 1;
                })));
    }

    private static int spawnTide(ServerPlayer p) {
        var level = p.serverLevel();
        var boss = com.saitama.tsb.entity.ModEntities.LAM_TRIEU.get().create(level);
        if (boss == null) return 0;
        var look = p.getViewVector(1f);
        var flat = new net.minecraft.world.phys.Vec3(look.x, 0, look.z).normalize().scale(5);
        boss.moveTo(p.getX() + flat.x, p.getY(), p.getZ() + flat.z, p.getYRot() + 180f, 0f);
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()),
                net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
        level.addFreshEntity(boss);
        return 1;
    }

    private static int removeTide(ServerPlayer p) {
        var all = p.serverLevel().getEntitiesOfClass(com.saitama.tsb.entity.TideEntity.class, p.getBoundingBox().inflate(256),
                e -> !(e instanceof com.saitama.tsb.entity.KjBossEntity));
        all.forEach(net.minecraft.world.entity.Entity::discard);
        return all.size();
    }

    private static int spawnKjBoss(ServerPlayer p) {
        var level = p.serverLevel();
        var boss = com.saitama.tsb.entity.ModEntities.KJ_BOSS.get().create(level);
        if (boss == null) return 0;
        var look = p.getViewVector(1f);
        var flat = new net.minecraft.world.phys.Vec3(look.x, 0, look.z).normalize().scale(5);
        boss.moveTo(p.getX() + flat.x, p.getY(), p.getZ() + flat.z, p.getYRot() + 180f, 0f);
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()),
                net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
        level.addFreshEntity(boss);
        return 1;
    }

    private static int removeKjBoss(ServerPlayer p) {
        var all = p.serverLevel().getEntitiesOfClass(com.saitama.tsb.entity.KjBossEntity.class, p.getBoundingBox().inflate(256));
        all.forEach(net.minecraft.world.entity.Entity::discard);
        return all.size();
    }

    private static int tideCharacter(ServerPlayer p) {
        if (!com.saitama.tsb.config.SaitamaConfig.I.enableSaitamaMode) return 0;
        SaitamaProgression.setTide(p, true);
        SaitamaProgression.setPowered(p, true);
        AwakeningManager.reset(p);
        AwakeningManager.enable(p);
        p.displayClientMessage(Component.literal("Character: Lam Tri\u1ec1u"), true);
        return 1;
    }

    private static int character(ServerPlayer p, boolean kj) {
        if (!com.saitama.tsb.config.SaitamaConfig.I.enableSaitamaMode) return 0;
        SaitamaProgression.setKj(p, kj);
        SaitamaProgression.setTide(p, false);
        SaitamaProgression.setPowered(p, true);
        AwakeningManager.reset(p);
        AwakeningManager.enable(p);
        p.displayClientMessage(Component.literal("Character: " + (kj ? "KJ" : "Saitama")), true);
        return 1;
    }
}
