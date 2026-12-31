package com.saitama.tsb.ability;

import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.awakening.SeriousModeManager;
import com.saitama.tsb.combat.*;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.ModParticles;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.particle.TideFx;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Lam Trieu as a player character. A separate implementation from the boss (TideEntity):
 * player input, player cooldowns and player hitboxes. Form 2 (Springtide) is AwakeningData.serious.
 * Each move id is also the name of its body animation.
 */
public final class TideAbilities {
    private static final class Move implements Ability {
        private final String id, name; private final int cooldown, busy;
        private final Predicate<ServerPlayer> can; private final Consumer<ServerPlayer> run;
        Move(String id, String name, int cooldown, int busy, Predicate<ServerPlayer> can, Consumer<ServerPlayer> run) {
            this.id = id; this.name = name; this.cooldown = cooldown; this.busy = busy; this.can = can; this.run = run;
        }
        @Override public String id() { return id; }
        @Override public String displayName() { return name; }
        @Override public int cooldownTicks() { return cooldown; }
        @Override public int busyTicks() { return busy; }
        @Override public boolean canActivate(ServerPlayer p) { return can.test(p); }
        @Override public void activate(ServerPlayer p) { run.accept(p); }
    }

    public static final Ability[] CALM = {
            new Move("tide_breaker", "BREAKER CHAIN", 160, 44, p -> true, TideAbilities::breakerChain),
            new Move("tide_undertow", "UNDERTOW THROW", 240, 38, p -> find(p, 6) != null, TideAbilities::undertow),
            new Move("tide_slip", "SLIPSTREAM", 260, 30, p -> true, TideAbilities::slipstream),
            new Move("tide_surf", "RISING SURF", 200, 36, p -> true, TideAbilities::risingSurf)};
    public static final Ability[] SPRINGTIDE = {
            new Move("tide_leviathan", "LEVIATHAN PALM", 240, 46, p -> true, TideAbilities::leviathanPalm),
            new Move("tide_maelstrom", "MAELSTROM", 400, 58, p -> true, TideAbilities::maelstrom),
            new Move("tide_blitz", "HUNDRED TIDES", 260, 46, p -> find(p, 14) != null, TideAbilities::hundredTides),
            new Move("tide_abyss", "ABYSS CRASH", 900, 64, p -> true, TideAbilities::abyssCrash)};

    // ---------------- M1 ----------------

    public static void combo(ServerPlayer p, AwakeningData d, long now) {
        if (now - d.lastM1 > SaitamaConfig.I.comboResetTicks) d.combo = 0;
        d.lastM1 = now;
        int idx = d.combo;
        boolean last = idx == 3;
        d.combo = (idx + 1) % 4;
        d.busyUntil = now + (last ? 13 : 5);
        ServerLevel w = p.serverLevel();
        AnimPacket.play(p, "tide_m1_" + idx);
        swing(p, idx);
        TaskScheduler.later(p, last ? 4 : 2, () -> {
            Vec3 look = p.getViewVector(1f);
            List<LivingEntity> hits = HitboxManager.cone(p, SaitamaConfig.I.attackRange + (last ? 0.8 : 0), last ? 55 : 45, last ? 4 : 2);
            if (hits.isEmpty()) {           // the swing still shows in the air
                TideFx.crescent(w, p.getEyePosition().add(look.scale(1.6)).add(0, -0.35, 0), last ? 1.3 : 0.7, idx % 2 == 0 ? 0.5 : -0.5);
                SaitamaParticleManager.sound(w, p.position(), ModSounds.SWEEP, 0.5f, 1.2f);
                return;
            }
            for (LivingEntity t : hits) {
                hit(p, t, last ? 12 : 4 + idx);
                TideFx.strike(w, mid(t), look, last ? 1.7 : 0.9, idx % 2 == 0 ? 0.5 : -0.5);
                KnockbackManager.launch(t, look, last ? 2.2 : 0.2, last ? 0.6 : 0.08);
            }
        });
    }

    // ---------------- form 1: Tide ----------------

