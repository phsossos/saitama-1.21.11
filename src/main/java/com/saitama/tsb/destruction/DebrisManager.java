package com.saitama.tsb.destruction;

import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Launches a capped number of real blocks as short-lived falling blocks (vanish on landing). */
public final class DebrisManager {
    public static int launch(ServerLevel w, ServerPlayer p, Collection<BlockPos> sources, Vec3 center,
                             double up, double out) {
        SaitamaConfig c = SaitamaConfig.I;
        if (!c.enableFlyingDebris || !c.enableBlockDestruction) return 0;
        int cap = (int) Math.round(c.maxDebris * c.debrisQuality);
        if (cap <= 0) return 0;
        List<BlockPos> cand = new ArrayList<>();
        for (BlockPos b : sources) if (w.getBlockState(b.above()).isAir()) cand.add(b);
        Collections.shuffle(cand);
        Random r = new Random();
        int n = 0;
        for (BlockPos b : cand) {
            if (n >= cap) break;
            if (!BlockProtectionManager.canDestroy(w, p, b)) continue;
            BlockState s = w.getBlockState(b);
            if (s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) continue;
            FallingBlockEntity fb = FallingBlockEntity.fall(w, b, s);
            fb.disableDrop();
            Vec3 dir = Vec3.atCenterOf(b).subtract(center);
            dir = new Vec3(dir.x, 0, dir.z);
            dir = dir.lengthSqr() > 1e-4 ? dir.normalize() : new Vec3(0, 0, 0);
            fb.setDeltaMovement(dir.x * out * (0.4 + r.nextDouble()), up * (0.5 + r.nextDouble()), dir.z * out * (0.4 + r.nextDouble()));
            fb.hurtMarked = true;
            n++;
        }
        return n;
    }
}
