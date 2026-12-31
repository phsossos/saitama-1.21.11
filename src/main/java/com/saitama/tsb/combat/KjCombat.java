package com.saitama.tsb.combat;

import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/** KJ's own M1 combo, passives, target rules and shared VFX. */
public final class KjCombat {
    public static final ParticleOptions RED = new DustParticleOptions(new Vector3f(0.95f, 0.05f, 0.05f), 1.6f);
    public static final ParticleOptions BLACK = new DustParticleOptions(new Vector3f(0.02f, 0.0f, 0.02f), 2.0f);
    private static final double BLACK_FLASH_MULTIPLIER = 4.5;

    // ---------------- target rules ----------------

    public static boolean isKj(ServerPlayer p) {
        AwakeningData d = AwakeningManager.peek(p);
        return d != null && d.enabled && d.kj;
    }

    /** While playing KJ: PvP, pets and villagers are protected unless the config allows them. */
    public static boolean allowed(ServerPlayer p, LivingEntity e) {
        if (!isKj(p)) return true;
        SaitamaConfig c = SaitamaConfig.I;
        if (e instanceof Player) return c.kjPvp && p.getServer().isPvpAllowed();
        if (e instanceof AbstractVillager || (e instanceof TamableAnimal pet && pet.isTame())) return c.kjHurtPetsAndVillagers;
        return c.kjDamageMobs;
    }

    // ---------------- M1: punch, punch, punch, kick ----------------

    public static void combo(ServerPlayer p, AwakeningData d, long now) {
        if (now - d.lastM1 > SaitamaConfig.I.comboResetTicks) d.combo = 0;
        d.lastM1 = now;
        int idx = d.combo;
        boolean kick = idx == 3;
        d.combo = (idx + 1) % 4;
        d.busyUntil = now + (kick ? 16 : 6);
        ServerLevel w = p.serverLevel();
        AnimPacket.play(p, "kj_m1_" + idx);
        if (!kick) p.swing(idx == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true);
        TaskScheduler.later(p, kick ? 6 : 3, () -> {            // damage on the animation's contact frame
            Vec3 look = p.getViewVector(1f);
            List<LivingEntity> hit = HitboxManager.cone(p, SaitamaConfig.I.attackRange + (kick ? 0.6 : 0), kick ? 50 : 40, 1);
            if (hit.isEmpty()) {
                SaitamaParticleManager.sound(w, p.position(), ModSounds.SWEEP, 0.5f, 1.4f);
                return;
            }
            LivingEntity t = hit.get(0);
            double damage = kick ? 9 : 4 + idx;
            boolean flash = d.blackFlashUntil >= p.getServer().getTickCount();
            if (flash) {
                d.blackFlashUntil = -1;
                damage *= BLACK_FLASH_MULTIPLIER;
                blackFlash(p, w, t);
            }
            DamageManager.hit(p, t, damage, true);
            impact(w, t, kick);
            if (!kick) {
                KnockbackManager.launch(t, look, 0.2, 0.08);
            } else if (now >= d.wallComboReady && wallBehind(w, t, look)) {
                wallCombo(p, d, w, t, look);
            } else {
                KnockbackManager.launch(t, look, 2.4, 0.55);
                EffectPackets.shakeNear(w, t.position(), 0.5f, 7);
            }
        });
    }

    public static void impact(ServerLevel w, LivingEntity t, boolean kick) {
        Vec3 at = t.position().add(0, t.getBbHeight() * (kick ? 0.4 : 0.65), 0);
        fx(w, ParticleTypes.CRIT, at, kick ? 14 : 6, 0.25);
        fx(w, RED, at, kick ? 12 : 4, 0.3);
        if (kick) SaitamaParticleManager.ring(w, at, 0.6, 18, ParticleTypes.CLOUD, 0.45);
        SaitamaParticleManager.sound(w, at, kick ? ModSounds.KNOCKBACK : ModSounds.PUNCH, 1f, kick ? 0.7f : 1.15f);
    }

    // ---------------- passive 1: Unleashed Potential ----------------

    /** A well-timed shield block stores one Black Flash for the next M1 hit (5 seconds). */
    public static void onBlock(ServerPlayer p) {
        if (!isKj(p) || p.getTicksUsingItem() > 12) return;
        AwakeningData d = AwakeningManager.get(p);
        d.blackFlashUntil = p.getServer().getTickCount() + 100;
        EffectPackets.title(p, "PERFECT BLOCK", true);
        SaitamaParticleManager.sound(p.serverLevel(), p.position(), ModSounds.CRIT, 1f, 1.8f);
    }