    private static void breakerChain(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        LivingEntity[] found = {null};
        dash(p, 8, 0.8, found);
        int[] hits = {9, 14, 18, 23, 28};
        for (int i = 0; i < hits.length; i++) {
            int n = i;
            TaskScheduler.later(p, hits[i], () -> {
                LivingEntity t = found[0] != null ? found[0] : find(p, 4);
                if (t == null || !close(p, t, 5)) return;
                found[0] = t;
                KnockbackManager.hold(t, front(p, 1.6));
                hit(p, t, 4);
                swing(p, n);
                TideFx.strike(w, mid(t).add(0, (n % 2) * 0.4 - 0.2, 0), flat(p), 1.0, n * 1.3);
            });
        }
        TaskScheduler.later(p, 34, () -> {
            Vec3 at = p.position().add(flat(p).scale(1.6));
            TideFx.wave(w, at, flat(p), 2.4);
            LivingEntity t = found[0];
            if (t == null || !close(p, t, 6)) return;
            hit(p, t, 12);
            TideFx.strike(w, mid(t), flat(p), 2.3, 1.57);
            KnockbackManager.launch(t, flat(p), 2.6, 0.6);
        });
    }

    private static void undertow(ServerPlayer p) {
        LivingEntity t = find(p, 6);
        if (t == null) return;
        ServerLevel w = p.serverLevel();
        Vec3 dir = flat(p);
        KnockbackManager.root(p, 30);
        for (int i = 0; i <= 10; i++) {
            int n = i;
            TaskScheduler.later(p, 5 + i, () -> {                       // over the shoulder, front to back
                if (!close(p, t, 9)) return;
                double a = Math.PI * n / 10.0;
                Vec3 to = p.position().add(dir.scale(Math.cos(a) * 1.5)).add(0, Math.sin(a) * 2.2, 0);
                TideFx.streak(w, t.position().add(0, 1, 0), to.add(0, 1, 0));
                KnockbackManager.hold(t, to);
                if (n == 10) {
                    hit(p, t, 28);
                    TideFx.slam(w, to, 3.5);
                    KnockbackManager.launch(t, dir.scale(-1), 0.3, 0.6);
                }
            });
        }
    }

    private static void slipstream(ServerPlayer p) {
        AwakeningData d = AwakeningManager.get(p);
        d.guardUntil = p.getServer().getTickCount() + 30;
        TideFx.ripple(p.serverLevel(), p.position(), 1.8);
        TaskScheduler.repeat(p, 6, 6, 4, i -> {
            if (d.guardUntil < 0) return;
            TideFx.ripple(p.serverLevel(), p.position(), 1.6);
            TideFx.foam(p.serverLevel(), p.position().add(0, 0.2, 0), 5, 0.6);
        });
    }

    /** Called from the attack event: true cancels the incoming hit. */
    public static boolean tryCounter(ServerPlayer p, DamageSource src) {
        AwakeningData d = AwakeningManager.peek(p);
        if (d == null || !d.enabled || !d.tide || d.guardUntil < 0 || p.getServer().getTickCount() > d.guardUntil) return false;
        if (src.getDirectEntity() instanceof Projectile pr) { pr.discard(); return true; }
        if (!(src.getEntity() instanceof LivingEntity t) || t == p || !t.isAlive() || p.distanceTo(t) > 8) return false;
        d.guardUntil = -1;
        d.busyUntil = p.getServer().getTickCount() + 38;
        ServerLevel w = p.serverLevel();
        EffectPackets.title(p, "RIPOSTE!", true);
        AnimPacket.play(p, "tide_riposte");
        TaskScheduler.later(p, 1, () -> {                               // slip behind the attacker
            Vec3 look = t.getViewVector(1f), back = new Vec3(look.x, 0, look.z);
            if (back.lengthSqr() > 1e-4) blink(p, t.position().subtract(back.normalize().scale(1.6)), mid(t));
            KnockbackManager.root(p, 30);
        });
        TaskScheduler.repeat(p, 2, 1, 24, i -> { if (close(p, t, 8)) KnockbackManager.hold(t, front(p, 1.5)); });
        TaskScheduler.later(p, 7, () -> { if (close(p, t, 8)) { hit(p, t, 6); TideFx.strike(w, mid(t), flat(p), 1.1, 0.2); } });
        TaskScheduler.later(p, 11, () -> { if (close(p, t, 8)) { hit(p, t, 6); TideFx.strike(w, mid(t), flat(p), 1.1, -2.9); } });
        TaskScheduler.later(p, 27, () -> {
            if (!close(p, t, 8)) return;
            hit(p, t, 16);
            TideFx.slam(w, t.position(), 3.5);
            KnockbackManager.launch(t, flat(p), 3.0, 0.9);
        });
        return true;
    }

