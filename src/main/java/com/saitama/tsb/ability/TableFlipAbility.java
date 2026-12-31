package com.saitama.tsb.ability;

import com.saitama.tsb.combat.*;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class TableFlipAbility implements Ability {
    @Override public String id() { return "table_flip"; }
    @Override public String displayName() { return "TABLE FLIP"; }
    @Override public int cooldownTicks() { return 800; }
    @Override public int busyTicks() { return 72; }

    @Override
    public void activate(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        SaitamaConfig c = SaitamaConfig.I;
        Vec3 look = p.getViewVector(1f);
        Vec3 dirH = new Vec3(look.x, 0, look.z);
        dirH = dirH.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : dirH.normalize();
        final Vec3 dir = dirH;
        final Vec3 base = p.position();
        final double halfAngle = 78.0;
        KnockbackManager.root(p, 60);
        p.swing(InteractionHand.MAIN_HAND, true);

        // Phase 1 - pressure builds around the player, with expanding wind rings.
        TaskScheduler.repeat(p, 0, 2, 8, i -> {
            double radius = 1.8 + i * 1.75;
            SaitamaParticleManager.ring(w, base.add(0, 0.25 + i * 0.05, 0), radius, 52,
                    i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.WHITE_ASH, 0.55);
            if (i == 0) {
                SaitamaParticleManager.sound(w, base, ModSounds.WIND, 1.5f, 0.55f);
                EffectPackets.shakeNear(w, base, 0.65f, 24);
                for (LivingEntity e : HitboxManager.radius(w, base, c.tableFlipRadius * 0.65, p, 100))
                    KnockbackManager.launch(e, e.position().subtract(base), 2.0, 0.55);
            }
            if (i == 4) SaitamaParticleManager.burst(w, ParticleTypes.END_ROD, base.add(0, 1, 0), 30, 2.2, 1.0, 2.2, 0.15);
        });

        // Phase 2 - ground grab. The crack/energy fan announces the full attack width.
        TaskScheduler.later(p, 16, () -> {
            p.swing(InteractionHand.MAIN_HAND, true);
            SaitamaParticleManager.sound(w, base, ModSounds.IMPACT, 1.3f, 0.45f);
            EffectPackets.shakeNear(w, base, 0.9f, 24);
            SaitamaParticleManager.arc(w, base.add(0, 0.5, 0), dir, c.tableFlipRadius, halfAngle, 96, ParticleTypes.END_ROD);
            SaitamaParticleManager.arc(w, base.add(0, 1.2, 0), dir, c.tableFlipRadius * 0.8, halfAngle, 80, ParticleTypes.CLOUD);
        });
        TaskScheduler.repeat(p, 16, 3, 8, i -> {
            Vec3 at = base.add(dir.scale(2 + i * (c.tableFlipRadius / 8.0)));
            SaitamaParticleManager.blockBurst(w, at.add(0, 0.2, 0), w.getBlockState(BlockPos.containing(at).below()), 12, 1.0);
            SaitamaParticleManager.burst(w, ParticleTypes.CRIT, at, 20, 1.8, 0.4, 1.8, 0.22);
            SaitamaParticleManager.burst(w, ParticleTypes.WHITE_ASH, at, 14, 1.7, 0.35, 1.7, 0.14);
            if (i % 2 == 0) SaitamaParticleManager.ring(w, at, 2.0 + i, 32, ParticleTypes.POOF, 0.65);
        });

        // Phase 3 - the flip. Area and damage scale with the larger configuration values.
        TaskScheduler.later(p, 36, () -> {
            List<BlockPos> tops = new ArrayList<>();
            List<BlockPos> all = TerrainCraterManager.fan(w, base, dir, c.tableFlipRadius, halfAngle, c.destructionDepth + 1, tops);
            DebrisManager.launch(w, p, tops, base, 1.45, 0.7);
            BlockDestructionManager.destroy(w, p, all, base);
            double cos = Math.cos(Math.toRadians(halfAngle));
            for (LivingEntity e : HitboxManager.radius(w, base, c.tableFlipRadius, p, 160)) {
                Vec3 to = e.position().subtract(base);
                Vec3 horizontal = new Vec3(to.x, 0, to.z);
                if (horizontal.lengthSqr() > 9 && horizontal.normalize().dot(dir) < cos) continue;
                DamageManager.hit(p, e, c.tableFlipDamage, true);
                KnockbackManager.launch(e, dir, 3.2, 2.6);
            }
            p.swing(InteractionHand.OFF_HAND, true);
            p.swing(InteractionHand.MAIN_HAND, true);

            for (int i = 0; i < 9; i++) {
                Vec3 at = base.add(dir.scale(3 + i * (c.tableFlipRadius / 9.0)));
                SaitamaParticleManager.dust(w, at.add(0, 0.5, 0), 2.8, 18);
                SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, at.add(0, 1, 0), 8, 1.8, 1.1, 1.8, 0.12);
            }
            SaitamaParticleManager.arc(w, base.add(0, 0.5, 0), dir, c.tableFlipRadius * 0.72, halfAngle, 100, ParticleTypes.EXPLOSION);
            SaitamaParticleManager.arc(w, base.add(0, 1.2, 0), dir, c.tableFlipRadius * 0.96, halfAngle, 120, ParticleTypes.CLOUD);
            SaitamaParticleManager.arc(w, base.add(0, 2.0, 0), dir, c.tableFlipRadius * 0.58, halfAngle, 88, ParticleTypes.END_ROD);
            SaitamaParticleManager.line(w, base.add(0, 1, 0), dir, c.tableFlipRadius, 0.55, ParticleTypes.CRIT, 0.9);
            SaitamaParticleManager.sound(w, base, ModSounds.HEAVY, 2.5f, 0.5f);
            SaitamaParticleManager.sound(w, base, ModSounds.THUNDER, 1.2f, 1.3f);
            EffectPackets.shakeNear(w, base, 1.8f, 36);
            EffectPackets.flash(p, 0.45f, 8);
        });

        // Phase 4 - impact and multiple aftershock rings.
        TaskScheduler.later(p, 50, () -> {
            Vec3 mid = base.add(dir.scale(c.tableFlipRadius * 0.58));
            SaitamaParticleManager.dust(w, mid.add(0, 1, 0), c.tableFlipRadius * 0.72, 100);
            SaitamaParticleManager.ring(w, mid.add(0, 0.5, 0), c.tableFlipRadius * 0.68, 100, ParticleTypes.EXPLOSION, 1.35);
            SaitamaParticleManager.ring(w, mid.add(0, 1.1, 0), c.tableFlipRadius * 0.5, 96, ParticleTypes.END_ROD, 1.0);
            SaitamaParticleManager.burst(w, ParticleTypes.CRIT, mid.add(0, 1, 0), 80, 4, 2.0, 4, 0.3);
            SaitamaParticleManager.ring(w, mid.add(0, 0.3, 0), 5, 56, ParticleTypes.POOF, 1.0);
            SaitamaParticleManager.sound(w, mid, ModSounds.IMPACT, 2.0f, 0.55f);
            EffectPackets.shakeNear(w, mid, 1.2f, 24);
        });
        TaskScheduler.repeat(p, 54, 5, 4, i -> {
            Vec3 mid = base.add(dir.scale(c.tableFlipRadius * (0.4 + i * 0.12)));
            SaitamaParticleManager.ring(w, mid.add(0, 0.3 + i * 0.25, 0), 3.5 + i * 2.0,
                    48 + i * 8, ParticleTypes.CLOUD, 0.7);
            SaitamaParticleManager.burst(w, ParticleTypes.WHITE_ASH, mid, 16, 2.0 + i, 0.4, 2.0 + i, 0.08);
        });
    }
}
