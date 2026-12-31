package com.saitama.tsb.network;

import com.saitama.tsb.SaitamaTSB;
import com.saitama.tsb.ability.AbilityManager;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.awakening.SeriousModeManager;
import com.saitama.tsb.client.ClientPacketHandlers;
import com.saitama.tsb.combat.CombatManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class SaitamaNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            SaitamaTSB.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void send(ServerPlayer p, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), message);
    }

    public static void registerCommon() {
        NetworkDirection toServer = NetworkDirection.PLAY_TO_SERVER, toClient = NetworkDirection.PLAY_TO_CLIENT;
        // The server validates everything (cooldown, state, spam) - the client only requests.
        CHANNEL.messageBuilder(SkillPackets.SkillRequestC2S.class, 0, toServer)
                .encoder(SkillPackets.SkillRequestC2S::encode).decoder(SkillPackets.SkillRequestC2S::decode)
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) AbilityManager.useSlot(p, m.slot());
                }).add();
        CHANNEL.messageBuilder(SkillPackets.M1RequestC2S.class, 1, toServer)
                .encoder(SkillPackets.M1RequestC2S::encode).decoder(SkillPackets.M1RequestC2S::decode)
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) CombatManager.handleM1(p);
                }).add();
        CHANNEL.messageBuilder(SkillPackets.SeriousActivateC2S.class, 2, toServer)
                .encoder(SkillPackets.SeriousActivateC2S::encode).decoder(SkillPackets.SeriousActivateC2S::decode)
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null && !SeriousModeManager.activate(p)) AwakeningManager.sync(p);
                }).add();
        CHANNEL.messageBuilder(SkillPackets.BlockC2S.class, 6, toServer)
                .encoder(SkillPackets.BlockC2S::encode).decoder(SkillPackets.BlockC2S::decode)
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) com.saitama.tsb.combat.DefenseManager.setBlocking(p, m.down());
                }).add();
        CHANNEL.messageBuilder(StateSyncPacket.class, 3, toClient)
                .encoder(StateSyncPacket::encode).decoder(StateSyncPacket::decode)
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.state(m))).add();
        CHANNEL.messageBuilder(EffectPackets.EffectS2C.class, 4, toClient)
                .encoder(EffectPackets.EffectS2C::encode).decoder(EffectPackets.EffectS2C::decode)
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.effect(m))).add();
        CHANNEL.messageBuilder(AnimPacket.class, 5, toClient)
                .encoder(AnimPacket::encode).decoder(AnimPacket::decode)
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.anim(m))).add();
    }
}