    private static void risingSurf(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        LivingEntity[] found = {null};
        dash(p, 5, 0.6, found);
        TaskScheduler.later(p, 7, () -> {                               // low sweep
            TideFx.ripple(w, p.position(), 2.8);
            TideFx.crescent(w, p.position().add(flat(p)).add(0, 0.3, 0), 1.8, 3.14);
            for (LivingEntity t : HitboxManager.cone(p, 3.5, 70, 3)) {
                found[0] = t;
                hit(p, t, 8);
                KnockbackManager.launch(t, flat(p), 0.1, 0.45);
            }
        });
        TaskScheduler.later(p, 17, () -> {                              // rising knee into palm
            Vec3 at = p.position().add(flat(p).scale(1.6));
            LivingEntity t = found[0] != null ? found[0] : find(p, 4);
            TideFx.column(w, t != null && t.isAlive() ? t.position() : at, 4);
            if (t == null || !close(p, t, 5)) return;
            hit(p, t, 22);
            TideFx.strike(w, mid(t), new Vec3(0, 1, 0), 1.8, 1.57);
            KnockbackManager.launch(t, flat(p), 0.2, 1.35);
        });
    }

    // ---------------- form 2: Springtide ----------------

    private static void leviathanPalm(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        KnockbackManager.root(p, 40);
        TaskScheduler.repeat(p, 2, 1, 18, i -> {
            SaitamaParticleManager.gather(w, p.position().add(0, 1.0, 0), 2.4 - i * 0.08, 7, ModParticles.FOAM.get());
            if (i % 5 == 0) TideFx.ripple(w, p.position(), 1.5 + i * 0.1);
            if (i % 6 == 0) SaitamaParticleManager.sound(w, p.position(), SoundEvents.CONDUIT_AMBIENT_SHORT, 2.5f, 0.6f + i * 0.04f);
        });
        TaskScheduler.later(p, 22, () -> {
            Vec3 dir = flat(p), from = p.position();
            Set<UUID> done = new HashSet<>();
            TideFx.halo(w, from.add(dir.scale(1.2)).add(0, 1.3, 0), dir, 3.2);
            SaitamaParticleManager.sound(w, from, ModSounds.BOOM, 3f, 0.8f);
            EffectPackets.shakeNear(w, from, 2f, 24);
            TaskScheduler.repeat(p, 0, 1, 16, s -> {
                Vec3 at = from.add(dir.scale(1.5 + s * 1.5));
                TideFx.wave(w, at, dir, 3.2 + s * 0.1);
                TideFx.foam(w, at.add(0, 0.3, 0), 6, 1.2);
                TideFx.splash(w, at.add(0, 1, 0), 10, 1.0, 0.25);
                for (LivingEntity e : HitboxManager.radius(w, at, 2.8, p, 20))
                    if (done.add(e.getUUID())) {
                        hit(p, e, 40);
                        KnockbackManager.launch(e, dir, 2.4, 0.7);
                    }
            });
        });
    }

    private static void maelstrom(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        Vec3 c = p.position();
        TaskScheduler.later(p, 8, () -> KjCombat.motion(p, new Vec3(0, 0.65, 0)));
        TaskScheduler.repeat(p, 8, 1, 46, i -> {
            int n = 8 + i;
            p.fallDistance = 0;                                          // the dive must not hurt the caster
            if (n > 14 && n < 36) KjCombat.motion(p, new Vec3(0, 0.04, 0));
            if (n < 43) TideFx.whirlpool(w, c, 9, n);
            if (n < 40 && n % 4 == 0)
                for (LivingEntity e : HitboxManager.radius(w, c, 9, p, 30)) KnockbackManager.launch(e, c.subtract(e.position()), 0.45, 0.08);
            if (n < 40 && n % 7 == 0) SaitamaParticleManager.sound(w, c, SoundEvents.GENERIC_SWIM, 3f, 0.5f);
        });
        TaskScheduler.later(p, 40, () -> KjCombat.motion(p, new Vec3(0, -1.4, 0)));
        TaskScheduler.later(p, 43, () -> {
            TideFx.column(w, c, 6);
            for (int k = 0; k < 5; k++) TideFx.column(w, c.add(Math.cos(k * 1.2566) * 5, 0, Math.sin(k * 1.2566) * 5), 2.7);
            TideFx.slam(w, c, 9);
            for (LivingEntity e : HitboxManager.radius(w, c, 9, p, 30)) {
                hit(p, e, 45);
                KnockbackManager.launch(e, e.position().subtract(c), 1.2, 1.3);
            }
        });
    }

