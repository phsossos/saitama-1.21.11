package com.saitama.tsb.network;

import com.saitama.tsb.ability.AbilityManager;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.awakening.SeriousModeManager;
import com.saitama.tsb.combat.CombatManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Fabric custom-payload networking. All gameplay requests are validated on the server. */
public final class SaitamaNetwork {
    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (ServerPlayNetworking.canSend(player, payload.type())) ServerPlayNetworking.send(player, payload);
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(SkillPackets.SkillRequestC2S.TYPE, SkillPackets.SkillRequestC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(SkillPackets.M1RequestC2S.TYPE, SkillPackets.M1RequestC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(SkillPackets.SeriousActivateC2S.TYPE, SkillPackets.SeriousActivateC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(SkillPackets.BlockC2S.TYPE, SkillPackets.BlockC2S.CODEC);
        PayloadTypeRegistry.playS2C().register(StateSyncPacket.TYPE, StateSyncPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(EffectPackets.EffectS2C.TYPE, EffectPackets.EffectS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(AnimPacket.TYPE, AnimPacket.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SkillPackets.SkillRequestC2S.TYPE, (payload, context) ->
                context.server().execute(() -> AbilityManager.useSlot(context.player(), payload.slot())));
        ServerPlayNetworking.registerGlobalReceiver(SkillPackets.M1RequestC2S.TYPE, (payload, context) ->
                context.server().execute(() -> CombatManager.handleM1(context.player())));
        ServerPlayNetworking.registerGlobalReceiver(SkillPackets.SeriousActivateC2S.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    if (!SeriousModeManager.activate(context.player())) AwakeningManager.sync(context.player());
                }));
        ServerPlayNetworking.registerGlobalReceiver(SkillPackets.BlockC2S.TYPE, (payload, context) ->
                context.server().execute(() -> com.saitama.tsb.combat.DefenseManager.setBlocking(context.player(), payload.down())));
    }

    private SaitamaNetwork() {}
}
