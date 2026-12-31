package com.saitama.tsb.combat;

import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.ability.SeriousSlapAbility;
import com.saitama.tsb.ability.SeriousSneezeAbility;
import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.level.block.state.BlockState;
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

import java.util.List;

/** M1 system: 4-hit combo, Downslam, Uppercut, and the Serious Mode M1 variants (Slap / Sneeze). */
public final class CombatManager {
    public static void handleM1(ServerPlayer p) {
        SaitamaConfig cfg = SaitamaConfig.I;
        AwakeningData d = AwakeningManager.peek(p);
        if (d == null || !d.enabled || !cfg.enableSaitamaMode || !p.isAlive() || p.isSpectator()) return;
        long now = p.getServer().getTickCount();
        if (d.blocking) return;
        if (now - d.lastM1 < cfg.m1IntervalTicks || now < d.busyUntil) return;
        if (d.tide) {                     // Lam Trieu has a separate M1 combo
            com.saitama.tsb.ability.TideAbilities.combo(p, d, now);
            return;
        }
        if (d.kj) {                       // KJ has a separate M1 system
            KjCombat.combo(p, d, now);
            return;
        }
        ServerLevel w = p.serverLevel();
        float pitch = p.getXRot();

        if (!p.onGround() && pitch > 35) {
            if (downslam(p, d, w, now)) return;
        } else if (pitch < -35 && p.onGround()) {
            if (d.serious && !d.kj && SeriousSlapAbility.use(p, d)) { d.lastM1 = now; return; }
            if (uppercut(p, d, w, now)) return;
        } else if (d.serious && !d.kj && p.isShiftKeyDown()) {
            if (SeriousSneezeAbility.use(p, d)) { d.lastM1 = now; return; }
        }
        punch(p, d, w, now);
    }

    private static void punch(ServerPlayer p, AwakeningData d, ServerLevel w, long now) {
        SaitamaConfig cfg = SaitamaConfig.I;
        if (now - d.lastM1 > cfg.comboResetTicks) d.combo = 0;
        d.lastM1 = now;
        final int idx = d.combo;
        final boolean finisher = idx == 3;
        d.combo = (idx + 1) % 4;
        d.busyUntil = Math.max(d.busyUntil, now + 3);
        AnimPacket.play(p, "m1_" + idx);
        p.swing(idx % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
        TaskScheduler.later(p, 2, () -> {                    // wind-up before the hit lands
            Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
            List<LivingEntity> hits = HitboxManager.cone(p, cfg.attackRange + 1.5, 50, 6);
            for (LivingEntity e : hits) {
                DamageManager.hit(p, e, finisher ? 18 : 4 + idx * 2, true);
                if (finisher) KnockbackManager.launch(e, look, 3.4, 0.8);
                else KnockbackManager.launch(e, look, 0.25, 0.1);
            }
            Vec3 fist = eye.add(look.scale(1.6)).add(0, -0.4, 0);
            SaitamaParticleManager.burst(w, ParticleTypes.CLOUD, fist, finisher ? 10 : 4, 0.3, 0.3, 0.3, 0.05);
            SaitamaParticleManager.burst(w, ParticleTypes.CRIT, fist, finisher ? 18 : 8, 0.5, 0.5, 0.5, 0.25);
            SaitamaParticleManager.burst(w, ParticleTypes.ENCHANTED_HIT, fist, finisher ? 12 : 4, 0.35, 0.35, 0.35, 0.18);
            SaitamaParticleManager.sound(w, p.position(), finisher ? ModSounds.KNOCKBACK : ModSounds.PUNCH, 1f, 0.9f + idx * 0.1f);
            if (finisher) {
                EffectPackets.shakeNear(w, p.position(), 0.35f, 6);
                SaitamaParticleManager.ring(w, fist, 1.6, 28, ParticleTypes.POOF, 0.55);
                SaitamaParticleManager.ring(w, fist, 2.8, 36, ParticleTypes.CLOUD, 0.7);
                SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, fist, 3, 0.7, 0.5, 0.7, 0.02);
                if (cfg.m1BreaksWeakBlocks) breakWeak(p, w, eye, look);
            }
        });
    }

