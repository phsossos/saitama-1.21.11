package com.saitama.tsb.particle;

import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/** Server-side particle/sound helpers; ServerLevel.spawnParticles syncs to nearby clients. */
public final class SaitamaParticleManager {
    private static final Random R = new Random();

    private static int q(int n) { return Math.max(1, (int) Math.round(n * SaitamaConfig.I.particleQuality)); }

    public static void burst(ServerLevel w, ParticleOptions e, Vec3 p, int n, double dx, double dy, double dz, double speed) {
        if (!SaitamaConfig.I.enableParticles) return;
        w.sendParticles(e, p.x, p.y, p.z, q(n), dx, dy, dz, speed);
    }

    /** Expanding ring: count=0 trick makes the offset the particle velocity. */
    public static void ring(ServerLevel w, Vec3 c, double r, int pts, ParticleOptions e, double speed) {
        if (!SaitamaConfig.I.enableParticles) return;
        int n = q(pts);
        double si = SaitamaConfig.I.shockwaveIntensity;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, dx = Math.cos(a), dz = Math.sin(a);
            w.sendParticles(e, c.x + dx * r, c.y, c.z + dz * r, 0, dx, 0.05, dz, speed * si);
        }
    }

    public static void line(ServerLevel w, Vec3 from, Vec3 dir, double len, double step, ParticleOptions e, double spread) {
        Vec3 d = dir.normalize();
        for (double t = 0; t < len; t += step) burst(w, e, from.add(d.scale(t)), 1, spread, spread, spread, 0.02);
    }

    /** Fan-shaped shockwave arc in front of origin. */
    public static void arc(ServerLevel w, Vec3 origin, Vec3 dir, double r, double halfAngleDeg, int pts, ParticleOptions e) {
        if (!SaitamaConfig.I.enableParticles) return;
        int n = q(pts);
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(-halfAngleDeg + 2 * halfAngleDeg * i / Math.max(1, n - 1));
            double c = Math.cos(a), s = Math.sin(a);
            double dx = dir.x * c - dir.z * s, dz = dir.x * s + dir.z * c;
            w.sendParticles(e, origin.x + dx * r, origin.y, origin.z + dz * r, 0, dx, 0.02, dz, 0.5 * SaitamaConfig.I.shockwaveIntensity);
        }
    }

    public static void gather(ServerLevel w, Vec3 center, double r, int n, ParticleOptions e) {
        if (!SaitamaConfig.I.enableParticles) return;
        for (int i = 0; i < q(n); i++) {
            Vec3 v = new Vec3(R.nextGaussian(), R.nextGaussian(), R.nextGaussian()).normalize();
            w.sendParticles(e, center.x + v.x * r, center.y + v.y * r, center.z + v.z * r, 0, -v.x, -v.y, -v.z, 0.25);
        }
    }

    public static void afterimage(ServerLevel w, Vec3 pos) {
        if (!SaitamaConfig.I.enableParticles) return;
        int n = (int) Math.round(6 * SaitamaConfig.I.afterimageQuality);
        for (int i = 0; i < n; i++)
            w.sendParticles(i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.ENCHANTED_HIT,
                    pos.x, pos.y + i * 0.3, pos.z, 1, 0.2, 0.1, 0.2, 0.01);
    }

    public static void dust(ServerLevel w, Vec3 c, double spread, int n) {
        burst(w, ParticleTypes.CLOUD, c, n, spread, 0.4, spread, 0.08);
        burst(w, ParticleTypes.LARGE_SMOKE, c, n / 2, spread, 0.3, spread, 0.04);
    }

    public static void blockBurst(ServerLevel w, Vec3 p, BlockState s, int n, double spread) {
        burst(w, new BlockParticleOption(ParticleTypes.BLOCK, s), p, n, spread, spread, spread, 0.15);
    }

    public static void sound(ServerLevel w, Vec3 p, SoundEvent e, float vol, float pitch) {
        if (SaitamaConfig.I.enableSounds) w.playSound(null, p.x, p.y, p.z, e, SoundSource.PLAYERS, vol, pitch);
    }
}
