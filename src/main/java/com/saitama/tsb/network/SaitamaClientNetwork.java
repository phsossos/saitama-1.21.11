package com.saitama.tsb.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client-only networking adapter, isolated from dedicated-server class loading. */
public final class SaitamaClientNetwork {
    public static void sendToServer(CustomPacketPayload payload) {
        if (ClientPlayNetworking.canSend(payload.type())) ClientPlayNetworking.send(payload);
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(StateSyncPacket.TYPE, (payload, context) ->
                context.client().execute(() -> com.saitama.tsb.client.ClientPacketHandlers.state(payload)));
        ClientPlayNetworking.registerGlobalReceiver(AnimPacket.TYPE, (payload, context) ->
                context.client().execute(() -> com.saitama.tsb.client.ClientPacketHandlers.anim(payload)));
        ClientPlayNetworking.registerGlobalReceiver(EffectPackets.EffectS2C.TYPE, (payload, context) ->
                context.client().execute(() -> com.saitama.tsb.client.ClientPacketHandlers.effect(payload)));
    }

    private SaitamaClientNetwork() {}
}
