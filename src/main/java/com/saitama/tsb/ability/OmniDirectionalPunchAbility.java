package com.saitama.tsb.ability;

import com.saitama.tsb.combat.*;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stomp, carry everyone caught into the air, strike them from all sides while they hang there,
 * then drive them into the ground. Times below are in unstretched ticks (see Timing).
 */
public class OmniDirectionalPunchAbility implements Ability {
    private static final int DASHES = 12;
    private static final int RISE_FROM = 2, RISE_TICKS = 16, FINISH = 22 + DASHES * 3 + 4;
    @Override public String id() { return "omni_directional_punch"; }
    @Override public String displayName() { return "OMNI-DIRECTIONAL PUNCH"; }
    @Override public int cooldownTicks() { return 1200; }
    @Override public int busyTicks() { return 20 + DASHES * 3 + 26; }

    /** A target being carried: where it was picked up, its place in the cluster, and when. */
    private record Lifted(Vec3 from, Vec3 slot, double since) {}

    /** How high the cluster hangs; lower under a ceiling. The cutscene camera uses the same number. */
    public static double liftHeight(Level level, Entity viewer, Vec3 ground) {
        HitResult up = level.clip(new ClipContext(ground.add(0, 0.5, 0), ground.add(0, 9, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
        double room = up.getType() == HitResult.Type.MISS ? 9 : up.getLocation().y - ground.y;
        return Math.max(0, Math.min(5.5, room - 3));
    }

    @Override
    public void activate(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        SaitamaConfig c = SaitamaConfig.I;
        Vec3 start = p.position();
        long began = p.getServer().getTickCount();
        float stretch = Timing.of(id());
        KnockbackManager.root(p, 20);
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, TaskScheduler.scaled(busyTicks()) + 20, 0, false, false, false));

        // pick the centre of the show: nearest living thing, else a point ahead
        List<LivingEntity> near = HitboxManager.radius(w, start, 22, p, 1);
        Vec3 look = p.getViewVector(1f);
        Vec3 ground = near.isEmpty() ? start.add(new Vec3(look.x, 0, look.z).normalize().scale(5)) : near.get(0).position();
        LivingEntity focus = near.isEmpty() ? null : near.get(0);
        Vec3 core = ground.add(0, liftHeight(w, p, ground), 0);
        Map<LivingEntity, Lifted> lifted = new LinkedHashMap<>();
        if (focus != null) lift(lifted, focus, RISE_FROM);

        // Phase 1 - stomp: everyone in reach leaves the ground
        p.swing(InteractionHand.OFF_HAND, true);
        SaitamaParticleManager.sound(w, start, ModSounds.HEAVY, 2f, 0.7f);
        SaitamaParticleManager.ring(w, start.add(0, 0.2, 0), 2, 40, ParticleTypes.CLOUD, 0.9);
        SaitamaParticleManager.ring(w, start.add(0, 0.2, 0), 5, 50, ParticleTypes.POOF, 0.8);
        EffectPackets.shakeNear(w, start, 1.1f, 24);
        BlockDestructionManager.destroy(w, p, TerrainCraterManager.bowl(start, 4, 1), start);
        TerrainCraterManager.crackRim(w, p, start, 4, 15);
        for (LivingEntity e : HitboxManager.radius(w, start, 11, p, 40)) {
            DamageManager.hit(p, e, 5, true);
            lift(lifted, e, RISE_FROM);
        }

        // hold them up every real tick until the finishing blow
        TaskScheduler.everyTick(p, RISE_FROM, FINISH - RISE_FROM,
                i -> carry(lifted, core, (p.getServer().getTickCount() - began) / (double) stretch));

        // Phase 2 - strike from every side of the cluster, above and below
        TaskScheduler.repeat(p, 22, 3, DASHES, i -> {
            Vec3 cc = focus != null && focus.isAlive() && !lifted.containsKey(focus) ? focus.position() : core;
            double ang = Math.toRadians(i * 137.5), rad = 3.2 + (i % 3) * 0.7;
            Vec3 from = p.position();
            Vec3 dest = cc.add(Math.cos(ang) * rad, Math.sin(i * 1.9) * 1.8 - 0.4, Math.sin(ang) * rad);
            SaitamaParticleManager.afterimage(w, from);
            if (KnockbackManager.teleportFacing(p, dest, cc.add(0, 1, 0))) {
                KjCombat.motion(p, Vec3.ZERO);
                p.fallDistance = 0;
                SaitamaParticleManager.line(w, from.add(0, 1, 0), dest.subtract(from), from.distanceTo(dest), 0.8, ParticleTypes.CRIT, 0.05);
                Vec3 through = cc.subtract(dest);
                SaitamaParticleManager.line(w, dest.add(0, 1, 0), through, through.length() * 1.8, 0.45, ParticleTypes.END_ROD, 0.02);
                SaitamaParticleManager.afterimage(w, dest);
            }
            p.swing(i % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            for (LivingEntity e : HitboxManager.radius(w, cc, 7, p, 40)) {
                DamageManager.hit(p, e, 12, true);
                lift(lifted, e, (p.getServer().getTickCount() - began) / (double) stretch);
            }
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, cc.add(0, 1, 0), 3, 1.0, 1.0, 1.0, 0.02);
            SaitamaParticleManager.burst(w, ParticleTypes.CRIT, cc.add(0, 1, 0), 16, 1.1, 0.8, 1.1, 0.25);
            SaitamaParticleManager.ring(w, cc.add(0, 0.4 + (i % 4) * 0.4, 0), 1.6 + (i % 3) * 0.6, 24, ParticleTypes.POOF, 0.25);
            SaitamaParticleManager.sound(w, cc, ModSounds.PUNCH, 1f, 0.9f + (i % 4) * 0.1f);
            EffectPackets.shakeNear(w, cc, 0.35f, 4);
        });

        // Phase 3 - rise above them, then one blow straight down
        TaskScheduler.later(p, FINISH - 10, () -> {
            Vec3 back = new Vec3(start.x - ground.x, 0, start.z - ground.z);
            back = back.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : back.normalize();
            KnockbackManager.teleportFacing(p, core.add(back.scale(2.2)).add(0, 2.6, 0), core.add(0, 0.5, 0));
            KjCombat.motion(p, Vec3.ZERO);
            SaitamaParticleManager.gather(w, p.getEyePosition(), 3, 25, ParticleTypes.END_ROD);
            SaitamaParticleManager.sound(w, core, ModSounds.WIND, 1.5f, 0.5f);
        });
        TaskScheduler.later(p, FINISH, () -> {
            p.swing(InteractionHand.MAIN_HAND, true);
            double r = c.omniDirectionalRadius;
            Set<LivingEntity> struck = new LinkedHashSet<>(lifted.keySet());
            struck.addAll(HitboxManager.radius(w, ground, r, p, 40));
            for (LivingEntity e : struck) {
                if (!e.isAlive()) continue;
                DamageManager.hit(p, e, 120, true);
                if (lifted.containsKey(e)) KnockbackManager.launch(e, e.position().subtract(core), 0.3, -2.8);
                else KnockbackManager.launch(e, e.position().subtract(ground), 4.5, 1.4);
            }
            SaitamaParticleManager.burst(w, ParticleTypes.FLASH, core.add(0, 1, 0), 1, 0, 0, 0, 0);
            SaitamaParticleManager.ring(w, core.add(0, 1, 0), 4, 64, ParticleTypes.CLOUD, 1.2);
            SaitamaParticleManager.line(w, p.getEyePosition(), ground.subtract(p.getEyePosition()),
                    p.getEyePosition().distanceTo(ground), 0.3, ParticleTypes.END_ROD, 0.05);
            SaitamaParticleManager.sound(w, core, ModSounds.HEAVY, 3f, 0.5f);
        });
        TaskScheduler.later(p, FINISH + 3, () -> {                          // they hit the ground
            double r = c.omniDirectionalRadius;
            for (LivingEntity e : lifted.keySet())
                if (e.isAlive()) KnockbackManager.launch(e, e.position().subtract(ground), 1.8, 0.9);
            List<net.minecraft.core.BlockPos> crater = TerrainCraterManager.bowl(ground, (int) r, c.destructionDepth);
            DebrisManager.launch(w, p, crater, ground, 1.2, 0.9);
            BlockDestructionManager.destroy(w, p, crater, ground);
            for (int i = 1; i <= 4; i++)
                SaitamaParticleManager.ring(w, ground.add(0, 0.4 + i * 0.2, 0), i * r / 3, 64, i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.EXPLOSION, 1.4);
            SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION_EMITTER, ground.add(0, 1, 0), 1, 0, 0, 0, 0);
            SaitamaParticleManager.dust(w, ground.add(0, 1, 0), r * 0.7, 90);
            SaitamaParticleManager.burst(w, ParticleTypes.CRIT, ground.add(0, 1, 0), 70, r * 0.45, 1.4, r * 0.45, 0.3);
            SaitamaParticleManager.sound(w, ground, ModSounds.BOOM, 2.5f, 0.6f);
            EffectPackets.shakeNear(w, ground, 2.0f, 40);
            EffectPackets.flash(p, 0.8f, 10);
            TerrainCraterManager.crackRim(w, p, ground, (int) r, 30);
        });
    }