    private static void hundredTides(ServerPlayer p) {
        LivingEntity t = find(p, 14);
        if (t == null) return;
        ServerLevel w = p.serverLevel();
        TaskScheduler.repeat(p, 4, 4, 7, n -> {
            if (!close(p, t, 16)) return;
            double a = n * 2.4;
            blink(p, t.position().add(Math.cos(a) * 1.7, 0, Math.sin(a) * 1.7), mid(t));
            KnockbackManager.hold(t, t.position());
            hit(p, t, 4);
            swing(p, n);
            TideFx.strike(w, mid(t), t.position().subtract(p.position()), 1.2, a);
        });
        TaskScheduler.later(p, 34, () -> {                               // heel drop
            if (!close(p, t, 5)) return;
            hit(p, t, 18);
            TideFx.halo(w, mid(t), new Vec3(0, 1, 0), 2.8);
            TideFx.slam(w, t.position(), 4);
            KnockbackManager.launch(t, flat(p), 1.0, 0.4);
        });
    }

    private static void abyssCrash(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        LivingEntity target = find(p, 20);
        Vec3[] last = {p.position()};
        TaskScheduler.later(p, 10, () -> {
            Vec3 d = target != null && target.isAlive() ? target.position().subtract(p.position()) : flat(p).scale(8);
            TideFx.slam(w, p.position(), 3);
            KjCombat.motion(p, new Vec3(d.x / 18.0, 1.25, d.z / 18.0));
            last[0] = p.position();
        });
        TaskScheduler.repeat(p, 11, 1, 36, i -> {
            p.fallDistance = 0;
            if (i < 17) {
                TideFx.trail(w, last[0], p.position());
                last[0] = p.position();
                if (i % 5 == 0) TideFx.halo(w, p.position().add(0, 1, 0), new Vec3(0, 1, 0), 2.0);
            }
        });
        TaskScheduler.later(p, 28, () -> KjCombat.motion(p, new Vec3(0, -1.8, 0)));
        TaskScheduler.later(p, 33, () -> {
            Vec3 c = p.position();
            TideFx.slam(w, c, 11);
            TideFx.slam(w, c, 6);
            TideFx.column(w, c, 7);
            for (int k = 0; k < 8; k++) {
                Vec3 out = new Vec3(Math.cos(k * Math.PI / 4), 0, Math.sin(k * Math.PI / 4));
                TideFx.wave(w, c.add(out.scale(2.5)), out, 3.0);
            }
            SaitamaParticleManager.sound(w, c, ModSounds.BOOM, 3f, 0.5f);
            EffectPackets.shakeNear(w, c, 2.5f, 36);
            for (LivingEntity e : HitboxManager.radius(w, c, 11, p, 40)) {
                hit(p, e, 60);
                KnockbackManager.launch(e, e.position().subtract(c), 2.6, 1.2);
            }
        });
    }

    // ---------------- form change ----------------

    /** Water closes around the body, then bursts. Invulnerability for it is listed in DefenseManager. */
    public static void transform(ServerPlayer p, AwakeningData d, long now) {
        ServerLevel w = p.serverLevel();
        d.busyUntil = now + 44;
        d.dirty = true;
        AnimPacket.play(p, "tide_rise");
        KnockbackManager.root(p, 40);
        SaitamaParticleManager.sound(w, p.position(), SoundEvents.CONDUIT_ACTIVATE, 2f, 0.8f);
        TaskScheduler.repeat(p, 0, 3, 10, i -> {
            TideFx.shell(w, p.position().add(0, 1, 0), 1.3, Math.min(1.0, (i + 2) / 9.0), i * 3);
            if (i % 3 == 0) TideFx.ripple(w, p.position(), 2 + i * 0.3);
        });
        TaskScheduler.later(p, 32, () -> {
            d.serious = true;
            d.seriesUntil = p.getServer().getTickCount() + SaitamaConfig.I.tidePowerFormSeconds * 20L;
            d.dirty = true;
            Vec3 c = p.position();
            AnimPacket.play(p, "tide_look_wild");
            EffectPackets.title(p, "SPRINGTIDE", true);
            TideFx.splash(w, c.add(0, 1, 0), 120, 1.2, 0.6);
            TideFx.column(w, c, 6);
            TideFx.slam(w, c, 5);
            SaitamaParticleManager.sound(w, c, ModSounds.THUNDER, 2f, 0.8f);
            for (LivingEntity e : HitboxManager.radius(w, c, 6, p, 20))
                KnockbackManager.launch(e, e.position().subtract(c), 1.4, 0.5);
            AwakeningManager.sync(p);
        });
    }

