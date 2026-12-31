package com.saitama.tsb.combat;

import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** Cutscene invulnerability and KJ's block. */
public final class DefenseManager {
    /** Server-side length of every cutscene (ticks), matching CutsceneDirector. */
    private static final Map<String, Integer> CUTSCENES = Map.ofEntries(
            Map.entry("serious_mode", 40), Map.entry("counter_strike", 20), Map.entry("table_flip", 58),
            Map.entry("serious_punch", 68), Map.entry("omni_directional_punch", 84), Map.entry("time_jump", 36),
            Map.entry("time_dive", 70), Map.entry("time_land", 58), Map.entry("stoic_bomb", 76),
            Map.entry("dropkick", 34), Map.entry("dropkick_combo", 44), Map.entry("five_seasons", 106),
            Map.entry("flex_works", 160), Map.entry("wall_combo", 36), Map.entry("kj_awaken", 80),
            Map.entry("tide_rise", 40));

    /** Nearby mobs are frozen in place between these (unstretched) ticks of the animation. */
    private static final Map<String, int[]> FREEZE = Map.of("table_flip", new int[]{8, 30},
            "serious_punch", new int[]{0, 19},      // omni punch carries its own targets
            "counter_strike", new int[]{0, 4}, "kj_awaken", new int[]{0, 56});

    private static void freeze(ServerPlayer p, int from, int to, float k) {
        java.util.Map<net.minecraft.world.entity.LivingEntity, Vec3> held = new java.util.HashMap<>();
        TaskScheduler.stretched(1f, () -> TaskScheduler.repeat(p, Math.round(from * k), 1, Math.round((to - from) * k), i -> {
            if (i == 0)
                for (net.minecraft.world.entity.LivingEntity e : HitboxManager.radius(p.serverLevel(), p.position(), 20, p, 30))
                    if (!(e instanceof net.minecraft.world.entity.player.Player)) held.put(e, e.position());
            held.forEach((e, at) -> { if (e.isAlive()) KnockbackManager.hold(e, at); });
        }));
    }

    private static final int PERFECT_WINDOW = 8, MAX_HOLD = 60, RECOVERY = 12;

    /** Called for every animation the server plays. */
    public static void onAnimation(ServerPlayer p, String anim) {
        Integer ticks = CUTSCENES.get(anim);
        AwakeningData d = AwakeningManager.peek(p);
        if (ticks == null || d == null) return;
        d.cutsceneUntil = p.getServer().getTickCount() + Math.round(ticks * Timing.of(anim));
        int[] span = FREEZE.get(anim);
        if (span != null) freeze(p, span[0], span[1], Timing.of(anim));
        if (d.blocking) stopBlock(p, d);
    }

    /** True if this attack must not damage the player. */
    public static boolean absorbs(ServerPlayer p, DamageSource src) {
        AwakeningData d = AwakeningManager.peek(p);
        if (d == null || !d.enabled) return false;
        if (src.is(DamageTypes.GENERIC_KILL)) return false;              // /kill still works
        if (p.getServer().getTickCount() < d.cutsceneUntil) return true;   // every other source
        return d.blocking && blockHit(p, d, src);
    }

    private static boolean blockHit(ServerPlayer p, AwakeningData d, DamageSource src) {
        // only attacks that come from something in front: melee, arrows, thrown items
        if (src.getEntity() == null || src.getDirectEntity() == null || src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION))
            return false;
        Vec3 to = src.getDirectEntity().position().subtract(p.position());
        Vec3 look = p.getViewVector(1f);
        Vec3 flatTo = new Vec3(to.x, 0, to.z), flatLook = new Vec3(look.x, 0, look.z);
        if (flatTo.lengthSqr() > 0.01 && flatTo.normalize().dot(flatLook.normalize()) < 0.17) return false;  // ~160° front arc
        long now = p.getServer().getTickCount();
        Vec3 spark = p.position().add(flatLook.normalize().scale(0.7)).add(0, 1.2, 0);
        SaitamaParticleManager.burst(p.serverLevel(), ParticleTypes.CRIT, spark, 12, 0.2, 0.3, 0.2, 0.3);
        SaitamaParticleManager.sound(p.serverLevel(), p.position(), SoundEvents.SHIELD_BLOCK, 1f, 1.1f);
        if (d.perfectArmed && now - d.blockStart <= PERFECT_WINDOW) {
            d.perfectArmed = false;
            d.blackFlashUntil = now + 100;
            EffectPackets.title(p, "PERFECT BLOCK", true);
            EffectPackets.flash(p, 0.25f, 4);
            SaitamaParticleManager.burst(p.serverLevel(), KjCombat.RED, spark, 30, 0.4, 0.4, 0.4, 0.1);
            SaitamaParticleManager.sound(p.serverLevel(), p.position(), ModSounds.CRIT, 1.2f, 1.8f);
        }
        return true;
    }

    public static void setBlocking(ServerPlayer p, boolean down) {
        AwakeningData d = AwakeningManager.peek(p);
        if (d == null || !d.enabled || !d.kj) return;
        if (!down) { if (d.blocking) stopBlock(p, d); return; }
        long now = p.getServer().getTickCount();
        if (d.blocking || now < d.busyUntil || !p.isAlive() || p.isSpectator()) return;
        d.blocking = true;
        d.perfectArmed = now >= d.blockReady;           // mashing the key does not give a new perfect window
        d.blockStart = now;
        AnimPacket.play(p, "kj_block");
    }

    private static void stopBlock(ServerPlayer p, AwakeningData d) {
        d.blocking = false;
        d.blockReady = p.getServer().getTickCount() + RECOVERY;
        AnimPacket.play(p, "kj_block_end");
    }

    public static void tick(ServerPlayer p, AwakeningData d, long now) {
        if (!d.blocking) return;
        if (!d.kj || now - d.blockStart > MAX_HOLD) { stopBlock(p, d); return; }
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 2, false, false, false));
        if ((now - d.blockStart) % 5 == 0) AnimPacket.play(p, "kj_block");
    }
}
