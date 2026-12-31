package com.saitama.tsb.awakening;

import com.saitama.tsb.combat.KjCombat;
import com.saitama.tsb.combat.Timing;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.combat.KnockbackManager;
import com.saitama.tsb.combat.TaskScheduler;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import com.saitama.tsb.combat.HitboxManager;

public final class SeriousModeManager {
    /** Activated by the Serious Mode key. Returns true when activation started. */
    public static boolean activate(ServerPlayer p) {
        AwakeningData d = AwakeningManager.peek(p);
        if (d == null || !d.enabled || d.serious || !AwakeningManager.isReady(d)) return false;
        long now = p.getServer().getTickCount();
        if (now < d.busyUntil) return false;
        if (d.tide) {
            com.saitama.tsb.ability.TideAbilities.transform(p, d, now);
            return true;
        }
        if (d.kj) {
            activateKj(p, d, now);
            return true;
        }
        d.busyUntil = now + 34;
        AnimPacket.play(p, "serious_mode");
        ServerLevel w = p.serverLevel();
        KnockbackManager.root(p, 30);
        EffectPackets.title(p, d.kj ? "20 SERIES" : "SERIOUS MODE", true);
        // hands clasped in front of the body: two swings + converging light
        p.swing(InteractionHand.MAIN_HAND, true);
        TaskScheduler.later(p, 6, () -> p.swing(InteractionHand.OFF_HAND, true));
        TaskScheduler.repeat(p, 0, 1, 24, i -> {
            Vec3 c = p.position().add(0, 1.0, 0);
            SaitamaParticleManager.gather(w, c, 3.0 - i * 0.09, 6, ParticleTypes.END_ROD);
        });
        SaitamaParticleManager.sound(w, p.position(), ModSounds.WIND, 1.2f, 0.6f);
        EffectPackets.shakeNear(w, p.position(), 0.4f, 30);
        TaskScheduler.later(p, 26, () -> {
            enter(p, d);
            Vec3 c = p.position();
            SaitamaParticleManager.ring(w, c.add(0, 0.2, 0), 1.5, 40, ParticleTypes.CLOUD, 0.9);
            SaitamaParticleManager.ring(w, c.add(0, 0.2, 0), 3.0, 60, ParticleTypes.POOF, 0.7);
            SaitamaParticleManager.burst(w, ParticleTypes.FLASH, c.add(0, 1, 0), 1, 0, 0, 0, 0);
            SaitamaParticleManager.sound(w, c, ModSounds.HEAVY, 1.5f, 0.7f);
            for (LivingEntity e : HitboxManager.radius(w, c, 6, p, 20))
                KnockbackManager.launch(e, e.position().subtract(c), 1.2, 0.4);
            EffectPackets.shakeNear(w, c, 1.0f, 20);
            EffectPackets.flash(p, 0.7f, 10);
            AwakeningManager.sync(p);
        });
        d.dirty = true;
        return true;
    }

    private static void enter(ServerPlayer p, AwakeningData d) {
        d.serious = true; d.flexUntil = 0; d.seriesUsed = 0; d.seriesDamage = 0; d.dirty = true;
        d.seriesUntil = p.getServer().getTickCount() + SaitamaConfig.I.kjSeriesSeconds * 20L;
    }

    /** 20 Series: red aura climbs, the ground splits, then a red pillar erupts. */
    private static void activateKj(ServerPlayer p, AwakeningData d, long now) {
        ServerLevel w = p.serverLevel();
        float k = Timing.of("kj_awaken");
        d.busyUntil = now + Math.round(80 * k);
        d.dirty = true;
        AnimPacket.play(p, "kj_awaken");
        TaskScheduler.stretched(k, () -> {
            KnockbackManager.root(p, 78);
            SaitamaParticleManager.sound(w, p.position(), net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, 1.5f, 0.5f);
            TaskScheduler.repeat(p, 0, 2, 28, i -> {
                Vec3 c = p.position();
                KjCombat.fx(w, KjCombat.RED, c.add(0, i * 0.075, 0), 6 + i, 0.35);
                SaitamaParticleManager.ring(w, c.add(0, 0.1, 0), 3.0 - i * 0.08, 20, KjCombat.RED, 0);
                if (i % 7 == 0) SaitamaParticleManager.sound(w, c, ModSounds.WIND, 1f, 0.5f + i * 0.02f);
            });
            TaskScheduler.repeat(p, 28, 4, 7, i -> {
                Vec3 c = p.position();
                KjCombat.fakeCrater(w, c, 1.0 + i * 0.7);
                KjCombat.fx(w, KjCombat.BLACK, c.add(Math.cos(i * 2.4) * 1.3, 0.6 + (i % 3) * 0.5, Math.sin(i * 2.4) * 1.3), 25, 0.12);
                SaitamaParticleManager.sound(w, c, ModSounds.IMPACT, 0.7f, 1.6f - i * 0.08f);
                EffectPackets.shakeNear(w, c, 0.3f + i * 0.08f, 8);
            });
            TaskScheduler.later(p, 58, () -> {
                enter(p, d);
                Vec3 c = p.position();
                for (int y = 0; y < 16; y++) KjCombat.fx(w, KjCombat.RED, c.add(0, y, 0), 24, 0.45);
                for (int r = 2; r <= 8; r += 2) SaitamaParticleManager.ring(w, c.add(0, 0.2, 0), r, 40, ParticleTypes.CLOUD, 0.5);
                SaitamaParticleManager.burst(w, ParticleTypes.FLASH, c.add(0, 1, 0), 1, 0, 0, 0, 0);
                SaitamaParticleManager.sound(w, c, ModSounds.THUNDER, 2f, 0.6f);
                SaitamaParticleManager.sound(w, c, ModSounds.HEAVY, 2f, 0.6f);
                for (LivingEntity e : HitboxManager.radius(w, c, 7, p, 20))
                    KnockbackManager.launch(e, e.position().subtract(c), 1.5, 0.5);
                EffectPackets.title(p, "20 SERIES", true);
                EffectPackets.shakeNear(w, c, 1.5f, 24);
                EffectPackets.flash(p, 0.8f, 12);
                AwakeningManager.sync(p);
            });
        });
    }

    public static void end(ServerPlayer p) {
        AwakeningData d = AwakeningManager.peek(p);
        if (d == null) return;
        d.serious = false; d.seriesUsed = 0; d.seriesDamage = 0; d.awakening = 0; d.readyAnnounced = false; d.dirty = true;
    }
}
