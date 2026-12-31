package com.saitama.tsb.ability;

import com.saitama.tsb.particle.SaitamaParticleManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

final class BlockPosHelper {
    /** Block-textured particles launched upward from the ground block under pos. */
    static void risingDebris(ServerLevel w, ServerPlayer p, Vec3 pos) {
        BlockPos b = BlockPos.containing(pos).below();
        BlockState s = w.getBlockState(b);
        if (s.isAir()) s = w.getBlockState(b.below());
        if (!s.isAir()) SaitamaParticleManager.blockBurst(w, pos.add(0, 0.5, 0), s, 30, 0.6);
    }
}
