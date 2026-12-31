package com.saitama.tsb.network;

import com.saitama.tsb.SaitamaTSB;
import com.saitama.tsb.combat.DefenseManager;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public record AnimPacket(int entityId, String anim) implements CustomPacketPayload {
    public static final Type<AnimPacket> TYPE = new Type<>(SaitamaTSB.id("animation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AnimPacket> CODEC = StreamCodec.of(
            (b, v) -> { b.writeVarInt(v.entityId); b.writeUtf(v.anim, 64); },
            b -> new AnimPacket(b.readVarInt(), b.readUtf(64)));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    /** Animation for a non-player (boss), sent to all players tracking it. */
    public static void playEntity(Entity entity, String animation) {
        AnimPacket payload = new AnimPacket(entity.getId(), animation);
        for (ServerPlayer player : PlayerLookup.tracking(entity)) SaitamaNetwork.send(player, payload);
    }

    public static void play(ServerPlayer player, String animation) {
        DefenseManager.onAnimation(player, animation);
        AnimPacket payload = new AnimPacket(player.getId(), animation);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) SaitamaNetwork.send(watcher, payload);
        SaitamaNetwork.send(player, payload);
    }
}