    /** Every server tick while this player is Lam Trieu. */
    public static void tick(ServerPlayer p, AwakeningData d, long now) {
        if (d.guardUntil >= 0 && now > d.guardUntil) d.guardUntil = -1;
        if (d.serious) {
            if (now >= d.seriesUntil && now >= d.busyUntil) {
                SeriousModeManager.end(p);
                AnimPacket.play(p, "tide_look");
                p.displayClientMessage(Component.literal("Springtide ended"), true);
            } else if (now % 20 == 0) {
                d.dirty = true;
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, false, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 40, 0, false, false, false));
            }
            if (now % 5 == 0) TideFx.splash(p.serverLevel(), p.position().add(0, 0.2, 0), 2, 0.4, 0.1);
        }
        if (now % 20 == 0)            // tells nearby clients which look and stance to draw
            AnimPacket.play(p, d.serious ? "tide_look_wild" : "tide_look");
    }

    // ---------------- helpers ----------------

    /** Rushes forward, leaving a water trail, until something is in reach. */
    private static void dash(ServerPlayer p, int ticks, double speed, LivingEntity[] found) {
        Vec3 dir = flat(p);
        Vec3[] last = {p.position()};
        TaskScheduler.repeat(p, 1, 1, ticks, i -> {
            if (found[0] != null) return;
            TideFx.trail(p.serverLevel(), last[0], p.position());
            last[0] = p.position();
            List<LivingEntity> near = HitboxManager.cone(p, 2.8, 60, 1);
            if (!near.isEmpty()) { found[0] = near.get(0); KjCombat.motion(p, Vec3.ZERO); return; }
            KjCombat.motion(p, dir.scale(speed).add(0, -0.1, 0));
        });
    }

    private static void blink(ServerPlayer p, Vec3 dest, Vec3 lookAt) {
        ServerLevel w = p.serverLevel();
        Vec3 from = p.position();
        if (!KnockbackManager.teleportFacing(p, dest, lookAt)) return;
        TideFx.trail(w, from, dest);
        TideFx.splash(w, from.add(0, 1, 0), 14, 0.4, 0.2);
        TideFx.splash(w, dest.add(0, 1, 0), 14, 0.4, 0.2);
        SaitamaParticleManager.sound(w, dest, SoundEvents.TRIDENT_RIPTIDE_1, 1.2f, 1.5f);
    }

    private static LivingEntity find(ServerPlayer p, double range) {
        List<LivingEntity> l = HitboxManager.cone(p, range, 45, 1);
        return l.isEmpty() ? null : l.get(0);
    }

    private static void hit(ServerPlayer p, LivingEntity t, double base) {
        AwakeningData d = AwakeningManager.peek(p);
        boolean wild = d != null && d.serious;
        DamageManager.hit(p, t, base * (wild ? SaitamaConfig.I.tidePowerSpringtideDamage : SaitamaConfig.I.tidePowerDamage), true);
    }

    private static void swing(ServerPlayer p, int n) {
        p.swing(n % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
    }

    private static boolean close(ServerPlayer p, LivingEntity t, double r) { return t.isAlive() && p.distanceTo(t) <= r; }

    private static Vec3 flat(ServerPlayer p) {
        Vec3 look = p.getViewVector(1f);
        Vec3 f = new Vec3(look.x, 0, look.z);
        return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    private static Vec3 front(ServerPlayer p, double dist) { return p.position().add(flat(p).scale(dist)); }

    private static Vec3 mid(LivingEntity e) { return e.position().add(0, e.getBbHeight() * 0.6, 0); }
}
