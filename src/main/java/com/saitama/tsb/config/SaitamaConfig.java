package com.saitama.tsb.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.saitama.tsb.SaitamaTSB;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class SaitamaConfig {
    public static SaitamaConfig I = new SaitamaConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public int configVersion = 2;
    // GENERAL
    public boolean enableSaitamaMode = true, enableHud = true, enableScreenShake = true,
            enableSounds = true, enableParticles = true, enableCameraEffects = true;
    // COMBAT
    public double damageMultiplier = 1.0, knockbackMultiplier = 1.0, attackRange = 3.5,
            cooldownMultiplier = 1.0, awakeningGainMultiplier = 1.0;
    public int awakeningRequiredPoints = 200, m1IntervalTicks = 6, comboResetTicks = 24;
    public boolean consumeTrashCan = false;
    // TIME CHANGER
    public int timeChangerRadius = 25, timeChangerDepth = 6, timeChangerMaxBlocks = 40000,
            timeChangerCooldownTicks = 6000, timeChangerLapseTicks = 40;
    public double timeChangerDamage = 5000.0;
    public boolean autoThirdPerson = true;
    public boolean enableCutscenes = true;
    /** Apply Time Changer damage to mobs directly when another mod blocks or reduces the normal hit. */
    public boolean timeChangerForceDamage = true;
    // PROGRESSION
    public boolean enableProgression = true;
    // Lam Trieu boss. Damage is true damage (per move). Armor reduces damage by armor / (armor + bossArmorConstant).
    public double tideHealth = 2000, tideArmor = 100, tideDamage = 100,
            springtideHealth = 50000, springtideArmor = 5000, springtideDamage = 1000, bossArmorConstant = 2500;
    /** Chance that the boss sidesteps an incoming hit while it is between moves (0 turns dodging off). */
    public double bossDodgeChance = 0.2;
    /** Multiplies the Lam Trieu boss's damage (0.5 = half). */
    public double tideDamageScale = 0.5;
    // KJ boss: Lam Trieu's numbers from before that cut
    public double kjBossHealth = 2000, kjBossArmor = 100, kjBossDamage = 100,
            kjBossSeriesHealth = 50000, kjBossSeriesArmor = 5000, kjBossSeriesDamage = 1000;
    /** Level at which incoming damage is halved by level armor; 0 turns it off. */
    public double levelDefenseHalfLevel = 1500;
    // Lam Trieu as a player character (separate from the boss numbers above)
    public double tidePowerDamage = 1.0, tidePowerSpringtideDamage = 2.0;
    public int tidePowerFormSeconds = 60;
    // KJ
    public boolean kjPvp = false, kjDamageMobs = true, kjHurtPetsAndVillagers = false, kjBreaksBlocks = false;
    public int kjFlexDamageRequired = 700;
    public double kjVfxQuality = 1.0;
    public int kjSeriesSeconds = 190;   // length of the 20 Series awakening
    public int timeChangerUnlockLevel = 100;
    public boolean maxLevel300Migrated = true, maxLevel1000Migrated = true, maxLevel10000Migrated = true;
    /** Hold jump to charge; full-bar height goes from Base (level 1) to Max (level 1000). */
    public boolean enableChargedJump = true;
    public double chargedJumpBaseHeight = 6, chargedJumpMaxHeight = 24;
    /** Vanilla armor stops at 30; each level-armor point above that reduces damage by this fraction (max 60%). */
    public double armorOverflowReductionPerPoint = 0.005;
    public int progressionMaxLevel = 10000, progressionBaseXp = 100, progressionXpPerLevel = 35;
    public double progressionHealthPerLevel = 0.9, progressionSpeedPerLevel = 0.0035,
            progressionJumpPerLevel = 0.0035, progressionDamagePerLevel = 0.02;
    // DESTRUCTION
    public boolean enableBlockDestruction = true, enableTerrainCraters = true, enableFlyingDebris = true,
            protectBlockEntities = true, respectRegionProtection = true, m1BreaksWeakBlocks = true;
    public String blockDropMode = "NONE"; // NONE | ALL | SOME
    public int maxBlocksPerAttack = 5000, maxBlocksPerTick = 400, tableFlipRadius = 28,
            seriousPunchRadius = 20, seriousPunchLength = 72, omniDirectionalRadius = 12;
    public double tableFlipDamage = 320.0, seriousPunchDamage = 1200.0, seriousPunchHitboxRadius = 14.0;
    public int destructionDepth = 4, maxDebris = 40;
    public double maxBlockHardness = 10.0;
    public List<String> blockBlacklist = new ArrayList<>(List.of(
            "minecraft:bedrock", "minecraft:barrier", "minecraft:command_block", "minecraft:chain_command_block",
            "minecraft:repeating_command_block", "minecraft:structure_block", "minecraft:jigsaw",
            "minecraft:structure_void", "minecraft:light", "minecraft:end_portal_frame", "minecraft:end_portal",
            "minecraft:nether_portal", "minecraft:end_gateway", "minecraft:reinforced_deepslate",
            "minecraft:spawner", "minecraft:trial_spawner", "minecraft:vault", "minecraft:test_block"));
    public List<String> blockWhitelist = new ArrayList<>(); // empty = everything not blacklisted
    // GRAPHICS
    public double particleQuality = 1.0, debrisQuality = 1.0, cameraShakeIntensity = 1.0,
            shockwaveIntensity = 1.0, afterimageQuality = 1.0;

    public static void load() {
        Path p = FMLPaths.CONFIGDIR.get().resolve("saitama_tsb.json");
        try {
            if (Files.exists(p)) {
                JsonObject raw = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                SaitamaConfig c = GSON.fromJson(raw, SaitamaConfig.class);
                if (c != null) {
                    // One-time migration from v1.1 defaults so the new Iron Heart threshold is reachable.
                    if (!raw.has("configVersion")) {
                        c.progressionHealthPerLevel = Math.max(c.progressionHealthPerLevel, 0.9);
                        c.tableFlipRadius = Math.max(c.tableFlipRadius, 28);
                        c.seriousPunchRadius = Math.max(c.seriousPunchRadius, 20);
                        c.seriousPunchLength = Math.max(c.seriousPunchLength, 72);
                        c.maxBlocksPerAttack = Math.max(c.maxBlocksPerAttack, 5000);
                        c.tableFlipDamage = Math.max(c.tableFlipDamage, 320.0);
                        c.seriousPunchDamage = Math.max(c.seriousPunchDamage, 1200.0);
                        c.seriousPunchHitboxRadius = Math.max(c.seriousPunchHitboxRadius, 14.0);
                    }
                    // old config files still hold the 100-level cap: raise it once
                    if (!raw.has("maxLevel300Migrated") && c.progressionMaxLevel == 100) c.progressionMaxLevel = 300;
                    c.maxLevel300Migrated = true;
                    // old config files still hold the 300-level cap: raise it once
                    if (!raw.has("maxLevel1000Migrated") && c.progressionMaxLevel == 300) c.progressionMaxLevel = 1000;
                    c.maxLevel1000Migrated = true;
                    if (!raw.has("maxLevel10000Migrated") && c.progressionMaxLevel == 1000) c.progressionMaxLevel = 10000;
                    c.maxLevel10000Migrated = true;
                    c.configVersion = 2;
                    I = c;
                }
            }
        } catch (Exception e) {
            SaitamaTSB.LOGGER.error("Failed to read config, using defaults", e);
            I = new SaitamaConfig();
        }
        I.validate();
        try {
            Files.writeString(p, GSON.toJson(I));
        } catch (Exception e) {
            SaitamaTSB.LOGGER.error("Failed to write config", e);
        }
    }

    public void validate() {
        damageMultiplier = clamp(damageMultiplier, 0, 20);
        knockbackMultiplier = clamp(knockbackMultiplier, 0, 10);
        attackRange = clamp(attackRange, 1, 8);
        cooldownMultiplier = clamp(cooldownMultiplier, 0.05, 20);
        awakeningGainMultiplier = clamp(awakeningGainMultiplier, 0, 50);
        progressionMaxLevel = (int) clamp(progressionMaxLevel, 2, 10000);
        chargedJumpBaseHeight = clamp(chargedJumpBaseHeight, 2, 64);
        chargedJumpMaxHeight = clamp(chargedJumpMaxHeight, chargedJumpBaseHeight, 64);
        timeChangerUnlockLevel = (int) clamp(timeChangerUnlockLevel, 1, progressionMaxLevel);
        kjFlexDamageRequired = (int) clamp(kjFlexDamageRequired, 0, 100000);
        kjSeriesSeconds = (int) clamp(kjSeriesSeconds, 20, 3600);
        tideHealth = clamp(tideHealth, 1, 10_000_000);
        springtideHealth = clamp(springtideHealth, 1, 10_000_000);
        tideArmor = clamp(tideArmor, 0, 1_000_000);
        springtideArmor = clamp(springtideArmor, 0, 1_000_000);
        tideDamage = clamp(tideDamage, 0, 1_000_000);
        springtideDamage = clamp(springtideDamage, 0, 1_000_000);
        bossArmorConstant = clamp(bossArmorConstant, 1, 1_000_000);
        bossDodgeChance = clamp(bossDodgeChance, 0, 0.9);
        tideDamageScale = clamp(tideDamageScale, 0, 10);
        kjBossHealth = clamp(kjBossHealth, 1, 10_000_000);
        kjBossSeriesHealth = clamp(kjBossSeriesHealth, 1, 10_000_000);
        kjBossArmor = clamp(kjBossArmor, 0, 10_000_000);
        kjBossSeriesArmor = clamp(kjBossSeriesArmor, 0, 10_000_000);
        kjBossDamage = clamp(kjBossDamage, 0, 10_000_000);
        kjBossSeriesDamage = clamp(kjBossSeriesDamage, 0, 10_000_000);
        levelDefenseHalfLevel = clamp(levelDefenseHalfLevel, 0, 1_000_000);
        tidePowerDamage = clamp(tidePowerDamage, 0, 100);
        tidePowerSpringtideDamage = clamp(tidePowerSpringtideDamage, 0, 100);
        tidePowerFormSeconds = (int) clamp(tidePowerFormSeconds, 10, 3600);
        kjVfxQuality = clamp(kjVfxQuality, 0, 1.5);
        armorOverflowReductionPerPoint = clamp(armorOverflowReductionPerPoint, 0, 0.02);
        progressionBaseXp = (int) clamp(progressionBaseXp, 10, 100000);
        progressionXpPerLevel = (int) clamp(progressionXpPerLevel, 0, 100000);
        progressionHealthPerLevel = clamp(progressionHealthPerLevel, 0, 5);
        progressionSpeedPerLevel = clamp(progressionSpeedPerLevel, 0, 0.05);
        progressionJumpPerLevel = clamp(progressionJumpPerLevel, 0, 0.05);
        progressionDamagePerLevel = clamp(progressionDamagePerLevel, 0, 0.15);
        timeChangerRadius = (int) clamp(timeChangerRadius, 2, 48);
        timeChangerDepth = (int) clamp(timeChangerDepth, 1, 16);
        timeChangerMaxBlocks = (int) clamp(timeChangerMaxBlocks, 0, 100000);
        timeChangerCooldownTicks = (int) clamp(timeChangerCooldownTicks, 100, 72000);
        timeChangerLapseTicks = (int) clamp(timeChangerLapseTicks, 1, 200);
        timeChangerDamage = clamp(timeChangerDamage, 1, 100000);
        tableFlipDamage = clamp(tableFlipDamage, 1, 10000);
        seriousPunchDamage = clamp(seriousPunchDamage, 1, 50000);
        seriousPunchHitboxRadius = clamp(seriousPunchHitboxRadius, 2, 32);
        awakeningRequiredPoints = (int) clamp(awakeningRequiredPoints, 1, 100000);
        m1IntervalTicks = (int) clamp(m1IntervalTicks, 2, 40);
        comboResetTicks = (int) clamp(comboResetTicks, 5, 100);
        maxBlocksPerAttack = (int) clamp(maxBlocksPerAttack, 0, 20000);
        maxBlocksPerTick = (int) clamp(maxBlocksPerTick, 10, 3000);
        tableFlipRadius = (int) clamp(tableFlipRadius, 2, 48);
        seriousPunchRadius = (int) clamp(seriousPunchRadius, 1, 32);
        seriousPunchLength = (int) clamp(seriousPunchLength, 4, 128);
        omniDirectionalRadius = (int) clamp(omniDirectionalRadius, 2, 24);
        destructionDepth = (int) clamp(destructionDepth, 1, 16);
        maxDebris = (int) clamp(maxDebris, 0, 200);
        maxBlockHardness = clamp(maxBlockHardness, 0, 2000);
        particleQuality = clamp(particleQuality, 0.05, 2);
        debrisQuality = clamp(debrisQuality, 0, 2);
        cameraShakeIntensity = clamp(cameraShakeIntensity, 0, 3);
        shockwaveIntensity = clamp(shockwaveIntensity, 0, 3);
        afterimageQuality = clamp(afterimageQuality, 0, 2);
        if (!"NONE".equals(blockDropMode) && !"ALL".equals(blockDropMode) && !"SOME".equals(blockDropMode)) blockDropMode = "NONE";
        if (blockBlacklist == null) blockBlacklist = new ArrayList<>();
        if (blockWhitelist == null) blockWhitelist = new ArrayList<>();
    }

    private static double clamp(double v, double lo, double hi) {
        return Double.isNaN(v) ? lo : Math.max(lo, Math.min(hi, v));
    }
}
