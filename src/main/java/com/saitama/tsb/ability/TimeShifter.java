package com.saitama.tsb.ability;

import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;

/**
 * Advances world time as a short time-lapse. Writes the time directly, so it works even with
 * doDaylightCycle=false, and no mod setting can block it. Independent of the caster staying alive.
 */
public final class TimeShifter {
    private static long remaining;
    private static int ticksLeft;

    public static void start(long amount, int lapseTicks) {
        remaining += amount;
        ticksLeft = Math.max(1, lapseTicks);
    }

    public static void tick(MinecraftServer server) {
        if (remaining <= 0) return;
        long step = ticksLeft <= 1 ? remaining : remaining / ticksLeft;
        remaining -= step;
        ticksLeft--;
        ServerLevel over = server.overworld();
        over.setDayTime(over.getDayTime() + step);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ServerLevel w = p.serverLevel();
            p.connection.send(new ClientboundSetTimePacket(w.getGameTime(), w.getDayTime(),
                    w.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)));
        }
    }

    public static void clear() { remaining = 0; ticksLeft = 0; }
}
