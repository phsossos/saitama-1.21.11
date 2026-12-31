package com.saitama.tsb.network;

import net.minecraft.network.FriendlyByteBuf;

public record StateSyncPacket(boolean enabled, boolean serious, int awakening, int required, int[] cd, int[] cdTotal,
                              int level, int xp, int xpRequired, int kills, int ironHearts, int flags, int seriesDamage) {
    static void encode(StateSyncPacket v, FriendlyByteBuf b) {
        b.writeBoolean(v.enabled); b.writeBoolean(v.serious);
        b.writeVarInt(v.awakening); b.writeVarInt(v.required);
        for (int i = 0; i < 5; i++) { b.writeVarInt(v.cd[i]); b.writeVarInt(v.cdTotal[i]); }
        b.writeVarInt(v.level); b.writeVarInt(v.xp); b.writeVarInt(v.xpRequired); b.writeVarInt(v.kills);
        b.writeVarInt(v.ironHearts); b.writeVarInt(v.flags); b.writeVarInt(v.seriesDamage);
    }

    static StateSyncPacket decode(FriendlyByteBuf b) {
        boolean en = b.readBoolean(), se = b.readBoolean();
        int aw = b.readVarInt(), rq = b.readVarInt();
        int[] cd = new int[5], tot = new int[5];
        for (int i = 0; i < 5; i++) { cd[i] = b.readVarInt(); tot[i] = b.readVarInt(); }
        int level = b.readVarInt(), xp = b.readVarInt(), xpRequired = b.readVarInt(), kills = b.readVarInt();
        int ironHearts = b.readVarInt();
        int flags = b.readVarInt();
        int seriesDamage = b.readVarInt();
        return new StateSyncPacket(en, se, aw, rq, cd, tot, level, xp, xpRequired, kills, ironHearts, flags, seriesDamage);
    }
}
