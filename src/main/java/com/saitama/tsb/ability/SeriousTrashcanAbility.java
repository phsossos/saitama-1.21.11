package com.saitama.tsb.ability;

import com.saitama.tsb.network.AnimPacket;
import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.combat.*;
import com.saitama.tsb.destruction.*;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.particle.SaitamaParticleManager;
import com.saitama.tsb.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

import java.util.List;

/** Triggered by using the Saitama Trash Can item in Serious Mode. Does NOT end Serious Mode. */
public class SeriousTrashcanAbility {
    public static final String ID = "serious_trashcan";

    public static boolean use(ServerPlayer p, AwakeningData d) {
        long now = p.getServer().getTickCount();
        if (!CooldownManager.ready(d, ID, now) || now < d.busyUntil) return false;
        CooldownManager.start(d, ID, 160, now);
        d.busyUntil = now + 20;
        AnimPacket.play(p, "serious_trashcan");
        ServerLevel w = p.serverLevel();
        EffectPackets.title(p, "SERIOUS TRASHCAN!", true);
        p.swing(InteractionHand.MAIN_HAND, true);
        KnockbackManager.root(p, 10);
        TaskScheduler.repeat(p, 0, 1, 8, i ->
                SaitamaParticleManager.gather(w, p.getEyePosition().add(p.getViewVector(1f)), 1.5, 4, ParticleTypes.CLOUD));
        TaskScheduler.later(p, 8, () -> {
            p.swing(InteractionHand.OFF_HAND, true);
            SaitamaParticleManager.sound(w, p.position(), ModSounds.CRIT, 1f, 0.6f);
            Vec3 dir = p.getViewVector(1f);
            Vec3[] pos = {p.getEyePosition().add(dir)};
            boolean[] done = {false};
            ItemParticleOption trash = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.CAULDRON));
            TaskScheduler.repeat(p, 0, 1, 25, i -> {
                if (done[0]) return;
                Vec3 next = pos[0].add(dir.scale(2.4));
                BlockHitResult hr = w.clip(new ClipContext(pos[0], next, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, p));
                List<LivingEntity> es = w.getEntitiesOfClass(LivingEntity.class, new AABB(pos[0], next).inflate(1.0),
                        e -> e != p && e.isAlive() && !e.isSpectator());
                SaitamaParticleManager.burst(w, trash, pos[0], 6, 0.2, 0.2, 0.2, 0.05);
                SaitamaParticleManager.burst(w, ParticleTypes.CLOUD, pos[0], 2, 0.1, 0.1, 0.1, 0.02);
                boolean block = hr.getType() == HitResult.Type.BLOCK;
                if (block || !es.isEmpty()) {
                    done[0] = true;
                    Vec3 at = block ? hr.getLocation() : es.get(0).position().add(0, 1, 0);
                    for (LivingEntity e : HitboxManager.radius(w, at, 5.5, p, 18)) {
                        DamageManager.hit(p, e, 36, true);
                        KnockbackManager.launch(e, dir, 3.5, 0.8);
                    }
                    BlockDestructionManager.destroy(w, p, TerrainCraterManager.sphere(at, 3.5), at);
                    SaitamaParticleManager.burst(w, trash, at, 40, 1, 1, 1, 0.3);
                    SaitamaParticleManager.ring(w, at, 3.5, 48, ParticleTypes.CLOUD, 1.0);
                    SaitamaParticleManager.ring(w, at, 5.0, 60, ParticleTypes.POOF, 0.8);
                    SaitamaParticleManager.burst(w, ParticleTypes.EXPLOSION, at, 6, 0.8, 0.8, 0.8, 0.02);
                    SaitamaParticleManager.sound(w, at, ModSounds.IMPACT, 1.5f, 0.8f);
                    SaitamaParticleManager.sound(w, at, ModSounds.HEAVY, 1.5f, 1.2f);
                    EffectPackets.shakeNear(w, at, 1.0f, 12);
                } else pos[0] = next;
            });
        });
        return true;
    }
}
