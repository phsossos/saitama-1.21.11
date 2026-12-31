package com.saitama.tsb.network;

import net.minecraft.network.FriendlyByteBuf;

public final class SkillPackets {
    public record SkillRequestC2S(int slot) {
        static void encode(SkillRequestC2S m, FriendlyByteBuf b) { b.writeVarInt(m.slot); }
        static SkillRequestC2S decode(FriendlyByteBuf b) { return new SkillRequestC2S(b.readVarInt()); }
    }
    public record M1RequestC2S() {
        static void encode(M1RequestC2S m, FriendlyByteBuf b) {}
        static M1RequestC2S decode(FriendlyByteBuf b) { return new M1RequestC2S(); }
    }
    public record BlockC2S(boolean down) {
        static void encode(BlockC2S m, FriendlyByteBuf b) { b.writeBoolean(m.down); }
        static BlockC2S decode(FriendlyByteBuf b) { return new BlockC2S(b.readBoolean()); }
    }
    public record SeriousActivateC2S() {
        static void encode(SeriousActivateC2S m, FriendlyByteBuf b) {}
        static SeriousActivateC2S decode(FriendlyByteBuf b) { return new SeriousActivateC2S(); }
    }
}
