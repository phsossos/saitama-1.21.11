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

public class NormalPunchAbility implements Ability {
    @Override public String id() { return "normal_punch"; }
    @Override public String displayName() { return "NORMAL PUNCH"; }
    @Override public int cooldownTicks() { return 160; }
    @Override public int busyTicks() { return 24; }

    @Override
    public void activate(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        KnockbackManager.root(p, 14);
        p.swing(InteractionHand.MAIN_HAND, true);                       // pull-back
        SaitamaParticleManager.sound(w, p.position(), ModSounds.WIND, 1f, 1.5f);
        EffectPackets.shakeNear(w, p.position(), 0.25f, 8);
        TaskScheduler.repeat(p, 0, 1, 11, i -> {                 // wind gathering around the fist
            Vec3 fist = p.getEyePosition().add(p.getViewVector(1f).scale(0.9)).add(0, -0.3, 0);
            SaitamaParticleManager.gather(w, fist, 1.4, 4, ParticleTypes.CLOUD);
        });
        TaskScheduler.later(p, 12, () -> strike(p, w));
    }

    private void strike(ServerPlayer p, ServerLevel w) {
        p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
        for (LivingEntity e : HitboxManager.cone(p, 12, 48, 14)) {
            DamageManager.hit(p, e, 24, true);
            KnockbackManager.launch(e, look, 4.4, 0.75);
        }
        SaitamaParticleManager.arc(w, eye.add(look.scale(1.5)).add(0, -0.5, 0), look, 2.5, 50, 24, ParticleTypes.CLOUD);
        SaitamaParticleManager.arc(w, eye.add(look.scale(3)).add(0, -0.5, 0), look, 4, 50, 24, ParticleTypes.WHITE_ASH);
        SaitamaParticleManager.line(w, eye.add(look), look, 14, 0.8, ParticleTypes.CLOUD, 0.45);
        Vec3 impact = eye.add(look.scale(4.5)).add(0, -0.4, 0);
        SaitamaParticleManager.ring(w, impact, 2.5, 40, ParticleTypes.POOF, 0.85);
        SaitamaParticleManager.ring(w, impact, 4.5, 56, ParticleTypes.CLOUD, 1.0);
        SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, impact, 5, 0.8, 0.5, 0.8, 0.04);
        SaitamaParticleManager.burst(w, ParticleTypes.CRIT, impact, 22, 1.2, 0.8, 1.2, 0.3);
        SaitamaParticleManager.sound(w, p.position(), ModSounds.HEAVY, 1f, 1.3f);
        EffectPackets.shakeNear(w, p.position(), 0.7f, 10);
        BlockDestructionManager.destroy(w, p, TerrainCraterManager.tunnel(eye.add(look), look, 6, 1.5), eye);
    }
}
