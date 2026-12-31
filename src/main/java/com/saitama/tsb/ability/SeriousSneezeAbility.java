package com.saitama.tsb.ability;

import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.combat.*;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

import java.util.List;

/** Triggered by sneaking + M1 in Serious Mode. Does NOT end Serious Mode. */
public class SeriousSneezeAbility {
    public static final String ID = "serious_sneeze";

    public static boolean use(ServerPlayer p, AwakeningData d) {
        ServerLevel w = p.serverLevel();
        List<LivingEntity> t = HitboxManager.radius(w, p.position(), 20, p, 1);
        if (t.isEmpty()) return false;
        long now = p.getServer().getTickCount();
        if (!CooldownManager.ready(d, ID, now)) return false;
        CooldownManager.start(d, ID, 200, now);
        d.busyUntil = now + 40;
        AnimPacket.play(p, "serious_sneeze");
        LivingEntity target = t.get(0);
        EffectPackets.title(p, "SERIOUS SNEEZE!", true);
        KnockbackManager.root(p, 34);
        // move to a spot 3 blocks from the target
        Vec3 tp = target.position();
        Vec3 away = p.position().subtract(tp);
        away = new Vec3(away.x, 0, away.z).lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : new Vec3(away.x, 0, away.z).normalize();
        SaitamaParticleManager.afterimage(w, p.position());
        KnockbackManager.teleportFacing(p, tp.add(away.scale(3.0)), tp.add(0, target.getBbHeight() / 2, 0));
        // inhale
        TaskScheduler.repeat(p, 2, 1, 12, i -> {
            SaitamaParticleManager.gather(w, p.getEyePosition(), 3.5 - i * 0.2, 8, ParticleTypes.CLOUD);
            if (i == 0) SaitamaParticleManager.sound(w, p.position(), ModSounds.WIND, 1f, 1.8f);
        });
        // ACHOO
        TaskScheduler.later(p, 16, () -> {
            Vec3 eye = p.getEyePosition();
            Vec3 aim = target.isAlive() ? target.position().add(0, target.getBbHeight() / 2, 0).subtract(eye).normalize()
                    : p.getViewVector(1f);
            KnockbackManager.teleportFacing(p, p.position(), eye.add(aim));
            Vec3 end = eye.add(aim.scale(30));
            BlockHitResult hr = w.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, p));
            double dist = hr.getType() == HitResult.Type.BLOCK ? eye.distanceTo(hr.getLocation()) : 30;
            for (LivingEntity e : HitboxManager.capsule(w, p, eye, eye.add(aim.scale(dist)), 4.8, 36)) {
                DamageManager.hit(p, e, 34, true);
                KnockbackManager.launch(e, aim, 6.0, 0.5);
                // targets that were already near a wall take extra impact damage
                Vec3 behind = e.position().add(0, e.getBbHeight() / 2, 0).add(aim.scale(5));
                BlockHitResult wall = w.clip(new ClipContext(e.position().add(0, e.getBbHeight() / 2, 0), behind,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                if (wall.getType() == HitResult.Type.BLOCK) DamageManager.hit(p, e, 20, true);
            }
            BlockDestructionManager.destroy(w, p, TerrainCraterManager.tunnel(eye.add(aim), aim, Math.min(dist, 20), 2.0), eye);
            SaitamaParticleManager.line(w, eye.add(aim), aim, dist, 0.6, ParticleTypes.CLOUD, 1.0);
            SaitamaParticleManager.line(w, eye.add(aim).add(0, 0.8, 0), aim, dist, 0.9, ParticleTypes.WHITE_ASH, 1.2);
            SaitamaParticleManager.line(w, eye.add(aim).add(0, -0.8, 0), aim, dist, 1.1, ParticleTypes.END_ROD, 0.5);   // wind beam
            SaitamaParticleManager.line(w, eye.add(aim), aim, dist, 1.5, ParticleTypes.WHITE_ASH, 1.2);
            for (double t2 = 3; t2 < dist; t2 += 6) SaitamaParticleManager.ring(w, eye.add(aim.scale(t2)), 2.5, 16, ParticleTypes.POOF, 0.5);
            SaitamaParticleManager.dust(w, hr.getLocation(), 4.5, 70);
            SaitamaParticleManager.ring(w, hr.getLocation(), 5, 60, ParticleTypes.POOF, 1.1);
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, hr.getLocation(), 5, 1.2, 0.8, 1.2, 0.04);
            SaitamaParticleManager.sound(w, p.position(), ModSounds.BOOM, 2f, 1.2f);
            EffectPackets.shakeNear(w, p.position(), 1.3f, 20);
        });
        return true;
    }
}
