package com.saitama.tsb.ability;

import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.combat.*;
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

/** Triggered by an M1 Uppercut while in Serious Mode. Does NOT end Serious Mode. */
public class SeriousSlapAbility {
    public static final String ID = "serious_slap";

    public static boolean use(ServerPlayer p, AwakeningData d) {
        ServerLevel w = p.serverLevel();
        List<LivingEntity> t = HitboxManager.cone(p, 22, 60, 1);
        if (t.isEmpty()) t = HitboxManager.radius(w, p.position(), 16, p, 1);
        if (t.isEmpty()) return false;
        long now = p.getServer().getTickCount();
        if (!CooldownManager.ready(d, ID, now)) return false;
        CooldownManager.start(d, ID, 120, now);
        d.busyUntil = now + 30;
        AnimPacket.play(p, "serious_slap");
        LivingEntity target = t.get(0);
        EffectPackets.title(p, "SERIOUS SLAP!", true);
        KnockbackManager.root(p, 4);
        // chase: dash in 4 steps toward the target
        TaskScheduler.repeat(p, 0, 1, 5, i -> {
            if (!target.isAlive()) return;
            Vec3 tp = target.position();
            Vec3 to = tp.subtract(p.position());
            double dist = Math.sqrt(to.x * to.x + to.z * to.z);
            if (dist > 1.8) {
                Vec3 step = p.position().add(new Vec3(to.x, 0, to.z).normalize().scale(Math.min(dist - 1.5, 4.0)));
                SaitamaParticleManager.afterimage(w, p.position());
                KnockbackManager.teleportFacing(p, new Vec3(step.x, Math.max(p.getY(), tp.y), step.z), tp.add(0, target.getBbHeight() / 2, 0));
                SaitamaParticleManager.line(w, p.position().add(0, 1, 0), to, 2, 0.7, ParticleTypes.CRIT, 0.05);
            }
        });
        // slap
        TaskScheduler.later(p, 7, () -> {
            p.swing(InteractionHand.MAIN_HAND, true);
            if (target.isAlive()) {
                Vec3 dir = target.position().subtract(p.position());
                DamageManager.hit(p, target, 45, true);
                KnockbackManager.launch(target, dir, 5.0, 0.9);
                Vec3 at = target.position().add(0, 1, 0);
                SaitamaParticleManager.ring(w, at, 2.2, 42, ParticleTypes.CLOUD, 1.0);
                SaitamaParticleManager.ring(w, at, 3.5, 52, ParticleTypes.POOF, 0.9);
                SaitamaParticleManager.burst(w, ParticleTypes.CRIT, at, 28, 1.1, 0.9, 1.1, 0.3);
                SaitamaParticleManager.burst(w, ParticleTypes.SWEEP_ATTACK, at, 3, 0.4, 0.4, 0.4, 0);
                SaitamaParticleManager.sound(w, at, ModSounds.IMPACT, 1.2f, 1.6f);
                SaitamaParticleManager.sound(w, at, ModSounds.KNOCKBACK, 1.2f, 0.7f);
            }
            EffectPackets.shakeNear(w, p.position(), 0.9f, 10);
        });
        return true;
    }
}
