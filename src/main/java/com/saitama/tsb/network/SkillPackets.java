package com.saitama.tsb.network;

import com.saitama.tsb.SaitamaTSB;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class SkillPackets {
    public record SkillRequestC2S(int slot) implements CustomPacketPayload {
        public static final Type<SkillRequestC2S> TYPE = new Type<>(SaitamaTSB.id("skill_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SkillRequestC2S> CODEC = StreamCodec.of(
                (buf, value) -> buf.writeVarInt(value.slot), buf -> new SkillRequestC2S(buf.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record M1RequestC2S() implements CustomPacketPayload {
        public static final Type<M1RequestC2S> TYPE = new Type<>(SaitamaTSB.id("m1_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, M1RequestC2S> CODEC = StreamCodec.unit(new M1RequestC2S());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record BlockC2S(boolean down) implements CustomPacketPayload {
        public static final Type<BlockC2S> TYPE = new Type<>(SaitamaTSB.id("block"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BlockC2S> CODEC = StreamCodec.of(
                (buf, value) -> buf.writeBoolean(value.down), buf -> new BlockC2S(buf.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SeriousActivateC2S() implements CustomPacketPayload {
        public static final Type<SeriousActivateC2S> TYPE = new Type<>(SaitamaTSB.id("serious_activate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SeriousActivateC2S> CODEC = StreamCodec.unit(new SeriousActivateC2S());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private SkillPackets() {}
}
