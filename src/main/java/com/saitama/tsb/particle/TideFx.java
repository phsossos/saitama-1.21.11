package com.saitama.tsb.particle;

import com.saitama.tsb.combat.KjCombat;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the water effects. Shaped particles are sent with count 0, so the three velocity
 * fields carry a vector: the ring normal, wave heading or trail segment, and its length is the size.
 */
public final class TideFx {
    private static void shape(ServerLevel w, SimpleParticleType type, Vec3 at, double a, double b, double c) {
        if (SaitamaConfig.I.enableParticles) w.sendParticles(type, at.x, at.y, at.z, 0, a, b, c, 1.0);
    }

    private static int q(int n) { return Math.max(1, (int) Math.round(n * SaitamaConfig.I.particleQuality)); }

    private static Vec3 unit(Vec3 v) { return v.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : v.normalize(); }

    public static void ripple(ServerLevel w, Vec3 at, double radius) {
        shape(w, ModParticles.RIPPLE.get(), at.add(0, 0.07, 0), 0, radius, 0);
    }

    public static void halo(ServerLevel w, Vec3 at, Vec3 normal, double radius) {
        Vec3 n = unit(normal).scale(radius);
        shape(w, ModParticles.HALO.get(), at, n.x, n.y, n.z);
    }

    /** A crest that rolls along the ground in the given heading. */
    public static void wave(ServerLevel w, Vec3 at, Vec3 heading, double height) {
        Vec3 f = unit(new Vec3(heading.x, 0, heading.z));
        shape(w, ModParticles.WAVE.get(), at, f.x, height, f.z);
    }

    public static void crescent(ServerLevel w, Vec3 at, double size, double roll) {
        shape(w, ModParticles.CRESCENT.get(), at, size, roll, 0);
    }

    public static void streak(ServerLevel w, Vec3 from, Vec3 to) {
        Vec3 seg = to.subtract(from);
        if (seg.lengthSqr() > 0.01) shape(w, ModParticles.STREAK.get(), from.add(seg.scale(0.5)), seg.x, seg.y, seg.z);
    }

    public static void splash(ServerLevel w, Vec3 at, int n, double spread, double speed) {
        SaitamaParticleManager.burst(w, ModParticles.SPLASH.get(), at, n, spread, spread * 0.6, spread, speed);
    }

    public static void foam(ServerLevel w, Vec3 at, int n, double spread) {
        SaitamaParticleManager.burst(w, ModParticles.FOAM.get(), at, n, spread, spread * 0.5, spread, 0.04);
    }

    /** Droplets thrown the way the blow travels. */
    public static void spray(ServerLevel w, Vec3 at, Vec3 dir, int n, double speed) {
        if (!SaitamaConfig.I.enableParticles) return;
        Vec3 d = unit(dir);
        var r = w.getRandom();
        for (int i = 0; i < q(n); i++)
            shape(w, ModParticles.SPLASH.get(), at,
                    (d.x + r.nextGaussian() * 0.35) * speed, (d.y + r.nextGaussian() * 0.35) * speed,
                    (d.z + r.nextGaussian() * 0.35) * speed);
    }

    /** Lines of motion behind a moving body; call each tick of a dash with its last position. */
    public static void trail(ServerLevel w, Vec3 from, Vec3 to) {
        streak(w, from.add(0, 1.45, 0), to.add(0, 1.45, 0));
        streak(w, from.add(0, 0.95, 0), to.add(0, 0.95, 0));
        streak(w, from.add(0, 0.35, 0), to.add(0, 0.35, 0));
        foam(w, to.add(0, 0.15, 0), 2, 0.25);
    }