    /** Add a target to the cluster: every mob, bosses too. Creative players are left alone. */
    private static void lift(Map<LivingEntity, Lifted> lifted, LivingEntity e, double now) {
        if (lifted.containsKey(e) || (e instanceof Player pl && (pl.isCreative() || pl.isSpectator()))) return;
        int n = lifted.size();
        double a = n * 2.39996, r = n == 0 ? 0 : 1.1 + 0.25 * Math.sqrt(n);
        lifted.put(e, new Lifted(e.position(), new Vec3(Math.cos(a) * r, (n % 3) * 0.35, Math.sin(a) * r), now));
    }

    private static void carry(Map<LivingEntity, Lifted> lifted, Vec3 core, double now) {
        lifted.forEach((e, l) -> {
            if (!e.isAlive()) return;
            double f = Math.max(0, Math.min(1, (now - l.since()) / RISE_TICKS));
            f = 1 - (1 - f) * (1 - f);
            Vec3 pos = l.from().lerp(core.add(l.slot()), f);
            if (f >= 1) pos = pos.add(0, Math.sin(now * 0.9 + l.slot().x * 3) * 0.08, 0);
            KnockbackManager.hold(e, pos);
            e.setDeltaMovement(Vec3.ZERO);
            e.fallDistance = 0;
        });
    }
}
