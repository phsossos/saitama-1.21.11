package com.saitama.tsb.ability;

import com.saitama.tsb.combat.*;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ShoveAbility implements Ability {
    @Override public String id() { return "shove"; }
    @Override public String displayName() { return "SHOVE"; }
    @Override public int cooldownTicks() { return 160; }
    @Override public int busyTicks() { return 20; }

    @Override
    public void activate(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        KnockbackManager.root(p, 10);
        SaitamaParticleManager.gather(w, p.getEyePosition().add(p.getViewVector(1f)), 1.5, 10, ParticleTypes.CLOUD);
        TaskScheduler.later(p, 6, () -> {
            p.swing(InteractionHand.MAIN_HAND, true);                     // elbow strike
            Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
            // deflect projectiles in front
            AABB box = new AABB(eye, eye.add(look.scale(4))).inflate(1.5);
            for (Projectile pr : w.getEntitiesOfClass(Projectile.class, box, e -> e.isAlive())) {
                pr.setDeltaMovement(look.scale(Math.max(1.5, pr.getDeltaMovement().length())));
                pr.setOwner(p);
                pr.hurtMarked = true;
            }
            SaitamaParticleManager.arc(w, eye.add(look.scale(2)).add(0, -0.6, 0), look, 2, 60, 20, ParticleTypes.SWEEP_ATTACK);
            SaitamaParticleManager.line(w, eye.add(look), look, 9, 0.7, ParticleTypes.CLOUD, 0.35);
            Vec3 impact = eye.add(look.scale(3.5));
            SaitamaParticleManager.arc(w, impact, look, 4.5, 70, 42, ParticleTypes.POOF);
            SaitamaParticleManager.ring(w, impact, 2.0, 32, ParticleTypes.SWEEP_ATTACK, 0.5);
            SaitamaParticleManager.burst(w, ParticleTypes.CRIT, impact, 18, 0.8, 0.6, 0.8, 0.25);
            SaitamaParticleManager.sound(w, p.position(), ModSounds.KNOCKBACK, 1f, 0.8f);
            EffectPackets.shakeNear(w, p.position(), 0.5f, 8);
            for (LivingEntity e : HitboxManager.cone(p, 6.5, 58, 8)) {
                DamageManager.hit(p, e, 20, true);
                KnockbackManager.launch(e, look, 4.8, 0.55);
                watchWall(p, w, e, look);
            }
        });
    }

    /** If the target slams into a wall while flying, deal extra damage and crack the wall. */
    private void watchWall(ServerPlayer p, ServerLevel w, LivingEntity e, Vec3 dir) {
        boolean[] done = {false};
        TaskScheduler.repeat(p, 2, 1, 14, i -> {
            if (done[0] || !e.isAlive()) return;
            if (e.horizontalCollision) {
                done[0] = true;
                DamageManager.hit(p, e, 8, true);
                Vec3 at = e.position().add(0, e.getBbHeight() / 2, 0).add(dir.scale(0.8));
                SaitamaParticleManager.dust(w, at, 0.6, 20);
                SaitamaParticleManager.sound(w, at, ModSounds.IMPACT, 0.8f, 1.4f);
                EffectPackets.shakeNear(w, at, 0.5f, 8);
                BlockDestructionManager.destroy(w, p, TerrainCraterManager.sphere(at, 1.6), p.getEyePosition());
            }
        });
    }
}
