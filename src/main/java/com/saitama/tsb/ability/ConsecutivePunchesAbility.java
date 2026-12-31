package com.saitama.tsb.ability;

import com.saitama.tsb.combat.*;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ConsecutivePunchesAbility implements Ability {
    private static final int HITS = 14;
    @Override public String id() { return "consecutive_punches"; }
    @Override public String displayName() { return "CONSECUTIVE PUNCHES"; }
    @Override public int cooldownTicks() { return 240; }
    @Override public int busyTicks() { return HITS * 2 + 8; }

    @Override
    public void activate(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        List<LivingEntity> targets = HitboxManager.cone(p, 12, 55, 8);   // target limit = 5
        Vec3 look0 = p.getViewVector(1f);
        KnockbackManager.root(p, HITS * 2 + 4);
        TaskScheduler.repeat(p, 2, 2, HITS, i -> {
            boolean last = i == HITS - 1;
            p.swing(i % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            Vec3 eye = p.getEyePosition();
            Vec3 aim = look0;
            for (LivingEntity e : targets) {
                if (!e.isAlive()) continue;
                aim = e.position().add(0, e.getBbHeight() / 2, 0).subtract(eye).normalize();
                if (eye.distanceTo(e.position()) > 14) continue;
                DamageManager.hit(p, e, last ? 16 : 3.5, true);
                if (last) KnockbackManager.launch(e, aim, 3.8, 0.8);
                else KnockbackManager.launch(e, aim, 0.15, 0.05);
            }
            Vec3 fistPos = eye.add(aim.scale(2.2)).add(i % 2 == 0 ? 0.3 : -0.3, -0.4 + (i % 3) * 0.2, 0);
            SaitamaParticleManager.burst(w, ParticleTypes.CLOUD, fistPos, 7, 0.4, 0.4, 0.4, 0.08);
            SaitamaParticleManager.burst(w, ParticleTypes.ENCHANTED_HIT, fistPos, 6, 0.3, 0.3, 0.3, 0.25); // afterimage trail
            SaitamaParticleManager.ring(w, fistPos, last ? 1.8 : 0.7, last ? 28 : 14, ParticleTypes.POOF, last ? 0.65 : 0.2);
            SaitamaParticleManager.sound(w, p.position(), ModSounds.PUNCH, 0.8f, 1.2f + (i % 3) * 0.1f);
            EffectPackets.shakeNear(w, p.position(), last ? 1.0f : 0.15f, last ? 10 : 3);
            if (last) {
                SaitamaParticleManager.sound(w, p.position(), ModSounds.HEAVY, 1f, 1.1f);
                SaitamaParticleManager.dust(w, fistPos, 2.0, 32);
                SaitamaParticleManager.ring(w, fistPos, 2.6, 40, ParticleTypes.CLOUD, 0.85);
                SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, fistPos, 3, 0.6, 0.5, 0.6, 0.02);
                BlockDestructionManager.destroy(w, p, TerrainCraterManager.tunnel(eye.add(aim), aim, 5, 1.2), eye);
            }
        });
    }
}
