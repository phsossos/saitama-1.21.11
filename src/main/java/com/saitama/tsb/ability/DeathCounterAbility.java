package com.saitama.tsb.ability;

import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.combat.*;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public class DeathCounterAbility implements Ability {
    private static final int WINDOW = 200; // 10 seconds
    @Override public String id() { return "death_counter"; }
    @Override public String displayName() { return "DEATH COUNTER"; }
    @Override public int cooldownTicks() { return 400; }
    @Override public int busyTicks() { return WINDOW; }

    @Override
    public void activate(ServerPlayer p) {
        AwakeningData d = AwakeningManager.get(p);
        ServerLevel w = p.serverLevel();
        d.counterUntil = p.getServer().getTickCount() + WINDOW;
        KnockbackManager.root(p, WINDOW);
        SaitamaParticleManager.sound(w, p.position(), ModSounds.WIND, 0.8f, 0.5f);
        TaskScheduler.repeat(p, 0, 8, WINDOW / 8, i -> {
            if (AwakeningManager.get(p).counterUntil < 0) return;
            SaitamaParticleManager.gather(w, p.position().add(0, 1, 0), 1.5, 5, ParticleTypes.END_ROD);
        });
    }

    /** Called from ALLOW_DAMAGE. Returns true when the damage was cancelled and a counter started. */
    public static boolean tryCounter(ServerPlayer p, DamageSource src) {
        AwakeningData d = AwakeningManager.peek(p);
        if (d == null || !d.enabled || d.counterUntil < 0) return false;
        if (!(src.getEntity() instanceof LivingEntity target) || target == p || !target.isAlive()) return false;
        long now = p.getServer().getTickCount();
        if (now > d.counterUntil) return false;
        d.counterUntil = -1;
        d.busyUntil = now + Math.round(14 * com.saitama.tsb.combat.Timing.of("counter_strike"));
        AnimPacket.play(p, "counter_strike");
        d.dirty = true;
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        ServerLevel w = p.serverLevel();
        EffectPackets.title(p, "COUNTER!", true);

        Vec3 from = p.position();
        SaitamaParticleManager.afterimage(w, from);
        Vec3 tl = target.getViewVector(1f);
        Vec3 behind = target.position().subtract(new Vec3(tl.x, 0, tl.z).normalize().scale(1.6));
        if (!KnockbackManager.teleportFacing(p, behind, target.position().add(0, target.getBbHeight() / 2, 0))) {
            KnockbackManager.teleportFacing(p, target.position().add(1.2, 0, 0), target.position().add(0, 1, 0));
        }
        SaitamaParticleManager.afterimage(w, p.position());
        SaitamaParticleManager.ring(w, p.position().add(0, 0.2, 0), 1.0, 20, ParticleTypes.CLOUD, 0.6);
        SaitamaParticleManager.sound(w, p.position(), ModSounds.BOOM, 1f, 1.6f);
        EffectPackets.shakeNear(w, p.position(), 0.6f, 6);

        TaskScheduler.later(p, Math.round(4 * com.saitama.tsb.combat.Timing.of("counter_strike")), () -> {
            p.swing(InteractionHand.MAIN_HAND, true);
            Vec3 pos = target.position();
            Vec3 dir = pos.subtract(p.position());
            if (target.isAlive()) {
                DamageManager.hit(p, target, 60, true);
                KnockbackManager.launch(target, dir, 6.0, 1.4);
            }
            SaitamaParticleManager.ring(w, pos.add(0, 0.2, 0), 1.5, 40, ParticleTypes.CLOUD, 1.0);
            SaitamaParticleManager.ring(w, pos.add(0, 0.2, 0), 3.0, 50, ParticleTypes.POOF, 0.8);
            SaitamaParticleManager.dust(w, pos, 1.5, 30);
            SaitamaParticleManager.sound(w, pos, ModSounds.HEAVY, 1.5f, 0.8f);
            SaitamaParticleManager.sound(w, pos, ModSounds.IMPACT, 1f, 1.0f);
            EffectPackets.shakeNear(w, pos, 1.6f, 20);
            EffectPackets.flash(p, 0.5f, 6);
            BlockDestructionManager.destroy(w, p, TerrainCraterManager.bowl(pos, 3, 2), pos);
            TerrainCraterManager.crackRim(w, p, pos, 3, 12);
        });
        return true;
    }

}
