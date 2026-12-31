package com.saitama.tsb.ability;

import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.combat.*;
import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static com.saitama.tsb.combat.KjCombat.*;

/** KJ: four base moves and the four "20 Series" moves. All damage is applied on fixed contact frames. */
public final class KjAbilities {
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

    public static final Ability[] NORMAL = {
            new Move("ravage", "RAVAGE", 350, 44, p -> true, KjAbilities::ravage),
            new Move("swift_sweep", "SWIFT SWEEP", 300, 22, p -> true, KjAbilities::swiftSweep),
            new Move("collateral_ruin", "COLLATERAL RUIN", 460, 44, p -> true, KjAbilities::collateralRuin),
            new Move("spiraling_storm", "SPIRALING STORM", 450, 40, p -> true, KjAbilities::stormStance)};
    public static final Ability[] ULTIMATE = {
            new Move("stoic_bomb", "STOIC BOMB", 100, 76, p -> true, KjAbilities::stoicBomb),
            new Move("dropkick", "20-20-20 DROPKICK", 100, 34, p -> find(p, 40) != null, KjAbilities::dropkick),
            new Move("five_seasons", "FIVE SEASONS", 100, 104, p -> true, KjAbilities::fiveSeasons),
            new Move("flex_works", "UNLIMITED FLEX WORKS", 100, 156, p -> find(p, 16) != null, KjAbilities::flexWorks)};

    // ---------------- base moves ----------------