    public static void blackFlash(ServerPlayer p, ServerLevel w, LivingEntity t) {
        Vec3 at = t.position().add(0, t.getBbHeight() * 0.6, 0);
        for (int i = 0; i < 7; i++) {                                   // jagged black-and-red bolts
            Vec3 dir = new Vec3(Math.sin(i * 2.4), Math.cos(i * 1.7) * 0.7, Math.cos(i * 2.4)).normalize();
            for (double s = 0.2; s < 2.2; s += 0.25)
                fx(w, i % 2 == 0 ? BLACK : RED, at.add(dir.scale(s)).add(0, Math.sin(s * 9) * 0.18, 0), 1, 0.02);
        }
        SaitamaParticleManager.burst(w, ParticleTypes.FLASH, at, 1, 0, 0, 0, 0);
        SaitamaParticleManager.sound(w, at, ModSounds.IMPACT, 1.2f, 1.7f);
        EffectPackets.title(p, "BLACK FLASH!", true);
        EffectPackets.shakeNear(w, at, 1.2f, 10);
    }

    // ---------------- passive 2: This Should End It (wall combo) ----------------

    private static boolean wallBehind(ServerLevel w, LivingEntity t, Vec3 look) {
        Vec3 from = t.position().add(0, t.getBbHeight() * 0.5, 0);
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        return w.clip(new ClipContext(from, from.add(flat.scale(2.5)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, t)).getType() == HitResult.Type.BLOCK;
    }

    /** Pins the target where it stands (never moved into the wall), then a Black Flash slap. */
    private static void wallCombo(ServerPlayer p, AwakeningData d, ServerLevel w, LivingEntity t, Vec3 look) {
        long now = p.getServer().getTickCount();
        d.wallComboReady = now + 80;
        d.busyUntil = now + 34;
        Vec3 pin = t.position();
        AnimPacket.play(p, "wall_combo");
        EffectPackets.title(p, "THIS SHOULD END IT", true);
        KnockbackManager.root(p, 30);
        TaskScheduler.repeat(p, 1, 1, 22, i -> { if (t.isAlive()) KnockbackManager.hold(t, pin); });
        TaskScheduler.later(p, 8, () -> {                                // shove into the wall
            if (!t.isAlive()) return;
            DamageManager.hit(p, t, 8, true);
            impact(w, t, false);
            fakeCrater(w, t.position(), 1.5);
        });
        TaskScheduler.later(p, 24, () -> {                               // furious slap
            if (!t.isAlive()) return;
            blackFlash(p, w, t);
            DamageManager.hit(p, t, 24, true);
            KnockbackManager.launch(t, new Vec3(-look.z, 0, look.x), 2.8, 0.6);   // sideways, away from the wall
        });
    }

    // ---------------- VFX ----------------

    public static void fx(ServerLevel w, ParticleOptions e, Vec3 at, int count, double spread) {
        int n = (int) Math.round(count * SaitamaConfig.I.kjVfxQuality);
        if (n > 0) SaitamaParticleManager.burst(w, e, at, Math.min(n, 120), spread, spread, spread, 0.04);
    }

    /** A crater drawn with block particles: nothing in the world is changed. */
    public static void fakeCrater(ServerLevel w, Vec3 at, double radius) {
        BlockState ground = w.getBlockState(BlockPos.containing(at.x, at.y - 0.6, at.z));
        if (!ground.isAir()) {
            BlockParticleOption chips = new BlockParticleOption(ParticleTypes.BLOCK, ground);
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                fx(w, chips, at.add(Math.cos(a) * radius, 0.2, Math.sin(a) * radius), 5, 0.3);
            }
        }
        SaitamaParticleManager.ring(w, at.add(0, 0.2, 0), radius * 0.5, 30, ParticleTypes.CLOUD, 0.8);
        SaitamaParticleManager.ring(w, at.add(0, 0.3, 0), radius, 36, ParticleTypes.LARGE_SMOKE, 0.15);
    }

    /** Server-driven movement: real motion instead of teleporting. */
    public static void motion(ServerPlayer p, Vec3 v) {
        p.setDeltaMovement(v);
        p.hurtMarked = true;
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
        p.fallDistance = 0;
    }
}
