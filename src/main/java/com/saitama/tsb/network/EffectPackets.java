package com.saitama.tsb.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class EffectPackets {
    public static final int SHAKE = 0, FLASH = 1, TITLE = 2;

    public record EffectS2C(int kind, float value, int ticks, String text) {
        static void encode(EffectS2C v, FriendlyByteBuf b) {
            b.writeVarInt(v.kind); b.writeFloat(v.value); b.writeVarInt(v.ticks); b.writeUtf(v.text, 64);
        }
        static EffectS2C decode(FriendlyByteBuf b) {
            return new EffectS2C(b.readVarInt(), b.readFloat(), b.readVarInt(), b.readUtf(64));
        }
    }

    /** Camera shake for players within 64 blocks, with distance falloff. */
    public static void shakeNear(ServerLevel w, Vec3 pos, float intensity, int ticks) {
        for (ServerPlayer p : w.players()) {
            double d = p.position().distanceTo(pos);
            if (d > 64) continue;
            float f = (float) (1.0 - d / 64.0);
            SaitamaNetwork.send(p, new EffectS2C(SHAKE, intensity * f, ticks, ""));
        }
    }

    public static void flash(ServerPlayer p, float alpha, int ticks) {
        SaitamaNetwork.send(p, new EffectS2C(FLASH, alpha, ticks, ""));
    }

    public static void title(ServerPlayer p, String text, boolean red) {
        SaitamaNetwork.send(p, new EffectS2C(TITLE, red ? 1f : 0f, 30, text));
    }
}
