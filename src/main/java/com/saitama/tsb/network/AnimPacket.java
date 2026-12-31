package com.saitama.tsb.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/** Tells nearby clients to play a body animation on a player. */
public record AnimPacket(int entityId, String anim) {
    static void encode(AnimPacket m, FriendlyByteBuf b) { b.writeVarInt(m.entityId); b.writeUtf(m.anim, 64); }
    static AnimPacket decode(FriendlyByteBuf b) { return new AnimPacket(b.readVarInt(), b.readUtf(64)); }

    /** Animation for a non-player (boss). */
    public static void playEntity(net.minecraft.world.entity.Entity e, String anim) {
        SaitamaNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> e), new AnimPacket(e.getId(), anim));
    }

    public static void play(ServerPlayer p, String anim) {
        com.saitama.tsb.combat.DefenseManager.onAnimation(p, anim);
        SaitamaNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new AnimPacket(p.getId(), anim));
    }
}