    /** One connected blow: slash arc, shock ring facing the hit, spray and foam. */
    public static void strike(ServerLevel w, Vec3 at, Vec3 dir, double size, double roll) {
        crescent(w, at, size, roll);
        halo(w, at, dir, size * 0.75);
        spray(w, at, dir, (int) (7 * size), 0.35);
        foam(w, at, 2, 0.15);
        SaitamaParticleManager.sound(w, at, ModSounds.PUNCH, 1.1f, 0.95f + w.getRandom().nextFloat() * 0.3f);
        SaitamaParticleManager.sound(w, at, SoundEvents.PLAYER_SPLASH, 0.5f, 1.5f);
        EffectPackets.shakeNear(w, at, (float) (0.2 * size), 5);
    }

    /** Impact with the ground: ripples, a foam ring, torn-up blocks and a rumble. */
    public static void slam(ServerLevel w, Vec3 at, double r) {
        ripple(w, at, r);
        ripple(w, at, r * 0.55);
        int n = q((int) (r * 9));
        BlockState ground = w.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            Vec3 p = at.add(Math.cos(a) * r * 0.6, 0.15, Math.sin(a) * r * 0.6);
            if (!ground.isAir()) SaitamaParticleManager.blockBurst(w, p, ground, 4, 0.25);
            shape(w, ModParticles.SPLASH.get(), p, Math.cos(a) * 0.25, 0.45, Math.sin(a) * 0.25);
            if (i % 3 == 0) foam(w, p, 2, 0.4);
        }
        KjCombat.fakeCrater(w, at, Math.min(5, r * 0.5));
        SaitamaParticleManager.sound(w, at, ModSounds.HEAVY, 1.8f, 0.8f);
        SaitamaParticleManager.sound(w, at, SoundEvents.GENERIC_SPLASH, 2f, 0.6f);
        EffectPackets.shakeNear(w, at, (float) Math.min(2.5, 0.3 + r * 0.18), 14);
    }

    /** A pillar of water bursting upwards. */
    public static void column(ServerLevel w, Vec3 at, double height) {
        ripple(w, at, 2.2);
        for (double y = 0; y < height; y += 0.45) {
            double r = 0.55 + y * 0.08;
            splash(w, at.add(0, y, 0), 6, r * 0.5, 0.12);
            foam(w, at.add(0, y, 0), 2, r * 0.6);
            if (((int) (y / 0.45)) % 3 == 0) halo(w, at.add(0, y, 0), new Vec3(0, 1, 0), r + 0.5);
        }
        SaitamaParticleManager.sound(w, at, SoundEvents.TRIDENT_RIPTIDE_2, 1.4f, 0.8f);
    }

    /** One frame of a four-armed whirlpool lying on the ground; age makes it turn. */
    public static void whirlpool(ServerLevel w, Vec3 c, double radius, int age) {
        for (int arm = 0; arm < 4; arm++) {
            double base = age * 0.32 + arm * Math.PI / 2;
            Vec3 prev = null;
            for (int j = 0; j <= 4; j++) {
                double r = radius * (1 - j / 5.0), a = base + j * 0.55;
                Vec3 p = c.add(Math.cos(a) * r, 0.12 + j * 0.05, Math.sin(a) * r);
                if (prev != null) streak(w, prev, p);
                if (j == 0) splash(w, p, 2, 0.15, 0.1);
                prev = p;
            }
        }
        if (age % 6 == 0) ripple(w, c, radius);
    }

    /** Water closing around a body from the feet up (closed goes 0..1). */
    public static void shell(ServerLevel w, Vec3 centre, double radius, double closed, int age) {
        int n = q(46);
        for (int i = 0; i < n; i++) {
            double y = (i / (double) n) * 2 - 1, a = i * 2.39996 + age * 0.16, h = Math.sqrt(1 - y * y);
            if (y > -1 + 2 * closed) continue;
            Vec3 p = centre.add(Math.cos(a) * h * radius, y * radius, Math.sin(a) * h * radius);
            if (i % 4 == 0) foam(w, p, 1, 0.05);
            else shape(w, ModParticles.SPLASH.get(), p, -Math.sin(a) * 0.14, 0.02, Math.cos(a) * 0.14);
        }
    }
}
