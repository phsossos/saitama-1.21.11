package com.saitama.tsb.ability;

import com.saitama.tsb.awakening.AwakeningManager;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import com.saitama.tsb.combat.HitboxManager;
import com.saitama.tsb.combat.TaskScheduler;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Level-max skill: leap, dive, slam a 50-block-wide crater and push time forward 2 days. */
public class TimeChangerAbility implements Ability {
    private static final long TWO_DAYS = 48000L;

    @Override public String id() { return "time_changer"; }
    @Override public String displayName() { return "TIME CHANGER"; }
    @Override public int cooldownTicks() { return SaitamaConfig.I.timeChangerCooldownTicks; }
    @Override public int busyTicks() { return 120; }

    @Override
    public void activate(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        Vec3 start = p.position();
        AnimPacket.play(p, "time_jump");
        SaitamaParticleManager.sound(w, start, SoundEvents.BEACON_ACTIVATE, 2f, 0.6f);
        // charge: energy converges while a clock face forms under the feet
        TaskScheduler.repeat(p, 0, 1, 12, i -> {
            SaitamaParticleManager.gather(w, p.position().add(0, 1, 0), 3.5 - i * 0.25, 10, ParticleTypes.END_ROD);
            clock(w, p.position(), 4, i * 0.5);
        });
        TaskScheduler.repeat(p, 0, 1, 100, i -> p.fallDistance = 0);
        TaskScheduler.later(p, 12, () -> {
            velocity(p, 2.3);
            SaitamaParticleManager.ring(w, p.position().add(0, 0.2, 0), 2, 60, ParticleTypes.CLOUD, 1.0);
            SaitamaParticleManager.sound(w, p.position(), ModSounds.HEAVY, 2f, 0.8f);
            EffectPackets.shakeNear(w, p.position(), 0.9f, 14);
        });
        TaskScheduler.repeat(p, 13, 1, 20, i ->
                SaitamaParticleManager.burst(w, ParticleTypes.END_ROD, p.position(), 6, 0.3, 0.6, 0.3, 0.03));
        TaskScheduler.later(p, 34, () -> {
            AnimPacket.play(p, "time_dive");
            velocity(p, -3.4);
            SaitamaParticleManager.sound(w, p.position(), ModSounds.WIND, 2f, 0.5f);
        });
        boolean[] landed = {false};
        TaskScheduler.repeat(p, 37, 1, 60, i -> {
            if (landed[0]) return;
            if (p.onGround() || p.isInWater() || i == 59) {
                landed[0] = true;
                impact(p, p.serverLevel());
            } else {
                SaitamaParticleManager.burst(w, ParticleTypes.FLAME, p.position().add(0, 1, 0), 10, 0.3, 0.8, 0.3, 0.02);
                SaitamaParticleManager.ring(w, p.position(), 1.2, 16, ParticleTypes.CLOUD, 0.3);
            }
        });
    }

    private void impact(ServerPlayer p, ServerLevel w) {
        SaitamaConfig c = SaitamaConfig.I;
        Vec3 at = p.position();
        int r = c.timeChangerRadius;
        p.fallDistance = 0;
        TaskScheduler.repeat(p, 1, 1, 80, i -> p.fallDistance = 0);   // falling into the new crater
        AnimPacket.play(p, "time_land");

        // whole column inside the circle: flying, on the ground and deep underground (loaded entities)
        List<LivingEntity> victims = w.getEntitiesOfClass(LivingEntity.class,
                new AABB(at.x - r, w.getMinBuildHeight() - 64, at.z - r, at.x + r, w.getMaxBuildHeight() + 256, at.z + r), e -> {
            double dx = e.getX() - at.x, dz = e.getZ() - at.z;
            return com.saitama.tsb.combat.KjCombat.allowed(p, e) && e != p && e.isAlive() && !e.isSpectator() && dx * dx + dz * dz <= (double) r * r;
        });
        for (LivingEntity e : victims) strike(p, e, w.damageSources().playerAttack(p), (float) c.timeChangerDamage);

        List<BlockPos> crater = TerrainCraterManager.disk(at, r, c.timeChangerDepth);
        DebrisManager.launch(w, p, crater, at, 1.6, 1.2);
        BlockDestructionManager.destroy(w, p, crater, at, c.timeChangerMaxBlocks);

        SaitamaParticleManager.burst(w, ParticleTypes.FLASH, at.add(0, 1, 0), 3, 1, 1, 1, 0);
        SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION_EMITTER, at.add(0, 1, 0), 4, 3, 1, 3, 0);
        SaitamaParticleManager.sound(w, at, ModSounds.BOOM, 4f, 0.5f);
        SaitamaParticleManager.sound(w, at, ModSounds.THUNDER, 4f, 0.6f);
        SaitamaParticleManager.sound(w, at, ModSounds.HEAVY, 4f, 0.5f);
        EffectPackets.shakeNear(w, at, 3.0f, 60);
        EffectPackets.flash(p, 0.95f, 20);
        EffectPackets.title(p, "TIME CHANGER: +2 DAYS", true);

