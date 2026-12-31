package com.saitama.tsb.destruction;

import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Pure shape generators (no world changes) plus rim cracking. */
public final class TerrainCraterManager {
    /** Bowl-shaped crater: radius R, depth D, a little headroom above the centre. */
    public static List<BlockPos> bowl(Vec3 center, int radius, int depth) {
        List<BlockPos> out = new ArrayList<>();
        if (!SaitamaConfig.I.enableTerrainCraters) return out;
        BlockPos c = BlockPos.containing(center);
        int up = Math.max(2, radius / 3);
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                double r2 = (dx * dx + dz * dz) / (double) (radius * radius);
                if (r2 > 1) continue;
                int d = (int) Math.ceil(depth * Math.sqrt(1 - r2));
                for (int dy = up; dy >= -d; dy--) out.add(c.offset(dx, dy, dz));
            }
        return out;
    }

    /** Wide circular crater that also clears up to 10 blocks above ground level (trees, walls). */
    public static List<BlockPos> disk(Vec3 center, int radius, int depth) {
        List<BlockPos> out = new ArrayList<>();
        if (!SaitamaConfig.I.enableTerrainCraters) return out;
        BlockPos c = BlockPos.containing(center);
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                double r2 = (dx * dx + dz * dz) / (double) (radius * radius);
                if (r2 > 1) continue;
                int d = Math.max(1, (int) Math.ceil(depth * Math.sqrt(1 - r2)));
                for (int dy = 10; dy >= -d; dy--) out.add(c.offset(dx, dy, dz));
            }
        return out;
    }

    public static List<BlockPos> sphere(Vec3 center, double r) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos c = BlockPos.containing(center);
        int ir = (int) Math.ceil(r);
        for (int x = -ir; x <= ir; x++) for (int y = -ir; y <= ir; y++) for (int z = -ir; z <= ir; z++)
            if (x * x + y * y + z * z <= r * r) out.add(c.offset(x, y, z));
        return out;
    }

    /** Cylindrical tunnel from start along dir. */
    public static List<BlockPos> tunnel(Vec3 start, Vec3 dir, double length, double radius) {
        Set<BlockPos> out = new LinkedHashSet<>();
        Vec3 d = dir.normalize();
        int ir = (int) Math.ceil(radius);
        for (double t = 0; t <= length; t += 1.0) {
            BlockPos c = BlockPos.containing(start.add(d.scale(t)));
            for (int x = -ir; x <= ir; x++) for (int y = -ir; y <= ir; y++) for (int z = -ir; z <= ir; z++)
                if (x * x + y * y + z * z <= radius * radius) out.add(c.offset(x, y, z));
        }
        return new ArrayList<>(out);
    }

    /** Terrain slice in a fan in front of origin. tops receives the surface blocks. */
    public static List<BlockPos> fan(ServerLevel w, Vec3 origin, Vec3 dirH, int radius, double halfAngleDeg,
                                     int depth, List<BlockPos> tops) {
        List<BlockPos> out = new ArrayList<>();
        double cos = Math.cos(Math.toRadians(halfAngleDeg));
        Vec3 d = new Vec3(dirH.x, 0, dirH.z).normalize();
        int oy = (int) Math.floor(origin.y);
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > radius || dist < 1.5) continue;
                if ((dx * d.x + dz * d.z) / dist < cos) continue;
                BlockPos col = BlockPos.containing(origin.x + dx, oy + 1, origin.z + dz);
                BlockPos top = null;
                for (int y = oy + 1; y >= oy - 4; y--) {
                    BlockPos b = new BlockPos(col.getX(), y, col.getZ());
                    if (w.getBlockState(b).isRedstoneConductor(w, b)) { top = b; break; }
                }
                if (top == null) continue;
                if (tops != null) tops.add(top);
                for (int k = 0; k < depth; k++) out.add(top.below(k));
            }
        return out;
    }

    /** Replace a few rim blocks with cracked/rubble variants (protected, limited). */
    public static void crackRim(ServerLevel w, ServerPlayer p, Vec3 center, int radius, int max) {
        if (!SaitamaConfig.I.enableTerrainCraters || !SaitamaConfig.I.enableBlockDestruction) return;
        Random rng = new Random();
        BlockPos c = BlockPos.containing(center);
        int done = 0;
        for (int i = 0; i < max * 4 && done < max; i++) {
            double a = rng.nextDouble() * Math.PI * 2, r = radius + 1 + rng.nextInt(3);
            BlockPos q = c.offset((int) (Math.cos(a) * r), 3, (int) (Math.sin(a) * r));
            for (int y = 0; y < 8; y++) {
                BlockPos b = q.below(y);
                BlockState s = w.getBlockState(b);
                if (s.isAir()) continue;
                BlockState n = null;
                if (s.is(Blocks.STONE)) n = Blocks.COBBLESTONE.defaultBlockState();
                else if (s.is(Blocks.STONE_BRICKS)) n = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
                else if (s.is(Blocks.DEEPSLATE)) n = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
                else if (s.is(Blocks.GRASS_BLOCK)) n = Blocks.COARSE_DIRT.defaultBlockState();
                else if (s.is(Blocks.DIRT)) n = Blocks.COARSE_DIRT.defaultBlockState();
                if (n != null && BlockProtectionManager.canDestroy(w, p, b)) {
                    w.setBlockAndUpdate(b, n);
                    done++;
                }
                break;
            }
        }
    }
}
