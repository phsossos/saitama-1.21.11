package com.saitama.tsb;

import com.saitama.tsb.ability.DeathCounterAbility;
import com.saitama.tsb.ability.TimeShifter;
import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.combat.TaskScheduler;
import com.saitama.tsb.command.SaitamaCommands;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.destruction.BlockDestructionManager;
import com.saitama.tsb.entity.ModEntities;
import com.saitama.tsb.entity.TideEntity;
import com.saitama.tsb.item.ModItems;
import com.saitama.tsb.network.SaitamaNetwork;
import com.saitama.tsb.particle.ModParticles;
import com.saitama.tsb.progression.SaitamaProgression;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fabric entrypoint. Game logic remains server-authoritative. */
public final class SaitamaTSB implements ModInitializer {
    public static final String MOD_ID = "saitama_tsb";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        SaitamaConfig.load();
        SaitamaProgression.load();
        ModEntities.register();
        ModParticles.register();
        ModItems.register();
        SaitamaNetwork.registerCommon();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                SaitamaCommands.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            TaskScheduler.tick();
            com.saitama.tsb.combat.GiantFistManager.tick();
            TimeShifter.tick(server);
            BlockDestructionManager.tick(server);
            AwakeningManager.tick(server);
            SaitamaProgression.tick(server);
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            TimeShifter.clear();
            com.saitama.tsb.combat.GiantFistManager.clear();
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (handler.player instanceof ServerPlayer player
                    && SaitamaConfig.I.enableSaitamaMode && SaitamaProgression.isPowered(player)) {
                AwakeningManager.enable(player);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                SaitamaProgression.onRespawn(newPlayer));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                AwakeningManager.remove(handler.player));

        // Fabric's living-entity events replace the Forge damage/death event bus.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player)) return true;
            if (TideEntity.isProtected(player)
                    && !source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) return false;
            if (com.saitama.tsb.combat.DefenseManager.absorbs(player, source)) return false;
            return !(DeathCounterAbility.tryCounter(player, source)
                    || com.saitama.tsb.ability.KjAbilities.tryCounter(player, source)
                    || com.saitama.tsb.ability.TideAbilities.tryCounter(player, source));
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (!AwakeningManager.ownHit && source.getEntity() instanceof ServerPlayer player && entity != player) {
                AwakeningManager.addDamage(player, damageTaken);
            }
        });

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, damageAmount) -> {
            if (entity instanceof ServerPlayer player) AwakeningManager.onDeath(player);
            if (entity instanceof Mob mob && source.getEntity() instanceof ServerPlayer killer) {
                SaitamaProgression.onMobKilled(mob, killer);
            }
            return true;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, target, hitResult) -> {
            if (!world.isClientSide && player instanceof ServerPlayer serverPlayer) {
                AwakeningData data = AwakeningManager.peek(serverPlayer);
                if (data != null && data.enabled) return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        LOGGER.info("Saitama The Strongest Battlegrounds loaded for Fabric 1.21.11");
    }
}
