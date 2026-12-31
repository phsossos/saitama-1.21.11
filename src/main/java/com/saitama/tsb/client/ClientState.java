package com.saitama.tsb.client;

import com.saitama.tsb.network.StateSyncPacket;

public final class ClientState {
    public static boolean enabled, serious, hud = true;
    public static boolean kj, tide;
    public static int locked, seriesDamage;
    public static int awakening, required = 200;
    public static int level = 1, xp, xpRequired, kills, ironHearts;
    public static final int[] cd = new int[5], cdTotal = {1, 1, 1, 1, 1};

    public static void apply(StateSyncPacket s) {
        enabled = s.enabled(); serious = s.serious(); awakening = s.awakening(); required = Math.max(1, s.required());
        level = Math.max(1, s.level()); xp = Math.max(0, s.xp()); xpRequired = Math.max(0, s.xpRequired());
        kills = Math.max(0, s.kills()); ironHearts = Math.max(0, s.ironHearts());
        kj = (s.flags() & 1) != 0; tide = (s.flags() & 32) != 0; locked = (s.flags() >> 1) & 15; seriesDamage = s.seriesDamage();
        for (int i = 0; i < 5; i++) { cd[i] = s.cd()[i]; cdTotal[i] = Math.max(1, s.cdTotal()[i]); }
    }

    public static void tick() { for (int i = 0; i < 5; i++) if (cd[i] > 0) cd[i]--; }

    public static void reset() {
        enabled = false; serious = false; kj = false; tide = false; locked = 0; awakening = 0; level = 1; xp = 0; xpRequired = 0; kills = 0; ironHearts = 0;
        for (int i = 0; i < 5; i++) cd[i] = 0;
    }
}
