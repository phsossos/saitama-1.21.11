package com.saitama.tsb.progression;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.saitama.tsb.SaitamaTSB;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Persistent XP/level progression, plus an Iron Heart (+5 armor) every 10 levels. */
public final class SaitamaProgression {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type STORE_TYPE = new TypeToken<Map<String, Progress>>() {}.getType();
    private static final Map<String, Progress> DATA = new HashMap<>();
    private static final Map<ServerPlayer, Integer> APPLIED_LEVELS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> APPLIED_IRON_HEARTS = new WeakHashMap<>();

    private static final UUID HEALTH_ID = UUID.nameUUIDFromBytes("saitama_tsb:progression_health".getBytes(StandardCharsets.UTF_8));
    private static final UUID SPEED_ID = UUID.nameUUIDFromBytes("saitama_tsb:progression_speed".getBytes(StandardCharsets.UTF_8));
    private static final UUID JUMP_ID = UUID.nameUUIDFromBytes("saitama_tsb:progression_jump".getBytes(StandardCharsets.UTF_8));
    private static final UUID ATTACK_ID = UUID.nameUUIDFromBytes("saitama_tsb:progression_attack_damage".getBytes(StandardCharsets.UTF_8));
    private static final UUID IRON_HEART_ARMOR_ID = UUID.nameUUIDFromBytes("saitama_tsb:iron_heart_armor".getBytes(StandardCharsets.UTF_8));

    private static Path saveFile;
    private static boolean loaded;

    private SaitamaProgression() {}

    public static void load() {
        if (loaded) return;
        saveFile = FMLPaths.CONFIGDIR.get().resolve("saitama_progression.json");
        try {
            if (Files.exists(saveFile)) {
                Map<String, Progress> parsed = GSON.fromJson(Files.readString(saveFile), STORE_TYPE);
                if (parsed != null) DATA.putAll(parsed);
            }
        } catch (Exception e) {
            SaitamaTSB.LOGGER.error("Could not load Saitama progression; starting with empty progression data", e);
            DATA.clear();
        }
        DATA.values().removeIf(progress -> progress == null);
        DATA.values().forEach(SaitamaProgression::normalize);
        loaded = true;
    }