        // expanding shockwaves out to the crater edge
        TaskScheduler.repeat(p, 0, 2, 10, i -> {
            double rr = r * (i + 1) / 10.0;
            SaitamaParticleManager.ring(w, at.add(0, 0.5, 0), rr, 70 + i * 8, ParticleTypes.CLOUD, 0.6);
            SaitamaParticleManager.ring(w, at.add(0, 1.5, 0), rr, 40, i % 2 == 0 ? ParticleTypes.EXPLOSION : ParticleTypes.SONIC_BOOM, 0.2);
        });
        // twelve pillars of light + spinning clock hands while time rushes by
        TaskScheduler.repeat(p, 2, 2, 24, i -> {
            for (int h = 0; h < 12; h++) {
                double a = h * Math.PI / 6;
                Vec3 base = at.add(Math.cos(a) * 14, i * 0.6, Math.sin(a) * 14);
                SaitamaParticleManager.burst(w, ParticleTypes.END_ROD, base, 3, 0.1, 0.3, 0.1, 0.01);
            }
            clock(w, at.add(0, 3, 0), 10, i * 0.8);
            SaitamaParticleManager.burst(w, ParticleTypes.REVERSE_PORTAL, at.add(0, 3, 0), 40, 6, 3, 6, 0.3);
            if (i % 4 == 0) SaitamaParticleManager.sound(w, at, SoundEvents.BEACON_POWER_SELECT, 2f, 0.6f + i * 0.04f);
        });

        TimeShifter.start(TWO_DAYS, c.timeChangerLapseTicks);
    }

    private static void strike(ServerPlayer p, LivingEntity e, DamageSource source, float amount) {
        float expected = e.getHealth() + e.getAbsorptionAmount() - amount;
        e.invulnerableTime = 0;
        AwakeningManager.ownHit = true;
        try {
            e.hurtServer(p.serverLevel(), source, amount);
        } finally {
            AwakeningManager.ownHit = false;
        }
        AwakeningManager.addDamage(p, amount);
        // Players keep the normal hit only, so PvP rules, totems and protection still apply.
        if (!SaitamaConfig.I.timeChangerForceDamage || e instanceof Player
                || e instanceof ArmorStand || e.isInvulnerable()
                || e instanceof com.saitama.tsb.entity.TideEntity) return;
        if (!e.isAlive() || e.getHealth() + e.getAbsorptionAmount() <= expected) return;
        e.setAbsorptionAmount(0);
        e.setHealth(Math.max(0, expected));
        if (expected <= 0) {
            e.die(source);
            if (e.isAlive()) e.kill();
        }
    }

    private static void velocity(ServerPlayer p, double y) {
        p.setDeltaMovement(0, y, 0);
        p.hurtMarked = true;
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
    }

    private static void clock(ServerLevel w, Vec3 c, double r, double angle) {
        SaitamaParticleManager.ring(w, c.add(0, 0.15, 0), r, 48, ParticleTypes.END_ROD, 0);
        for (double d = 0.5; d < r; d += 0.6) {
            SaitamaParticleManager.burst(w, ParticleTypes.ENCHANTED_HIT,
                    c.add(Math.cos(angle) * d, 0.2, Math.sin(angle) * d), 1, 0, 0, 0, 0);
            if (d < r * 0.6) SaitamaParticleManager.burst(w, ParticleTypes.CRIT,
                    c.add(Math.cos(angle / 12) * d, 0.2, Math.sin(angle / 12) * d), 1, 0, 0, 0, 0);
        }
    }
}