    private static void ravage(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        Vec3 dir = flat(p);
        LivingEntity[] grabbed = {null};
        TaskScheduler.repeat(p, 0, 1, 10, i -> {                      // rush until the first contact
            if (grabbed[0] != null) return;
            List<LivingEntity> near = HitboxManager.cone(p, 3, 60, 1);
            if (!near.isEmpty()) { grabbed[0] = near.get(0); motion(p, Vec3.ZERO); return; }
            motion(p, dir.scale(0.95).add(0, -0.1, 0));
            fx(w, RED, p.position().add(0, 1, 0), 6, 0.3);
            if (i == 0) SaitamaParticleManager.sound(w, p.position(), ModSounds.WIND, 1f, 1.5f);
        });
        TaskScheduler.later(p, 10, () -> {
            LivingEntity t = grabbed[0];
            if (t == null || !t.isAlive()) {
                AnimPacket.play(p, "kj_recover");
                AwakeningManager.get(p).busyUntil = p.getServer().getTickCount() + 6;
                return;
            }
            KnockbackManager.root(p, 30);
            SaitamaParticleManager.sound(w, t.position(), ModSounds.KNOCKBACK, 1f, 1.3f);
            TaskScheduler.repeat(p, 0, 1, 25, i -> {                  // held in front, height follows each blow
                if (t.isAlive()) KnockbackManager.hold(t, p.position().add(dir.scale(1.3)).add(0, (i / 5) % 2 * 0.35, 0));
            });
            TaskScheduler.repeat(p, 2, 5, 4, i -> {
                if (!t.isAlive()) return;
                p.swing(i % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
                DamageManager.hit(p, t, 4, true);
                impact(w, t, false);
                EffectPackets.shakeNear(w, t.position(), 0.25f, 3);
            });
            TaskScheduler.later(p, 26, () -> {                        // finishing kick
                if (!t.isAlive()) return;
                DamageManager.hit(p, t, 18, true);
                impact(w, t, true);
                KnockbackManager.launch(t, dir, 3.4, 0.75);
                SaitamaParticleManager.sound(w, t.position(), ModSounds.HEAVY, 1f, 1.2f);
                EffectPackets.shakeNear(w, t.position(), 0.9f, 12);
            });
        });
    }

    private static void swiftSweep(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        Vec3 dir = flat(p);
        motion(p, dir.scale(0.8));
        LivingEntity[] swept = {null};
        TaskScheduler.later(p, 5, () -> {                             // leg sweep: one target
            SaitamaParticleManager.arc(w, p.position().add(0, 0.2, 0), dir, 2.0, 100, 24, ParticleTypes.CLOUD);
            SaitamaParticleManager.sound(w, p.position(), ModSounds.SWEEP, 1.2f, 0.7f);
            List<LivingEntity> hit = HitboxManager.cone(p, 4, 75, 1);
            if (hit.isEmpty()) return;
            swept[0] = hit.get(0);
            DamageManager.hit(p, swept[0], 12, true);
            KnockbackManager.launch(swept[0], dir, 0.1, 0.72);
            fakeCrater(w, swept[0].position(), 1.2);
        });
        TaskScheduler.later(p, 14, () -> {                            // follow-up kick on the airborne target
            LivingEntity t = swept[0];
            if (t == null || !t.isAlive() || p.distanceTo(t) > 6) return;
            p.swing(InteractionHand.OFF_HAND, true);
            DamageManager.hit(p, t, 14, true);
            impact(w, t, true);
            KnockbackManager.launch(t, dir, 2.6, 0.35);
            EffectPackets.shakeNear(w, t.position(), 0.6f, 8);
        });
    }

    private static void collateralRuin(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 44, 2, false, false, false));
        KnockbackManager.root(p, 18);
        TaskScheduler.repeat(p, 0, 2, 9, i -> {                       // charge: aura grows
            Vec3 c = p.position();
            fx(w, RED, c.add(0, 1, 0), 6 + i * 4, 0.3 + i * 0.05);
            SaitamaParticleManager.ring(w, c.add(0, 0.1 + (i % 3) * 0.7, 0), 1.6 - i * 0.1, 14, RED, 0);
            SaitamaParticleManager.sound(w, c, SoundEvents.BEACON_POWER_SELECT, 0.8f, 0.6f + i * 0.14f);
        });
        Set<LivingEntity> struck = new HashSet<>();                   // each target is hit once by the rush
        TaskScheduler.repeat(p, 19, 1, 12, i -> {
            Vec3 dir = flat(p);
            motion(p, dir.scale(1.25).add(0, -0.1, 0));
            fx(w, RED, p.position().add(0, 1, 0), 10, 0.4);
            SaitamaParticleManager.dust(w, p.position(), 0.5, 4);
            for (LivingEntity e : HitboxManager.radius(w, p.position().add(dir.scale(1.4)), 2.0, p, 6)) {
                if (struck.add(e)) { DamageManager.hit(p, e, 8, true); impact(w, e, false); }
                KnockbackManager.hold(e, p.position().add(dir.scale(1.7)));
            }
        });
        TaskScheduler.later(p, 34, () -> {                            // slam
            motion(p, Vec3.ZERO);
            Vec3 at = p.position().add(flat(p).scale(1.8));
            area(p, w, at, 6, 20, 2.6, 0.9);
            fakeCrater(w, at, 4);
            fx(w, RED, at.add(0, 0.5, 0), 80, 2.0);
            explode(w, at, 1.3f);
        });
    }

    private static void stormStance(ServerPlayer p) {
        AwakeningData d = AwakeningManager.get(p);
        ServerLevel w = p.serverLevel();
        long until = p.getServer().getTickCount() + 40;
        d.stormUntil = until;
        KnockbackManager.root(p, 40);
        TaskScheduler.repeat(p, 0, 4, 10, i -> {
            if (d.stormUntil >= 0) SaitamaParticleManager.ring(w, p.position().add(0, 0.2, 0), 1.1, 14, RED, 0);
        });
        TaskScheduler.later(p, 41, () -> {                            // whiffed: only a third of the cooldown
            if (d.stormUntil != until) return;
            d.stormUntil = -1;
            d.cooldownEnd.put("spiraling_storm", p.getServer().getTickCount() + 150L);
            d.cooldownTotal.put("spiraling_storm", 150);
            d.dirty = true;
        });
    }

    /** Called from the damage hook: evade, two strikes, grab, spin, throw. */
    public static boolean tryCounter(ServerPlayer p, DamageSource src) {
        AwakeningData d = AwakeningManager.peek(p);
        if (d == null || !d.enabled || !d.kj || d.stormUntil < 0 || p.getServer().getTickCount() > d.stormUntil) return false;
        if (!(src.getEntity() instanceof LivingEntity t) || t == p || !t.isAlive() || p.distanceTo(t) > 8) return false;
        if (!allowed(p, t)) return false;
        d.stormUntil = -1;
        d.busyUntil = p.getServer().getTickCount() + 36;
        ServerLevel w = p.serverLevel();
        EffectPackets.title(p, "STORM!", true);
        AnimPacket.play(p, "storm_counter");
        KnockbackManager.root(p, 34);
        Vec3 away = flat(p).scale(1.2);
        TaskScheduler.repeat(p, 1, 1, 13, i -> {                      // pull the attacker into reach
            if (t.isAlive()) KnockbackManager.hold(t, p.position().add(away));
        });
        TaskScheduler.repeat(p, 4, 5, 2, i -> {
            if (!t.isAlive()) return;
            p.swing(i == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            DamageManager.hit(p, t, 6, true);
            impact(w, t, false);
        });
        TaskScheduler.repeat(p, 14, 1, 16, i -> {                     // swing the target around
            double a = i * 0.8;
            Vec3 c = p.position();
            if (t.isAlive()) KnockbackManager.hold(t, c.add(Math.cos(a) * 1.8, 0.6, Math.sin(a) * 1.8));
            for (int k = 0; k < 3; k++)
                fx(w, ParticleTypes.CLOUD, c.add(Math.cos(a + k) * (1.4 + k * 0.5), k * 0.7, Math.sin(a + k) * (1.4 + k * 0.5)), 3, 0.05);
            if (i % 4 == 0) SaitamaParticleManager.sound(w, c, ModSounds.SWEEP, 1f, 0.8f + i * 0.04f);
        });
        TaskScheduler.later(p, 31, () -> {
            if (!t.isAlive()) return;
            DamageManager.hit(p, t, 10, true);
            KnockbackManager.launch(t, flat(p), 3.6, 0.9);
            EffectPackets.shakeNear(w, p.position(), 0.9f, 10);
        });
        return true;
    }

    // ---------------- 20 Series ----------------

    private static void stoicBomb(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        Vec3 aim = aimPoint(p, 30);
        guard(p, 90);
        TaskScheduler.repeat(p, 0, 1, 14, i -> motion(p, new Vec3(0, 0.85 - i * 0.04, 0)));
        TaskScheduler.repeat(p, 14, 1, 22, i -> {                     // arms folded, energy gathers at the feet
            motion(p, new Vec3(0, 0.09, 0));
            SaitamaParticleManager.gather(w, p.position(), 3.0 - i * 0.1, 8, ParticleTypes.END_ROD);
            fx(w, RED, p.position(), 4 + i, 0.2);
            fx(w, RED, p.position().add(0, -0.5, 0), 12 + i * 3, 0.2 + i * 0.035);      // the red sphere underfoot
            if (i % 5 == 0) SaitamaParticleManager.sound(w, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.5f, 0.5f + i * 0.05f);
        });
        boolean[] landed = {false};
        TaskScheduler.repeat(p, 36, 1, 34, i -> {                     // dive
            if (landed[0]) return;
            Vec3 to = aim.subtract(p.position());
            if (to.length() < 2.5 || (i > 3 && p.onGround()) || i == 33) {
                landed[0] = true;
                motion(p, Vec3.ZERO);
                Vec3 at = p.position();
                area(p, w, at, 14, 320, 3.5, 1.4);
                fakeCrater(w, at, 5); fakeCrater(w, at, 9);
                SaitamaParticleManager.burst(w, ParticleTypes.FLASH, at.add(0, 1, 0), 2, 1, 1, 1, 0);
                SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION_EMITTER, at.add(0, 1, 0), 3, 3, 1, 3, 0);
                explode(w, at, 2.5f);
                EffectPackets.flash(p, 0.85f, 14);
                return;
            }
            motion(p, to.normalize().scale(Math.min(2.2, to.length())));
            fx(w, ParticleTypes.FLAME, p.position(), 14, 0.3);
            fx(w, RED, p.position().add(0, 0.8, 0), 8, 0.3);
        });
    }

    private static void dropkick(ServerPlayer p) {
        LivingEntity t = find(p, 40);
        if (t == null) return;
        ServerLevel w = p.serverLevel();
        guard(p, 70);
        SaitamaParticleManager.sound(w, p.position(), ModSounds.WIND, 1.5f, 1.7f);
        boolean[] reached = {false};
        TaskScheduler.repeat(p, 3, 1, 30, i -> {                      // accelerate toward the target
            if (reached[0] || !t.isAlive()) return;
            Vec3 to = t.position().subtract(p.position());
            fx(w, RED, p.position().add(0, 1, 0), 10, 0.35);
            fx(w, ParticleTypes.CLOUD, p.position().add(0, 0.5, 0), 3, 0.2);
            if (to.length() > 2.6 && i < 29) {
                motion(p, to.normalize().scale(Math.min(to.length() - 1.5, 0.6 + i * 0.12)));
                return;
            }
            reached[0] = true;
            motion(p, Vec3.ZERO);
            TaskScheduler.stretched(Timing.of("dropkick_combo"), () -> dropkickChain(p, w, t));
        });
    }

    private static void dropkickChain(ServerPlayer p, ServerLevel w, LivingEntity t) {
        AwakeningManager.get(p).busyUntil = p.getServer().getTickCount() + TaskScheduler.scaled(34);
        AnimPacket.play(p, "dropkick_combo");
        Vec3 dir = flat(p);
        Vec3[] pin = {null};
        TaskScheduler.everyTick(p, 0, 25, i -> {                      // juggled in front, then left for the dropkick
            if (!t.isAlive()) return;
            if (i < 12) KnockbackManager.hold(t, p.position().add(dir.scale(1.4)).add(0, 0.4, 0));
            else {
                if (pin[0] == null) pin[0] = p.position().add(dir.scale(3.0)).add(0, 0.4, 0);
                KnockbackManager.hold(t, pin[0]);
            }
        });
        TaskScheduler.repeat(p, 2, 7, 2, i -> {                       // "20" ... "20"
            if (!t.isAlive()) return;
            if (i == 0) blackFlash(p, w, t);
            DamageManager.hit(p, t, 40, true);
            impact(w, t, i == 1);
            EffectPackets.title(p, i == 0 ? "20" : "20-20", true);
            EffectPackets.shakeNear(w, t.position(), 0.6f, 6);
        });
        TaskScheduler.later(p, 14, () -> motion(p, dir.scale(-0.7).add(0, 0.55, 0)));    // hop back
        TaskScheduler.later(p, 22, () -> motion(p, dir.scale(1.5).add(0, 0.15, 0)));     // launch both feet
        TaskScheduler.later(p, 25, () -> {
            if (!t.isAlive() || p.distanceTo(t) > 9) return;
            DamageManager.hit(p, t, 360, true);
            KnockbackManager.launch(t, dir, 7.0, 1.1);
            EffectPackets.title(p, "20-20-20!", true);
            area(p, w, t.position(), 6, 80, 2.5, 0.8);
            fakeCrater(w, p.position(), 3);
            SaitamaParticleManager.ring(w, t.position().add(0, 1, 0), 1, 40, ParticleTypes.SONIC_BOOM, 0);
            explode(w, t.position(), 2.2f);
        });
    }

    private static void fiveSeasons(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        Vec3 aim = aimPoint(p, 32);                                   // where the crosshair points
        guard(p, 120);
        TaskScheduler.repeat(p, 0, 1, 12, i -> motion(p, new Vec3(0, 0.75 - i * 0.04, 0)));
        TaskScheduler.repeat(p, 12, 1, 80, i -> {
            motion(p, new Vec3(0, 0.09, 0));
            fx(w, RED, p.position().add(0, 1.2, 0), 8, 0.35);                                    // red aura
            if (i % 4 == 0) SaitamaParticleManager.ring(w, aim.add(0, 0.2, 0), 20, 110, RED, 0); // target marker
        });
        GiantFistManager.Season[] seasons = GiantFistManager.Season.values();
        var particles = new net.minecraft.core.particles.ParticleOptions[]{ParticleTypes.CHERRY_LEAVES,
                ParticleTypes.HAPPY_VILLAGER, ParticleTypes.FLAME, ParticleTypes.SNOWFLAKE, ParticleTypes.END_ROD};
        Vec3 facing = flat(p);
        for (int n = 0; n < 5; n++) {
            int idx = n;
            int start = 16 + n * 14;
            boolean last = n == 4;
            double ox = last ? 0 : Math.cos(n * Math.PI / 2) * 7, oz = last ? 0 : Math.sin(n * Math.PI / 2) * 7;
            Vec3 spot = aim.add(ox, 0, oz);
            TaskScheduler.later(p, start, () -> {
                p.swing(idx % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
                GiantFistManager.drop(w, spot, facing, seasons[idx], last ? 9f : 6f, Timing.of("five_seasons"));
                SaitamaParticleManager.sound(w, spot, ModSounds.WIND, 2f, 0.5f);
            });
            TaskScheduler.later(p, start + GiantFistManager.FALL_TICKS, () -> {
                area(p, w, spot, last ? 26 : 15, last ? 300 : 90, 2.0, 0.9);
                fakeCrater(w, spot, last ? 9 : 5);
                fakeCrater(w, spot, last ? 18 : 10);
                for (int ring = 1; ring <= 3; ring++)          // shockwave out to the edge of the damage area
                    SaitamaParticleManager.ring(w, spot.add(0, 0.4 * ring, 0), (last ? 26 : 15) * ring / 3.0, 70, ParticleTypes.EXPLOSION, 0.3);
                fx(w, particles[idx], spot.add(0, 1.5, 0), 90, last ? 4 : 2.5);
                explode(w, spot, last ? 2.6f : 1.4f);
            });
        }
        TaskScheduler.later(p, 92, () -> {                            // closing burst
            for (int r = 4; r <= 28; r += 4) SaitamaParticleManager.ring(w, aim.add(0, 0.5, 0), r, 50, ParticleTypes.EXPLOSION, 0.6);
            SaitamaParticleManager.burst(w, ParticleTypes.FLASH, aim.add(0, 2, 0), 2, 1, 1, 1, 0);
            EffectPackets.flash(p, 0.7f, 12);
        });
    }

    private static void flexWorks(ServerPlayer p) {
        LivingEntity main = find(p, 16);
        if (main == null) return;
        ServerLevel w = p.serverLevel();
        Vec3 c = p.position();
        Vec3 dir = flat(p);
        List<LivingEntity> caught = HitboxManager.radius(w, c, 16, p, 12);
        if (!caught.contains(main)) caught = java.util.stream.Stream.concat(java.util.stream.Stream.of(main), caught.stream()).toList();
        List<LivingEntity> victims = caught;
        guard(p, 170);
        KnockbackManager.root(p, 150);
        EffectPackets.title(p, "THIS SHOULD END IT ALL", true);
        SaitamaParticleManager.sound(w, c, SoundEvents.BEACON_ACTIVATE, 2f, 0.5f);
        com.saitama.tsb.network.AnimPacket.play(p, "flex_domain");     // clients draw the domain around c
        double up = OmniDirectionalPunchAbility.liftHeight(w, p, c);
        Vec3 sky = c.add(0, up, 0);
        Vec3[] from = new Vec3[victims.size()], stage = new Vec3[victims.size()];
        for (int i = 0; i < stage.length; i++) {                      // main target centre stage, others around
            from[i] = victims.get(i).position();
            stage[i] = i == 0 ? sky.add(dir.scale(2.6))
                    : sky.add(Math.cos(i * 0.7) * 6, (i % 3) * 0.6 - 0.4, Math.sin(i * 0.7) * 6);
        }
        long began = p.getServer().getTickCount();
        float stretch = com.saitama.tsb.combat.Timing.of("flex_works");
        // levitation keeps vanilla from kicking a floating player and from counting a fall
        int floating = TaskScheduler.scaled(150);
        p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, floating, 0, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, floating + 100, 0, false, false, false));
        for (LivingEntity e : victims)
            if (e instanceof ServerPlayer) e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, floating, 0, false, false, false));
        TaskScheduler.everyTick(p, 0, 134, i -> {                     // lock the targets in the air
            double now = (p.getServer().getTickCount() - began) / (double) stretch;
            double rise = 1 - Math.pow(1 - Math.min(1, now / 16), 2);
            for (int k = 0; k < victims.size(); k++) {
                if (!victims.get(k).isAlive()) continue;
                double bob = rise >= 1 ? Math.sin(now * 0.35 + k) * 0.12 : 0;
                KnockbackManager.hold(victims.get(k), from[k].lerp(stage[k], rise).add(0, bob, 0));
            }
        });
        TaskScheduler.everyTick(p, 0, 150, i -> {                     // and the caster with them
            double now = (p.getServer().getTickCount() - began) / (double) stretch;
            double rise = 1 - Math.pow(1 - Math.min(1, now / 16), 2);
            Vec3 d = c.add(0, up * rise, 0).subtract(p.position());
            KjCombat.motion(p, new Vec3(d.x * 0.3, Math.max(-0.7, Math.min(0.7, d.y * 0.3)), d.z * 0.3));
            p.fallDistance = 0;
        });
        TaskScheduler.repeat(p, 4, 6, 3, i -> {                       // act 1: claps
            p.swing(InteractionHand.MAIN_HAND, true);
            SaitamaParticleManager.ring(w, p.position().add(dir.scale(0.8)).add(0, 1.3, 0), 0.4, 20, ParticleTypes.END_ROD, 0.5);
            SaitamaParticleManager.sound(w, c, ModSounds.CRIT, 2f, 0.6f);
        });
        TaskScheduler.repeat(p, 24, 2, 20, i -> {                     // act 2: dance and spin
            double a = i * 0.7;
            fx(w, RED, p.position().add(Math.cos(a) * 1.5, 0.3 + i * 0.08, Math.sin(a) * 1.5), 10, 0.1);
            if (i % 5 == 0) SaitamaParticleManager.sound(w, c, ModSounds.SWEEP, 1.5f, 0.6f + i * 0.04f);
        });
        TaskScheduler.repeat(p, 66, 8, 6, i -> {                      // act 3: six distinct blows
            if (!main.isAlive()) return;
            p.swing(i % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            DamageManager.hit(p, main, 10, true);
            impact(w, main, i == 2 || i == 5);
            EffectPackets.shakeNear(w, c, 0.5f, 5);
        });
        TaskScheduler.repeat(p, 114, 1, 18, i -> {                    // act 4: red tunnel closes in on the target
            for (int k = 0; k < 3; k++)
                SaitamaParticleManager.ring(w, p.position().add(dir.scale((i + k * 6) % 18 * 0.4)).add(0, 1.2, 0), 1.6, 12, RED, 0);
        });
        TaskScheduler.later(p, 134, () -> {                           // finisher: main target, then everyone else
            p.swing(InteractionHand.MAIN_HAND, true);
            for (LivingEntity e : victims) {
                if (!e.isAlive()) continue;
                DamageManager.hit(p, e, e == main ? 1000 : 600, true);
                KnockbackManager.launch(e, e.position().subtract(p.position()), e == main ? 7 : 4, 1.3);
            }
            blackFlash(p, w, main);
            fakeCrater(w, c, 6); fakeCrater(w, c, 11);
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION_EMITTER, main.position(), 4, 3, 1, 3, 0);
            explode(w, c, 3f);
            EffectPackets.flash(p, 0.95f, 22);
        });
    }

    // ---------------- helpers ----------------

    private static LivingEntity find(ServerPlayer p, double range) {
        List<LivingEntity> l = HitboxManager.cone(p, range, 30, 1);
        if (l.isEmpty()) l = HitboxManager.radius(p.serverLevel(), p.position(), range, p, 1);
        return l.isEmpty() ? null : l.get(0);
    }

    private static Vec3 flat(ServerPlayer p) {
        Vec3 l = p.getViewVector(1f);
        Vec3 f = new Vec3(l.x, 0, l.z);
        return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    private static Vec3 aimPoint(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        return p.serverLevel().clip(new ClipContext(eye, eye.add(p.getViewVector(1f).scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
    }

    /** Damage resistance and no fall damage for the length of a cinematic move. */
    private static void guard(ServerPlayer p, int ticks) {
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, TaskScheduler.scaled(ticks), 3, false, false, false));
        TaskScheduler.repeat(p, 0, 1, ticks, i -> p.fallDistance = 0);
    }

    private static void area(ServerPlayer p, ServerLevel w, Vec3 c, double r, double damage, double push, double lift) {
        for (LivingEntity e : HitboxManager.radius(w, c, r, p, 60)) {
            DamageManager.hit(p, e, damage, true);
            KnockbackManager.launch(e, e.position().subtract(c), push, lift);
        }
    }

    private static void explode(ServerLevel w, Vec3 at, float shake) {
        SaitamaParticleManager.dust(w, at.add(0, 0.8, 0), shake * 1.5, 24);
        SaitamaParticleManager.sound(w, at, ModSounds.HEAVY, 1.5f + shake, 0.8f);
        SaitamaParticleManager.sound(w, at, ModSounds.IMPACT, 1.5f, 0.7f);
        EffectPackets.shakeNear(w, at, shake, 16);
    }
}
