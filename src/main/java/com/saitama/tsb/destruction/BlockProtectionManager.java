package com.saitama.tsb.destruction;

import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockProtectionManager {
    public static boolean canDestroy(ServerLevel world, ServerPlayer player, BlockPos pos) {
        SaitamaConfig config = SaitamaConfig.I;
        if (!config.enableBlockDestruction) return false;
        if (!config.kjBreaksBlocks && com.saitama.tsb.combat.KjCombat.isKj(player)) return false;
        if (player.isSpectator() || player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) return false;
        if (!world.isInWorldBounds(pos) || !world.getWorldBorder().isWithinBounds(pos)) return false;

        BlockState state = world.getBlockState(pos);
        if (state.isAir()) return false;
        float hardness = state.getDestroySpeed(world, pos);
        if (hardness < 0 || hardness > config.maxBlockHardness) return false;

        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (config.blockBlacklist.contains(id)) return false;
        if (!config.blockWhitelist.isEmpty() && !config.blockWhitelist.contains(id)) return false;
        if (state.hasBlockEntity() && config.protectBlockEntities) return false;
        if (!world.mayInteract(player, pos)) return false; // Vanilla spawn protection.

        // Forge's BreakEvent used to allow Forge claim mods to veto this action. Fabric has no
        // universal equivalent for arbitrary third-party claim APIs; integrations must hook here.
        // Vanilla spawn protection and the mod's own whitelist/blacklist checks remain active.
        return true;
    }

    private BlockProtectionManager() {}
}