    private static void breakWeak(ServerPlayer p, ServerLevel w, Vec3 eye, Vec3 look) {
        BlockHitResult hr = w.clip(new ClipContext(eye, eye.add(look.scale(3)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, p));
        if (hr.getType() != HitResult.Type.BLOCK) return;
        BlockPos b = hr.getBlockPos();
        BlockState s = w.getBlockState(b);
        if (s.getDestroySpeed(w, b) <= 0.8f) BlockDestructionManager.destroy(w, p, List.of(b), eye);
    }

    private static boolean uppercut(ServerPlayer p, AwakeningData d, ServerLevel w, long now) {
        if (!CooldownManager.ready(d, "m1_uppercut", now)) return false;
        CooldownManager.start(d, "m1_uppercut", 50, now);
        d.lastM1 = now; d.busyUntil = now + 14;
        AnimPacket.play(p, "m1_up");
        p.swing(InteractionHand.MAIN_HAND, true);
        TaskScheduler.later(p, 3, () -> {
            Vec3 pos = p.position(), look = p.getViewVector(1f);
            Vec3 fwd = new Vec3(look.x, 0, look.z).normalize();
            for (LivingEntity e : HitboxManager.cone(p, 6, 65, 8)) {
                DamageManager.hit(p, e, 16, true);
                KnockbackManager.launch(e, fwd, 0.3, 1.5);
            }
            Vec3 base = pos.add(fwd.scale(1.2));
            for (int y = 0; y < 8; y++) {
                SaitamaParticleManager.burst(w, ParticleTypes.CLOUD, base.add(0, y * 0.7, 0), 6, 0.4, 0.3, 0.4, 0.2);
                SaitamaParticleManager.burst(w, ParticleTypes.CRIT, base.add(0, y * 0.7, 0), 3, 0.3, 0.3, 0.3, 0.18);
            }
            SaitamaParticleManager.dust(w, pos.add(0, 0.2, 0), 0.6, 10);   // dust at the starting point
            SaitamaParticleManager.sound(w, pos, ModSounds.CRIT, 1f, 0.8f);
            EffectPackets.shakeNear(w, pos, 0.3f, 6);
        });
        return true;
    }

    private static boolean downslam(ServerPlayer p, AwakeningData d, ServerLevel w, long now) {
        if (!CooldownManager.ready(d, "m1_downslam", now)) return false;
        CooldownManager.start(d, "m1_downslam", 60, now);
        d.lastM1 = now; d.busyUntil = now + 40;
        AnimPacket.play(p, "m1_down");
        p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 fwd = p.getViewVector(1f);
        p.setDeltaMovement(fwd.x * 0.3, -2.4, fwd.z * 0.3);
        p.hurtMarked = true;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
        boolean[] done = {false};
        TaskScheduler.repeat(p, 1, 1, 30, i -> {
            if (done[0]) return;
            if (!p.onGround()) {
                SaitamaParticleManager.burst(w, ParticleTypes.CLOUD, p.position().add(0, 0.5, 0), 2, 0.2, 0.4, 0.2, 0.05);
                return;
            }
            done[0] = true;
            Vec3 at = p.position();
            for (LivingEntity e : HitboxManager.radius(w, at, 6.0, p, 20)) {
                DamageManager.hit(p, e, 20, true);
                KnockbackManager.launch(e, e.position().subtract(at), 1.0, -0.2);   // slammed down & out
            }
            SaitamaParticleManager.ring(w, at.add(0, 0.2, 0), 2.5, 40, ParticleTypes.CLOUD, 0.8);
            SaitamaParticleManager.ring(w, at.add(0, 0.25, 0), 4.5, 56, ParticleTypes.POOF, 1.0);
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, at.add(0, 0.6, 0), 4, 0.8, 0.4, 0.8, 0.04);   // circular dust
            SaitamaParticleManager.ring(w, at.add(0, 0.2, 0), 3.5, 40, ParticleTypes.POOF, 0.6);    // shockwave
            SaitamaParticleManager.sound(w, at, ModSounds.HEAVY, 1.2f, 1.1f);
            EffectPackets.shakeNear(w, at, 0.7f, 10);
            BlockDestructionManager.destroy(w, p, TerrainCraterManager.bowl(at.add(0, -1, 0), 3, 2), at);  // small pit
        });
        return true;
    }
}
