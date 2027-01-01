package com.saitama.tsb.entity;

import com.saitama.tsb.combat.KjCombat;
import com.saitama.tsb.combat.KnockbackManager;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Boss: KJ, with the strength Lam Trieu had before the damage cut. The frame (two phases, health and armor,
 * dodge, boss bar, stagger) comes from TideEntity; the moves here are this boss's own server code.
 */
public class KjBossEntity extends TideEntity {
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.9f, 0.05f, 0.05f), 1.6f);
    private static final float[][] SEASONS = {{1f, 0.62f, 0.81f}, {1f, 0.82f, 0.24f}, {1f, 0.45f, 0.15f}, {0.59f, 0.9f, 1f}, {0.78f, 0.61f, 1f}};
    private int nextSeasons;

    public KjBossEntity(EntityType<? extends KjBossEntity> type, Level level) { super(type, level); }

    @Override protected String title(boolean awakened) { return awakened ? "KJ, 20 Series" : "KJ"; }
    @Override protected double bossHealth(boolean a) { return a ? SaitamaConfig.I.kjBossSeriesHealth : SaitamaConfig.I.kjBossHealth; }
    @Override protected double bossArmor(boolean a) { return a ? SaitamaConfig.I.kjBossSeriesArmor : SaitamaConfig.I.kjBossArmor; }
    @Override protected double bossDamage(boolean a) { return a ? SaitamaConfig.I.kjBossSeriesDamage : SaitamaConfig.I.kjBossDamage; }
    @Override protected String transformAnim() { return "kj_awaken"; }
    @Override protected int transformTicks() { return 120; }

    @Override protected void ambient(ServerLevel w) {
        if (tickCount % 20 == 0) {
            AnimPacket.playEntity(this, "kj_stance");
            bar.setColor(BossEvent.BossBarColor.RED);
        }
        if (wild() && tickCount % 3 == 0) SaitamaParticleManager.burst(w, RED, position().add(0, 0.9, 0), 3, 0.3, 0.7, 0.3, 0);
    }

    @Override protected void dodgeEffect(ServerLevel w, Vec3 side) { SaitamaParticleManager.afterimage(w, position()); }

    @Override protected void transformTick(ServerLevel w) {
        int t = ++transformAge;
        setDeltaMovement(Vec3.ZERO);
        Vec3 feet = position(), c = feet.add(0, 1, 0);
        if (t == 20) say("It's time.");
        if (t % 8 == 0) SaitamaParticleManager.ring(w, feet.add(0, 0.2, 0), 1.5 + (t % 40) * 0.1, 32, RED, 0);
        if (t >= 30 && t < 58 && t % 2 == 0) SaitamaParticleManager.gather(w, c, 4, 12, RED);
        if (t == 58) {
            say("20 SERIES");
            SaitamaParticleManager.burst(w, ParticleTypes.FLASH, c, 2, 0.3, 0.3, 0.3, 0);
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION_EMITTER, c, 3, 1.5, 0.5, 1.5, 0);
            SaitamaParticleManager.sound(w, c, ModSounds.THUNDER, 3f, 0.8f);
            EffectPackets.shakeNear(w, c, 2f, 30);
            KjCombat.fakeCrater(w, feet, 5);
        }
        if (t >= transformTicks()) finishTransformation();
    }

    @Override protected void chooseMove(ServerLevel w, LivingEntity t, double dist) {
        face(t);
        if (wild()) {
            if (tickCount >= nextSeasons && dist < 12) { nextSeasons = tickCount + 500; fiveSeasons(w, t); }
            else if (dist > 7) { if (random.nextBoolean()) dropkick(w, t); else stoicBomb(w, t); }
            else switch (random.nextInt(4)) {
                case 0 -> dropkick(w, t);
                case 1 -> stoicBomb(w, t);
                default -> combo(t);
            }
            return;
        }
        if (dist > 6) { if (random.nextBoolean()) ravage(w, t); else collateralRuin(w, t); return; }
        switch (random.nextInt(6)) {
            case 0 -> ravage(w, t);
            case 1 -> swiftSweep(w, t);
            case 2 -> collateralRuin(w, t);
            case 3 -> stormStance(w);
            default -> combo(t);
        }
    }

    @Override protected void combo(LivingEntity t) {
        ServerLevel w = (ServerLevel) level();
        begin(null, null, wild() ? 30 : 40);
        for (int i = 0; i < 4; i++) {
            int n = i;
            later(i * 6, () -> { face(t); AnimPacket.playEntity(this, "kj_m1_" + n); dash(t, 0.7); });
            later(i * 6 + 3, () -> {
                if (!reaches(t, 4)) return;
                strike(t, 0.25f);
                hitFx(w, mid(t), 0.3f);
                if (n == 3) KnockbackManager.launch(t, toward(t), 1.6, 0.7);
            });
        }
    }

    private void charge(ServerLevel w, LivingEntity t, int from, int to, double speed) {
        for (int i = from; i < to; i++) later(i, () -> {
            Vec3 was = position();
            dash(t, speed);
            Vec3 step = getDeltaMovement();
            SaitamaParticleManager.line(w, was.add(0, 1, 0), step, step.length(), 0.35, RED, 0);
        });
    }

    private void hitFx(ServerLevel w, Vec3 at, float shake) {
        SaitamaParticleManager.burst(w, ParticleTypes.CRIT, at, 12, 0.3, 0.3, 0.3, 0.3);
        SaitamaParticleManager.burst(w, RED, at, 10, 0.35, 0.35, 0.35, 0);
        SaitamaParticleManager.sound(w, at, ModSounds.PUNCH, 1.2f, 0.9f + random.nextFloat() * 0.3f);
        EffectPackets.shakeNear(w, at, shake, 6);
    }

    private void ravage(ServerLevel w, LivingEntity t) {
        begin("RAVAGE", "ravage", 48);
        charge(w, t, 1, 9, 1.3);
        for (int i = 10; i <= 28; i += 3) later(i, () -> {
            if (!reaches(t, 4.5)) return;
            face(t);
            KnockbackManager.hold(t, front(t, 1.6));
            strike(t, 0.12f);
            hitFx(w, mid(t), 0.25f);
        });
        later(34, () -> {
            if (!reaches(t, 5)) return;
            strike(t, 0.45f);
            hitFx(w, mid(t), 1f);
            SaitamaParticleManager.ring(w, mid(t), 2.5, 36, ParticleTypes.CLOUD, 0.5);
            KnockbackManager.launch(t, toward(t), 3.0, 0.7);
        });
    }

    private void swiftSweep(ServerLevel w, LivingEntity t) {
        begin("SWIFT SWEEP", "swift_sweep", 28);
        charge(w, t, 1, 7, 1.1);
        later(10, () -> {
            SaitamaParticleManager.ring(w, position().add(0, 0.2, 0), 2.6, 40, ParticleTypes.CLOUD, 0.5);
            if (!reaches(t, 4)) return;
            strike(t, 0.35f);
            hitFx(w, mid(t), 0.5f);
            KnockbackManager.launch(t, toward(t), 0.3, 0.9);
        });
    }

    private void collateralRuin(ServerLevel w, LivingEntity t) {
        begin("COLLATERAL RUIN", "collateral_ruin", 50);
        charge(w, t, 1, 12, 1.2);
        for (int i = 13; i < 30; i++) later(i, () -> {              // carries the target forward
            if (!reaches(t, 5)) return;
            Vec3 v = toward(t).scale(0.45);
            setDeltaMovement(v.x, 0.05, v.z);
            hasImpulse = true;
            KnockbackManager.hold(t, front(t, 1.4));
            SaitamaParticleManager.burst(w, ParticleTypes.POOF, t.position(), 4, 0.3, 0.1, 0.3, 0.05);
        });
        later(32, () -> {
            Vec3 c = position();
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, c.add(0, 1, 0), 12, 2, 0.6, 2, 0);
            SaitamaParticleManager.sound(w, c, ModSounds.HEAVY, 2f, 0.8f);
            EffectPackets.shakeNear(w, c, 1.5f, 14);
            KjCombat.fakeCrater(w, c, 3.5);
            area(c, 5, 1f, 1.8, 0.9);
        });
    }

    private void stormStance(ServerLevel w) {
        begin("SPIRALING STORM", "spiraling_storm", 44);
        counterUntil = tickCount + 36;
        for (int i = 0; i < 36; i += 6) later(i, () -> {
            if (counterUntil > tickCount) SaitamaParticleManager.ring(w, position().add(0, 1, 0), 1.6, 28, ParticleTypes.CLOUD, 0.1);
        });
    }

    /** What the storm stance does when someone hits him in it. */
    @Override protected void riposte(LivingEntity t) {
        ServerLevel w = (ServerLevel) level();
        dropTasks();
        begin("STORM COUNTER", "storm_counter", 40);
        riposteUntil = tickCount + 30;
        face(t);
        for (int i = 1; i < 28; i++) later(i, () -> { if (reaches(t, 9)) KnockbackManager.hold(t, front(t, 1.6)); });
        for (int i = 6; i <= 18; i += 4) later(i, () -> {
            if (!reaches(t, 9)) return;
            strike(t, 0.15f);
            hitFx(w, mid(t), 0.4f);
        });
        later(29, () -> {
            if (!reaches(t, 9)) return;
            strike(t, 0.5f);
            hitFx(w, mid(t), 1f);
            KnockbackManager.launch(t, toward(t), 2.6, 1.1);
        });
    }

    private void stoicBomb(ServerLevel w, LivingEntity t) {
        begin("STOIC BOMB", "stoic_bomb", 82);
        Vec3[] at = {t.position()};
        for (int i = 2; i < 46; i++) {
            int n = i;
            later(i, () -> {
                if (n < 30) { face(t); at[0] = t.position(); }                 // then the spot is fixed: run
                SaitamaParticleManager.gather(w, position().add(0, 2.4, 0), 2.5, 8, RED);
                if (n % 4 == 0) SaitamaParticleManager.ring(w, at[0].add(0, 0.2, 0), 8, 56, RED, 0);
            });
        }
        later(46, () -> {
            Vec3 c = at[0];
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION_EMITTER, c.add(0, 1, 0), 6, 3, 1, 3, 0);
            SaitamaParticleManager.ring(w, c.add(0, 1, 0), 9, 72, ParticleTypes.CLOUD, 1.0);
            SaitamaParticleManager.sound(w, c, ModSounds.BOOM, 3f, 0.7f);
            EffectPackets.shakeNear(w, c, 2.5f, 30);
            KjCombat.fakeCrater(w, c, 6);
            area(c, 8, 1.4f, 3.0, 1.3);
        });
    }

    private void dropkick(ServerLevel w, LivingEntity t) {
        begin("20-20-20 DROPKICK", "dropkick", 46);
        charge(w, t, 1, 10, 1.6);
        later(12, () -> AnimPacket.playEntity(this, "dropkick_combo"));
        for (int kick = 14; kick <= 22; kick += 8) later(kick, () -> {
            if (!reaches(t, 5)) return;
            face(t);
            KnockbackManager.hold(t, front(t, 1.8));
            strike(t, 0.3f);
            hitFx(w, mid(t), 0.6f);
        });
        later(32, () -> {
            if (!reaches(t, 5.5)) return;
            strike(t, 0.8f);
            hitFx(w, mid(t), 1.5f);
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, mid(t), 5, 0.8, 0.8, 0.8, 0);
            KnockbackManager.launch(t, toward(t), 3.6, 1.2);
        });
    }

    private void fiveSeasons(ServerLevel w, LivingEntity t) {
        begin("FIVE SEASONS", "five_seasons", 108);
        for (int s = 0; s < SEASONS.length; s++) {
            int n = s;
            DustParticleOptions dust = new DustParticleOptions(new Vector3f(SEASONS[s][0], SEASONS[s][1], SEASONS[s][2]), 2.2f);
            later(16 + s * 16, () -> {
                face(t);
                double r = 5 + n * 1.5;
                Vec3 c = position();
                for (double k = 1.5; k <= r; k += 1.5) SaitamaParticleManager.ring(w, c.add(0, 0.4, 0), k, 40, dust, 0.1);
                SaitamaParticleManager.burst(w, dust, c.add(0, 1.5, 0), 60, r * 0.4, 0.8, r * 0.4, 0);
                SaitamaParticleManager.sound(w, c, ModSounds.HEAVY, 2f, 0.8f + n * 0.12f);
                EffectPackets.shakeNear(w, c, 1f, 10);
                area(c, r, 0.35f, 1.2, 0.5);
            });
        }
    }
}
