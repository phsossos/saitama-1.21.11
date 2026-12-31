package com.saitama.tsb.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public final class HitboxManager {
    private static boolean valid(LivingEntity e, Entity self) {
        return e != self && e.isAlive() && !e.isSpectator()
                && (!(self instanceof ServerPlayer sp) || KjCombat.allowed(sp, e));
    }

    /** Living entities inside a view cone, nearest first. */
    public static List<LivingEntity> cone(ServerPlayer p, double range, double halfAngleDeg, int max) {
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
        double cos = Math.cos(Math.toRadians(halfAngleDeg));
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(range + 1), e -> {
            if (!valid(e, p)) return false;
            Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(eye);
            double dist = to.length();
            if (dist > range + e.getBbWidth()) return false;
            return dist < 1.2 || to.normalize().dot(look) >= cos;
        }).stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(max).toList();
    }

    public static List<LivingEntity> radius(ServerLevel w, Vec3 c, double r, Entity exclude, int max) {
        return w.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> valid(e, exclude)
                && e.position().distanceToSqr(c) <= r * r).stream()
                .sorted(Comparator.comparingDouble(e -> e.position().distanceToSqr(c))).limit(max).toList();
    }

    /** Entities close to the segment from..to (a thick ray). */
    public static List<LivingEntity> capsule(ServerLevel w, Entity self, Vec3 from, Vec3 to, double r, int max) {
        Vec3 seg = to.subtract(from);
        double len2 = Math.max(1e-6, seg.lengthSqr());
        return w.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(r + 1), e -> {
            if (!valid(e, self)) return false;
            Vec3 c = e.position().add(0, e.getBbHeight() / 2, 0);
            double t = Math.max(0, Math.min(1, c.subtract(from).dot(seg) / len2));
            return from.add(seg.scale(t)).distanceToSqr(c) <= (r + e.getBbWidth() / 2) * (r + e.getBbWidth() / 2);
        }).stream().sorted(Comparator.comparingDouble(e -> e.position().distanceToSqr(from))).limit(max).toList();
    }
}
