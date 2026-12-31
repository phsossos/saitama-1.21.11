package com.saitama.tsb.combat;

import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class KnockbackManager {
    /** Every mob is thrown, bosses and giants included. Only a boss in its transformation cutscene stays put. */
    public static void launch(LivingEntity t, Vec3 dir, double horiz, double vert) {
        if (t instanceof com.saitama.tsb.entity.TideEntity boss) {
            if (boss.phase() == com.saitama.tsb.entity.TideEntity.TRANSFORMING || boss.countering()) return;
            if (horiz >= 1.0 || Math.abs(vert) >= 0.45) boss.stagger(14);      // a heavy hit breaks off his move
        }
        double m = SaitamaConfig.I.knockbackMultiplier;
        Vec3 h = new Vec3(dir.x, 0, dir.z);
        h = h.lengthSqr() > 1e-6 ? h.normalize() : Vec3.ZERO;
        t.setDeltaMovement(h.x * horiz * m, vert * m, h.z * horiz * m);
        t.hurtMarked = true;
        if (t instanceof ServerPlayer sp) sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
    }

    /** Keep a grabbed target in place, whatever its size. A grab also beats the boss's counter. */
    public static void hold(LivingEntity t, Vec3 pos) {
        if (t instanceof com.saitama.tsb.entity.TideEntity boss) {
            if (boss.phase() == com.saitama.tsb.entity.TideEntity.TRANSFORMING) return;
            boss.stagger(10);
        }
        t.teleportTo(pos.x, pos.y, pos.z);
        t.setDeltaMovement(Vec3.ZERO);
        t.fallDistance = 0;
    }

    /** Freeze the player's movement for a number of ticks (stance / wind-up). */
    public static void root(ServerPlayer p, int ticks) {
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TaskScheduler.scaled(ticks), 6, false, false, false));
    }

    /** Teleport only when the destination is free of collisions. */
    public static boolean teleportFacing(ServerPlayer p, Vec3 dest, Vec3 lookAt) {
        if (!p.serverLevel().noCollision(p, p.getBoundingBox().move(dest.subtract(p.position())))) return false;
        Vec3 eye = dest.add(0, p.getEyeHeight(), 0);
        Vec3 d = lookAt.subtract(eye);
        float yaw = (float) (Mth.atan2(d.z, d.x) * 57.29578) - 90f;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 57.29578);
        p.connection.teleport(dest.x, dest.y, dest.z, yaw, pitch);
        return true;
    }
}
