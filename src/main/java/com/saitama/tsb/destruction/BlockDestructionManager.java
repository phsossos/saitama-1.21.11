package com.saitama.tsb.destruction;

import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.particle.SaitamaParticleManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** All world changes happen here, on the server, with a per-tick block budget. */
public final class BlockDestructionManager {
    private static final class Job {
        final ServerLevel world; final UUID player; final ArrayDeque<BlockPos> queue; int n;
        Job(ServerLevel w, UUID p, ArrayDeque<BlockPos> q) { world = w; player = p; queue = q; }
    }
    private static final List<Job> JOBS = new ArrayList<>();
    private static final Random RNG = new Random();

    public static boolean enabled() { return SaitamaConfig.I.enableBlockDestruction; }

    /** Queue blocks for destruction, nearest to origin first, capped by maxBlocksPerAttack. Returns queued count. */
    public static int destroy(ServerLevel w, ServerPlayer p, Collection<BlockPos> candidates, Vec3 origin) {
        return destroy(w, p, candidates, origin, SaitamaConfig.I.maxBlocksPerAttack);
    }

    public static int destroy(ServerLevel w, ServerPlayer p, Collection<BlockPos> candidates, Vec3 origin, int cap) {
        SaitamaConfig c = SaitamaConfig.I;
        if (!c.enableBlockDestruction || cap <= 0) return 0;
        List<BlockPos> sorted = new ArrayList<>(new LinkedHashSet<>(candidates));
        sorted.sort(Comparator.comparingDouble(b -> dist2(b, origin)));
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        for (BlockPos b : sorted) {
            if (q.size() >= cap) break;
            if (BlockProtectionManager.canDestroy(w, p, b)) q.add(b.immutable());
        }
        if (!q.isEmpty()) JOBS.add(new Job(w, p.getUUID(), q));
        return q.size();
    }

    private static double dist2(BlockPos b, Vec3 o) {
        double dx = b.getX() + .5 - o.x, dy = b.getY() + .5 - o.y, dz = b.getZ() + .5 - o.z;
        return dx * dx + dy * dy + dz * dz;
    }

    public static void tick(MinecraftServer server) {
        if (JOBS.isEmpty()) return;
        int budget = SaitamaConfig.I.maxBlocksPerTick;
        for (Iterator<Job> it = JOBS.iterator(); it.hasNext() && budget > 0; ) {
            Job j = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(j.player);
            if (p == null || p.isRemoved() || p.serverLevel() != j.world) { it.remove(); continue; }
            while (budget > 0 && !j.queue.isEmpty()) {
                BlockPos pos = j.queue.poll();
                budget--;
                if (!BlockProtectionManager.canDestroy(j.world, p, pos)) continue;
                BlockState s = j.world.getBlockState(pos);
                String mode = SaitamaConfig.I.blockDropMode;
                if ("ALL".equals(mode) || ("SOME".equals(mode) && RNG.nextInt(4) == 0)) Block.dropResources(s, j.world, pos);
                j.world.setBlock(pos, j.world.getFluidState(pos).createLegacyBlock(), Block.UPDATE_ALL);
                if ((j.n++ % 6) == 0) SaitamaParticleManager.blockBurst(j.world, Vec3.atCenterOf(pos), s, 4, 0.4);
            }
            if (j.queue.isEmpty()) it.remove();
        }
    }
}
