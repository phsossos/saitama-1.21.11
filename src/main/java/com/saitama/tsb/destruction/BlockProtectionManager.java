package com.saitama.tsb.destruction;

import com.saitama.tsb.config.SaitamaConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;

public final class BlockProtectionManager {
    public static boolean canDestroy(ServerLevel w, ServerPlayer p, BlockPos pos) {
        SaitamaConfig c = SaitamaConfig.I;
        if (!c.enableBlockDestruction) return false;
        if (!c.kjBreaksBlocks && com.saitama.tsb.combat.KjCombat.isKj(p)) return false;
        if (p.isSpectator() || p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) return false;
        if (!w.isInWorldBounds(pos) || !w.getWorldBorder().isWithinBounds(pos)) return false;
        BlockState s = w.getBlockState(pos);
        if (s.isAir()) return false;
        float hardness = s.getDestroySpeed(w, pos);
        if (hardness < 0 || hardness > c.maxBlockHardness) return false;
        String id = ForgeRegistries.BLOCKS.getKey(s.getBlock()).toString();
        if (c.blockBlacklist.contains(id)) return false;
        if (!c.blockWhitelist.isEmpty() && !c.blockWhitelist.contains(id)) return false;
        boolean hasBE = s.hasBlockEntity();
        if (hasBE && c.protectBlockEntities) return false;
        if (!w.mayInteract(p, pos)) return false; // vanilla spawn protection
        if (c.respectRegionProtection) {
            // claim/protection mods cancel this Forge event
            if (MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(w, pos, s, p))) return false;
        }
        return true;
    }
}