    /** Called every server tick; weak maps also detect freshly respawned player objects. */
    public static void tick(MinecraftServer server) {
        ensureLoaded();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            int level = getLevel(player);
            Integer applied = APPLIED_LEVELS.get(player);
            if (applied == null || applied != level) {
                applyStats(player);
                APPLIED_LEVELS.put(player, level);
                AwakeningManager.sync(player);
            }
            applyJumpBoost(player, level);
            refreshIronHearts(player, true);
        }
    }

    /**
     * A respawned player reuses the old entity id, and entity equality is by id, so the caches below
     * would treat it as already set up. Forget it, re-apply every level bonus and refill health.
     */
    public static void onRespawn(ServerPlayer player) {
        ensureLoaded();
        APPLIED_LEVELS.remove(player);
        APPLIED_IRON_HEARTS.remove(player);
        applyStats(player);
        APPLIED_LEVELS.put(player, getLevel(player));
        refreshIronHearts(player, false);
        player.setHealth(player.getMaxHealth());
        AwakeningManager.sync(player);
    }

    public static void onMobKilled(Mob mob, ServerPlayer killer) {
        ensureLoaded();
        if (!SaitamaConfig.I.enableProgression || killer == null || !killer.isAlive()) return;

        Progress progress = get(killer);
        int gained = Math.max(8, Math.min(80, 10 + Math.round(mob.getMaxHealth() * 0.85f)));
        if (progress.kills < Integer.MAX_VALUE) progress.kills++;
        grantExperience(killer, gained, true);
    }

    /** Adds Saitama XP directly. Used by operator commands and mob-kill rewards. */
    public static int addExperience(ServerPlayer player, int amount) {
        if (player == null || amount <= 0) return 0;
        return grantExperience(player, amount, true);
    }

    private static int grantExperience(ServerPlayer player, int amount, boolean notify) {
        ensureLoaded();
        Progress progress = get(player);
        int oldLevel = progress.level;
        if (!SaitamaConfig.I.enableProgression || progress.level >= SaitamaConfig.I.progressionMaxLevel) {
            save();
            if (notify) player.displayClientMessage(Component.literal("Saitama progression is disabled or already at max level."), true);
            return 0;
        }

        int gained = Math.max(0, Math.min(amount, 2_000_000_000));
        long total = (long) progress.xp + gained;
        progress.xp = (int) Math.min(Integer.MAX_VALUE, total);
        while (progress.level < SaitamaConfig.I.progressionMaxLevel) {
            int needed = xpToNext(progress.level);
            if (progress.xp < needed) break;
            progress.xp -= needed;
            progress.level++;
        }
        if (progress.level >= SaitamaConfig.I.progressionMaxLevel) {
            progress.level = SaitamaConfig.I.progressionMaxLevel;
            progress.xp = 0;
        }

        applyStats(player);
        APPLIED_LEVELS.put(player, progress.level);
        refreshIronHearts(player, true);
        save();
        AwakeningManager.sync(player);

        if (notify) {
            player.displayClientMessage(Component.literal("+" + gained + " Saitama XP  |  Lv. " + progress.level), true);
            if (progress.level > oldLevel) {
                player.displayClientMessage(Component.literal("SAITAMA LEVEL UP!  Lv. " + oldLevel + " → " + progress.level), false);
            }
        }
        return progress.level - oldLevel;
    }

    public static int getLevel(ServerPlayer player) {
        Progress p = get(player);
        return Math.max(1, Math.min(SaitamaConfig.I.progressionMaxLevel, p.level));
    }

    /** Saitama power obtained from the serum (or command); saved across restarts. */
    public static boolean isPowered(ServerPlayer player) { return get(player).powered; }

    public static void setPowered(ServerPlayer player, boolean powered) {
        get(player).powered = powered;
        save();
    }

    public static boolean isKj(ServerPlayer player) { return get(player).kj; }

    public static void setKj(ServerPlayer player, boolean kj) {
        get(player).kj = kj;
        if (kj) get(player).tide = false;
        save();
    }

    public static boolean isTide(ServerPlayer player) { return get(player).tide; }

    /** Lam Trieu is the third character; choosing that one clears KJ. */
    public static void setTide(ServerPlayer player, boolean tide) {
        get(player).tide = tide;
        if (tide) get(player).kj = false;
        save();
    }

    public static int getXp(ServerPlayer player) { return get(player).xp; }

    public static int getXpToNext(ServerPlayer player) {
        return getLevel(player) >= SaitamaConfig.I.progressionMaxLevel ? 0 : xpToNext(getLevel(player));
    }

    public static int getKills(ServerPlayer player) { return get(player).kills; }

    /** One Iron Heart is earned every 10 levels and grants +5 armor. */
    public static int getIronHearts(ServerPlayer player) {
        return SaitamaConfig.I.enableProgression ? getLevel(player) / 10 : 0;
    }

    /** Damage reduction standing in for level armor beyond vanilla's 30-point cap. */
    public static float armorOverflowReduction(ServerPlayer player) {
        double excess = Math.max(0, getIronHearts(player) * 5 - 30);
        return (float) Math.min(0.6, excess * SaitamaConfig.I.armorOverflowReductionPerPoint);
    }

    public static double damageMultiplier(ServerPlayer player) {
        if (!SaitamaConfig.I.enableProgression) return 1.0;
        return 1.0 + (getLevel(player) - 1) * SaitamaConfig.I.progressionDamagePerLevel;
    }

    private static int xpToNext(int level) {
        return Math.max(1, SaitamaConfig.I.progressionBaseXp + (level - 1) * SaitamaConfig.I.progressionXpPerLevel);
    }

    private static Progress get(ServerPlayer player) {
        ensureLoaded();
        return DATA.computeIfAbsent(player.getUUID().toString(), key -> new Progress());
    }

    private static void applyStats(ServerPlayer player) {
        boolean enabled = SaitamaConfig.I.enableProgression;
        int level = enabled ? getLevel(player) : 1;
        int gainedLevels = Math.max(0, level - 1);

        applyModifier(player.getAttribute(Attributes.MAX_HEALTH), HEALTH_ID,
                gainedLevels * SaitamaConfig.I.progressionHealthPerLevel, AttributeModifier.Operation.ADDITION);
        // speed stops growing at level 300: any faster is unsteerable
        applyModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_ID,
                Math.min(gainedLevels, 299) * SaitamaConfig.I.progressionSpeedPerLevel, AttributeModifier.Operation.MULTIPLY_TOTAL);
        applyModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), ATTACK_ID,
                gainedLevels * 0.15, AttributeModifier.Operation.ADDITION);

        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) player.setHealth(Math.min((float) health.getValue(), player.getHealth() + 1.0f));
        applyJumpBoost(player, level);
    }

    /** Recalculates Iron Hearts if max health crosses a 100-point threshold. */
    private static void refreshIronHearts(ServerPlayer player, boolean announce) {
        int count = getIronHearts(player);
        Integer previous = APPLIED_IRON_HEARTS.get(player);
        if (previous != null && previous == count) return;

        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(IRON_HEART_ARMOR_ID);
            if (count > 0) {
                armor.addPermanentModifier(new AttributeModifier(
                        IRON_HEART_ARMOR_ID, "saitama_iron_heart", count * 5.0, AttributeModifier.Operation.ADDITION));
            }
        }
        APPLIED_IRON_HEARTS.put(player, count);

        if (announce && previous != null && count > previous) {
            announceIronHeart(player, count - previous);
        }
        if (previous != null) AwakeningManager.sync(player);
    }

    private static void announceIronHeart(ServerPlayer player, int gained) {
        ServerLevel world = player.serverLevel();
        Vec3 center = player.position().add(0, 1.0, 0);
        EffectPackets.title(player, "IRON HEART AWAKENED!  x" + gained, true);
        EffectPackets.flash(player, 0.45f, 10);
        EffectPackets.shakeNear(world, center, 0.9f, 22);
        SaitamaParticleManager.ring(world, center, 2.2, 64, ParticleTypes.END_ROD, 0.8);
        SaitamaParticleManager.ring(world, center.add(0, 0.8, 0), 3.6, 72, ParticleTypes.ENCHANTED_HIT, 0.6);
        SaitamaParticleManager.burst(world, ParticleTypes.HEART, center, 18, 1.2, 1.2, 1.2, 0.12);
        SaitamaParticleManager.burst(world, ParticleTypes.CRIT, center, 30, 1.0, 1.5, 1.0, 0.22);
        SaitamaParticleManager.sound(world, center, ModSounds.THUNDER, 1.0f, 1.35f);
        player.displayClientMessage(Component.literal("IRON HEART formed! +" + (gained * 5) + " armor. One Iron Heart per 10 levels."), false);
    }

    /** Jump Boost is used as a fallback that actually affects vanilla jump physics. */
    /** Level armor: the share of incoming damage (0..0.9) that this level shrugs off. */
    public static float levelDefense(int level) {
        double half = SaitamaConfig.I.levelDefenseHalfLevel;
        if (half <= 0 || !SaitamaConfig.I.enableProgression) return 0f;
        return (float) Math.min(0.9, level / (level + half));
    }

    private static void applyJumpBoost(ServerPlayer player, int level) {
        if (SaitamaConfig.I.enableChargedJump && isPowered(player)) {      // the jump bar replaces the permanent boost
            MobEffectInstance old = player.getEffect(MobEffects.JUMP);
            if (old != null && old.isAmbient() && old.getDuration() > 20 * 60 * 60) player.removeEffect(MobEffects.JUMP);
            return;
        }
        if (!SaitamaConfig.I.enableProgression || level < 10) return;
        int amplifier = Math.min(3, (level - 10) / 25);
        MobEffectInstance current = player.getEffect(MobEffects.JUMP);
        if (current == null || current.getAmplifier() < amplifier || current.getDuration() < 1200) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP,
                    20 * 60 * 60 * 24, amplifier, true, false, false));
        }
    }

    private static void applyModifier(AttributeInstance attribute, UUID id, double amount,
                                      AttributeModifier.Operation operation) {
        if (attribute == null) return;
        attribute.removeModifier(id);
        if (amount > 0) {
            attribute.addPermanentModifier(new AttributeModifier(id, "saitama_progression", amount, operation));
        }
    }

    private static void normalize(Progress p) {
        if (p.level < 1) p.level = 1;
        if (p.xp < 0) p.xp = 0;
        if (p.kills < 0) p.kills = 0;
    }

    private static void ensureLoaded() { if (!loaded) load(); }

    private static void save() {
        ensureLoaded();
        try {
            Files.createDirectories(saveFile.getParent());
            Files.writeString(saveFile, GSON.toJson(DATA));
        } catch (Exception e) {
            SaitamaTSB.LOGGER.error("Could not save Saitama progression", e);
        }
    }

    private static final class Progress {
        int level = 1;
        int xp = 0;
        int kills = 0;
        boolean powered = false;
        boolean kj = false;
        boolean tide = false;
    }
}
