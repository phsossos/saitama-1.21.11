package com.saitama.tsb.ability;

import com.saitama.tsb.combat.*;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class SeriousPunchAbility implements Ability {
    @Override public String id() { return "serious_punch"; }
    @Override public String displayName() { return "SERIOUS PUNCH"; }
    @Override public int cooldownTicks() { return 1200; }
    @Override public int busyTicks() { return 84; }

    @Override
    public void activate(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        SaitamaConfig c = SaitamaConfig.I;
        KnockbackManager.root(p, 64);
        p.swing(InteractionHand.MAIN_HAND, true);

        // Phase 1 - long charge-up: compressed energy spirals into the fist.
        SaitamaParticleManager.sound(w, p.position(), ModSounds.WIND, 1.8f, 0.48f);
        EffectPackets.shakeNear(w, p.position(), 0.55f, 34);
        TaskScheduler.repeat(p, 0, 1, 30, i -> {
            Vec3 look = p.getViewVector(1f);
            Vec3 fist = p.getEyePosition().add(look.scale(0.9)).add(0, -0.4, 0);
            SaitamaParticleManager.gather(w, fist, 3.8 - i * 0.085, 12, ParticleTypes.END_ROD);
            SaitamaParticleManager.gather(w, fist.add(0, 0.3, 0), 2.6 - i * 0.055, 7, ParticleTypes.ENCHANTED_HIT);
            if (i % 3 == 0) {
                SaitamaParticleManager.ring(w, p.position().add(0, 0.15, 0), 1.5 + i * 0.22,
                        40, ParticleTypes.CLOUD, 0.55);
                SaitamaParticleManager.afterimage(w, p.position().subtract(look.scale(0.7)));
            }
            if (i == 15 || i == 24) EffectPackets.shakeNear(w, p.position(), 0.9f, 14);
            if (i == 28) EffectPackets.flash(p, 0.12f, 3);
        });

        // Phase 2 - pressure wave pushes everything away before the punch is released.
        TaskScheduler.later(p, 22, () -> {
            Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
            p.swing(InteractionHand.OFF_HAND, true);
            for (LivingEntity e : HitboxManager.cone(p, 34, 72, 120))
                KnockbackManager.launch(e, look, 4.4, 1.4);
            SaitamaParticleManager.arc(w, eye.add(look.scale(2)).add(0, -0.8, 0), look, 8, 72, 80, ParticleTypes.CLOUD);
            SaitamaParticleManager.line(w, eye.add(look), look, 34, 0.55, ParticleTypes.WHITE_ASH, 1.5);
            SaitamaParticleManager.line(w, eye.add(look).add(0, 0.8, 0), look, 34, 0.7, ParticleTypes.END_ROD, 0.9);
            for (int layer = 1; layer <= 5; layer++) {
                SaitamaParticleManager.ring(w, eye.add(look.scale(4 + layer * 3)), layer * 2.0,
                        52, ParticleTypes.CLOUD, 0.85);
            }
            SaitamaParticleManager.sound(w, p.position(), ModSounds.THUNDER, 1.5f, 1.4f);
        });

        // Phase 3 - the serious punch. A thick beam capsule and a large impact sphere share one hit set.
        TaskScheduler.later(p, 36, () -> {
            p.swing(InteractionHand.MAIN_HAND, true);
            p.swing(InteractionHand.OFF_HAND, true);
            Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
            double len = c.seriousPunchLength;
            Vec3 end = eye.add(look.scale(len));
            BlockHitResult hr = w.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, p));
            Vec3 hit = hr.getType() == HitResult.Type.BLOCK ? hr.getLocation() : end;
            double hitDist = eye.distanceTo(hit);

            Set<LivingEntity> targets = new LinkedHashSet<>();
            targets.addAll(HitboxManager.capsule(w, p, eye, end, c.seriousPunchHitboxRadius, 180));
            targets.addAll(HitboxManager.radius(w, hit, c.seriousPunchRadius * 1.35, p, 180));
            for (LivingEntity e : targets) {
                DamageManager.hit(p, e, c.seriousPunchDamage, true);
                Vec3 push = e.position().subtract(hit);
                if (push.horizontalDistanceSqr() < 1.0e-4) push = look;
                KnockbackManager.launch(e, push, 12.0, 3.8);
            }

            // Carve a wider tunnel, then a much larger bowl at the impact point.
            Set<BlockPos> blocks = new LinkedHashSet<>(TerrainCraterManager.tunnel(eye.add(look), look, hitDist,
                    Math.max(4, c.seriousPunchRadius / 2.0)));
            List<BlockPos> crater = TerrainCraterManager.bowl(hit, c.seriousPunchRadius, c.destructionDepth + 3);
            blocks.addAll(crater);
            DebrisManager.launch(w, p, crater, hit, 1.7, 1.0);
            BlockDestructionManager.destroy(w, p, blocks, eye);

            // Beam, concentric shockwaves, flash and heavy camera impact.
            for (double t = 2; t < hitDist; t += 3) {
                Vec3 wave = eye.add(look.scale(t));
                SaitamaParticleManager.ring(w, wave, 3.2, 26, ParticleTypes.CLOUD, 0.72);
                if (((int) t) % 6 == 2) SaitamaParticleManager.burst(w, ParticleTypes.END_ROD, wave, 10, 1.0, 1.0, 1.0, 0.12);
            }
            SaitamaParticleManager.line(w, eye.add(look), look, hitDist, 0.38, ParticleTypes.EXPLOSION, 0.65);
            SaitamaParticleManager.line(w, eye.add(look).add(0, 0.7, 0), look, hitDist, 0.42, ParticleTypes.END_ROD, 0.8);
            SaitamaParticleManager.arc(w, hit.add(0, 0.4, 0), look, c.seriousPunchRadius * 1.15, 180, 140, ParticleTypes.EXPLOSION);
            SaitamaParticleManager.ring(w, hit.add(0, 0.5, 0), 6, 80, ParticleTypes.EXPLOSION, 1.75);
            SaitamaParticleManager.ring(w, hit.add(0, 1.0, 0), 13, 100, ParticleTypes.POOF, 1.65);
            SaitamaParticleManager.ring(w, hit.add(0, 1.6, 0), 20, 120, ParticleTypes.CLOUD, 1.5);
            SaitamaParticleManager.ring(w, hit.add(0, 2.2, 0), 11, 100, ParticleTypes.END_ROD, 1.1);
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION_EMITTER, hit.add(0, 1, 0), 1, 0, 0, 0, 0);
            SaitamaParticleManager.burst(w, ParticleTypes.CRIT, hit.add(0, 2, 0), 100, 4.0, 2.5, 4.0, 0.4);
            SaitamaParticleManager.burst(w, ParticleTypes.FLASH, hit.add(0, 1, 0), 1, 0, 0, 0, 0);
            SaitamaParticleManager.sound(w, p.position(), ModSounds.BOOM, 2.5f, 0.5f);
            SaitamaParticleManager.sound(w, hit, ModSounds.HEAVY, 3.5f, 0.45f);
            EffectPackets.shakeNear(w, hit, 2.6f, 48);
            EffectPackets.flash(p, 0.9f, 12);
        });

        // Phase 4 - the ground keeps rippling after impact.
        TaskScheduler.later(p, 44, () -> {
            Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
            BlockHitResult hr = w.clip(new ClipContext(eye, eye.add(look.scale(c.seriousPunchLength)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 hit = hr.getLocation();
            TerrainCraterManager.crackRim(w, p, hit, c.seriousPunchRadius, 64);
            SaitamaParticleManager.dust(w, hit.add(0, 2, 0), c.seriousPunchRadius * 0.85, 100);
            SaitamaParticleManager.sound(w, hit, ModSounds.THUNDER, 2.0f, 0.45f);
        });
        TaskScheduler.repeat(p, 48, 4, 8, i -> {
            Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
            Vec3 at = eye.add(look.scale(Math.min(c.seriousPunchLength, 8 + i * 7)));
            double radius = 3.0 + i * 2.8;
            SaitamaParticleManager.ring(w, at.add(0, 0.5 + i * 0.2, 0), radius, 60 + i * 8,
                    i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.END_ROD, 0.85);
            SaitamaParticleManager.burst(w, ParticleTypes.WHITE_ASH, at, 20, radius * 0.35, 1.0, radius * 0.35, 0.1);
        });
    }
}
