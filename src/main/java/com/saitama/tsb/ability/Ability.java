package com.saitama.tsb.ability;

import net.minecraft.server.level.ServerPlayer;

public interface Ability {
    String id();
    String displayName();
    int cooldownTicks();
    /** Ticks during which the player cannot start another action. */
    int busyTicks();
    void activate(ServerPlayer p);
    /** Checked before anything is consumed (cooldown, 20 Series use). False = the move does not happen. */
    default boolean canActivate(ServerPlayer p) { return true; }
}
