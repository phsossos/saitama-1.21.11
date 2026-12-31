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

public class UppercutAbility implements Ability {
    @Override public String id() { return "uppercut"; }
    @Override public String displayName() { return "UPPERCUT"; }
    @Override public int cooldownTicks() { return 240; }
    @Override public int busyTicks() { return 22; }

    @Override
    public void activate(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        KnockbackManager.root(p, 12);
        TaskScheduler.repeat(p, 0, 1, 8, i ->
                SaitamaParticleManager.gather(w, p.position().add(0, 0.8, 0), 1.6, 4, ParticleTypes.CLOUD));
        p.swing(InteractionHand.MAIN_HAND, true);
        TaskScheduler.later(p, 9, () -> {
            p.swing(InteractionHand.OFF_HAND, true);
            Vec3 pos = p.position(), look = p.getViewVector(1f);
            Vec3 fwd = new Vec3(look.x, 0, look.z).normalize();
            List<LivingEntity> hit = HitboxManager.cone(p, 7, 65, 10);
            for (LivingEntity e : hit) {
                DamageManager.hit(p, e, 22, true);
                KnockbackManager.launch(e, fwd, 0.6, 3.0);
            }
            // upward wind column + rising rock particles
            Vec3 base = pos.add(fwd.scale(1.5));
            for (int y = 0; y < 11; y++) {
                SaitamaParticleManager.burst(w, ParticleTypes.CLOUD, base.add(0, y * 0.8, 0), 6, 0.4, 0.25, 0.4, 0.18);
                SaitamaParticleManager.burst(w, ParticleTypes.END_ROD, base.add(0, y * 0.8, 0), 2, 0.25, 0.25, 0.25, 0.12);
            }
            SaitamaParticleManager.ring(w, pos.add(0, 0.2, 0), 2.5, 36, ParticleTypes.POOF, 0.8);
            SaitamaParticleManager.ring(w, pos.add(0, 0.2, 0), 4.0, 48, ParticleTypes.CLOUD, 0.9);
            BlockPosHelper.risingDebris(w, p, base);
            SaitamaParticleManager.ring(w, pos.add(0, 0.1, 0), 1.0, 24, ParticleTypes.POOF, 0.5);
            SaitamaParticleManager.sound(w, pos, ModSounds.CRIT, 1f, 0.7f);
            SaitamaParticleManager.sound(w, pos, ModSounds.HEAVY, 0.8f, 1.5f);
            EffectPackets.shakeNear(w, pos, 0.6f, 10);
            BlockDestructionManager.destroy(w, p, TerrainCraterManager.bowl(base, 2, 1), pos);
        });
    }
}
