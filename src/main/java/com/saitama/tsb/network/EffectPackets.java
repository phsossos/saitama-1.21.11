package com.saitama.tsb.network;

import com.saitama.tsb.SaitamaTSB;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class EffectPackets {
    public static final int SHAKE = 0, FLASH = 1, TITLE = 2;

    public record EffectS2C(int kind, float value, int ticks, String text) implements CustomPacketPayload {
        public static final Type<EffectS2C> TYPE = new Type<>(SaitamaTSB.id("effect"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EffectS2C> CODEC = StreamCodec.of(
                (b, v) -> { b.writeVarInt(v.kind); b.writeFloat(v.value); b.writeVarInt(v.ticks); b.writeUtf(v.text, 64); },
                b -> new EffectS2C(b.readVarInt(), b.readFloat(), b.readVarInt(), b.readUtf(64)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Camera shake for players within 64 blocks, with distance falloff. */
    public static void shakeNear(ServerLevel world, Vec3 pos, float intensity, int ticks) {
        for (ServerPlayer player : world.players()) {
            double distance = player.position().distanceTo(pos);
            if (distance > 64) continue;
            float falloff = (float) (1.0 - distance / 64.0);
            SaitamaNetwork.send(player, new EffectS2C(SHAKE, intensity * falloff, ticks, ""));
        }
    }

    public static void flash(ServerPlayer player, float alpha, int ticks) {
        SaitamaNetwork.send(player, new EffectS2C(FLASH, alpha, ticks, ""));
    }

    public static void title(ServerPlayer player, String text, boolean red) {
        SaitamaNetwork.send(player, new EffectS2C(TITLE, red ? 1f : 0f, 30, text));
    }

    private EffectPackets() {}
}
