package com.saitama.tsb.network;

import com.saitama.tsb.SaitamaTSB;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record StateSyncPacket(boolean enabled, boolean serious, int awakening, int required, int[] cd, int[] cdTotal,
                              int level, int xp, int xpRequired, int kills, int ironHearts, int flags, int seriesDamage)
        implements CustomPacketPayload {
    public static final Type<StateSyncPacket> TYPE = new Type<>(SaitamaTSB.id("state_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StateSyncPacket> CODEC = StreamCodec.of(
            StateSyncPacket::encode, StateSyncPacket::decode);

    private static void encode(RegistryFriendlyByteBuf b, StateSyncPacket v) {
        b.writeBoolean(v.enabled); b.writeBoolean(v.serious);
        b.writeVarInt(v.awakening); b.writeVarInt(v.required);
        for (int i = 0; i < 5; i++) { b.writeVarInt(v.cd[i]); b.writeVarInt(v.cdTotal[i]); }
        b.writeVarInt(v.level); b.writeVarInt(v.xp); b.writeVarInt(v.xpRequired); b.writeVarInt(v.kills);
        b.writeVarInt(v.ironHearts); b.writeVarInt(v.flags); b.writeVarInt(v.seriesDamage);
    }

    private static StateSyncPacket decode(RegistryFriendlyByteBuf b) {
        boolean en = b.readBoolean(), se = b.readBoolean();
        int aw = b.readVarInt(), rq = b.readVarInt();
        int[] cd = new int[5], tot = new int[5];
        for (int i = 0; i < 5; i++) { cd[i] = b.readVarInt(); tot[i] = b.readVarInt(); }
        int level = b.readVarInt(), xp = b.readVarInt(), xpRequired = b.readVarInt(), kills = b.readVarInt();
        int ironHearts = b.readVarInt(), flags = b.readVarInt(), seriesDamage = b.readVarInt();
        return new StateSyncPacket(en, se, aw, rq, cd, tot, level, xp, xpRequired, kills, ironHearts, flags, seriesDamage);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
