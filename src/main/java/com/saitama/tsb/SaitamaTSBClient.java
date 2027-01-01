package com.saitama.tsb;

import com.saitama.tsb.client.*;
import com.saitama.tsb.network.SaitamaNetwork;
import com.saitama.tsb.network.SkillPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SaitamaTSB.MOD_ID, value = Dist.CLIENT)
public final class SaitamaTSBClient {
    private static boolean lastAttackDown, lastBlockDown;

    @Mod.EventBusSubscriber(modid = SaitamaTSB.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) { SaitamaKeyBindings.register(e); }

        @SubscribeEvent
        public static void renderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(com.saitama.tsb.entity.ModEntities.LAM_TRIEU.get(), TideRenderer::new);
            e.registerEntityRenderer(com.saitama.tsb.entity.ModEntities.KJ_BOSS.get(), KjBossRenderer::new);
        }

        @SubscribeEvent
        public static void layers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions e) {
            e.registerLayerDefinition(TideLayer.PARTS, TideModel::create);
        }

        /** Lam Trieu's hair and gear on players who play that character (both skin shapes). */
        @SubscribeEvent
        public static void playerLayers(net.minecraftforge.client.event.EntityRenderersEvent.AddLayers e) {
            for (String skin : e.getSkins()) {
                net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = e.getSkin(skin);
                if (renderer != null)
                    renderer.addLayer(new TideLayer<net.minecraft.client.player.AbstractClientPlayer>(renderer,
                            e.getEntityModels().bakeLayer(TideLayer.PARTS), p -> SaitamaAnimations.tideLook(p.getId())));
            }
        }

        @SubscribeEvent
        public static void particles(net.minecraftforge.client.event.RegisterParticleProvidersEvent e) { TideParticles.register(e); }
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post e) {
        SaitamaHUD.render(e.getGuiGraphics(), e.getPartialTick());
        ChargedJump.render(e.getGuiGraphics());
        UltTitle.render(e.getGuiGraphics(), e.getPartialTick());
    }

    @SubscribeEvent
    public static void domain(net.minecraftforge.client.event.RenderLevelStageEvent e) { DomainRenderer.render(e); }

    @SubscribeEvent
    public static void chargeJump(net.minecraftforge.client.event.MovementInputUpdateEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && e.getEntity() == mc.player) ChargedJump.input(mc.player, e.getInput());
    }

    @SubscribeEvent
    public static void jumped(net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent e) { ChargedJump.boost(e.getEntity()); }

    /** A thousand levels means hundreds of hearts: above 200 HP, one bar with numbers replaces them. */
    @SubscribeEvent
    public static void compactHealth(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (!net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.PLAYER_HEALTH.id().equals(e.getOverlay().id())
                || mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer() || mc.player.getMaxHealth() <= 200
                || mc.options.hideGui || CutsceneDirector.active()
                || !(mc.gui instanceof net.minecraftforge.client.gui.overlay.ForgeGui gui)) return;
        e.setCanceled(true);
        var ctx = e.getGuiGraphics();
        int x = ctx.guiWidth() / 2 - 91, y = ctx.guiHeight() - gui.leftHeight;
        float health = mc.player.getHealth(), max = mc.player.getMaxHealth();
        ctx.fill(x, y, x + 81, y + 9, 0xFF2A0A0A);
        ctx.fill(x, y, x + Math.round(81 * Math.min(1f, health / max)), y + 9, 0xFFC8262B);
        int extra = (int) Math.ceil(mc.player.getAbsorptionAmount());
        ctx.drawCenteredString(mc.font, (int) Math.ceil(health) + "/" + (int) max + (extra > 0 ? " +" + extra : ""), x + 40, y + 1, 0xFFFFFFFF);
        gui.leftHeight += 11;
    }

    /** Hide the normal HUD while a cutscene plays. */
    @SubscribeEvent
    public static void hideOverlays(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e) {
        if (CutsceneDirector.active()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void zoom(ViewportEvent.ComputeFov e) {
        if (CutsceneDirector.active()) e.setFOV(e.getFOV() * CutsceneDirector.fov());
    }

    private static boolean bodyPushed;

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void bodyPre(net.minecraftforge.client.event.RenderPlayerEvent.Pre e) {
        bodyPushed = SaitamaAnimations.transformBody(e.getPoseStack(), e.getEntity(), e.getPartialTick());
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void bodyPost(net.minecraftforge.client.event.RenderPlayerEvent.Post e) {
        if (bodyPushed) e.getPoseStack().popPose();
        bodyPushed = false;
    }

    /** Camera shake offsets only the rendered camera, never the player's real aim. */
    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        if (CutsceneDirector.active()) e.setRoll(e.getRoll() + CutsceneDirector.roll());
        if (!CameraShake.isActive()) return;
        e.setYaw(e.getYaw() + CameraShake.yaw());
        e.setPitch(e.getPitch() + CameraShake.pitch());
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientState.reset();
        CutsceneDirector.stop();
        SaitamaAnimations.reset();
        ChargedJump.reset();
        UltTitle.reset();
        DomainRenderer.reset();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        ClientState.tick(); CameraShake.tick(); ScreenEffects.tick(); SaitamaAnimations.tick(); CutsceneDirector.tick(); UltTitle.tick(); DomainRenderer.tick();
        if (mc.player == null) return;
        boolean active = mc.screen == null && ClientState.enabled;
        // Keys are read from the registered KeyMapping objects: nothing is hardcoded.
        while (SaitamaKeyBindings.HUD.consumeClick()) ClientState.hud = !ClientState.hud;
        while (SaitamaKeyBindings.SERIOUS.consumeClick())
            if (active) SaitamaNetwork.CHANNEL.sendToServer(new SkillPackets.SeriousActivateC2S());
        for (int i = 0; i < 4; i++)
            while (SaitamaKeyBindings.SKILLS[i].consumeClick())
                if (active) SaitamaNetwork.CHANNEL.sendToServer(new SkillPackets.SkillRequestC2S(i));
        while (SaitamaKeyBindings.TIME.consumeClick())
            if (active) SaitamaNetwork.CHANNEL.sendToServer(new SkillPackets.SkillRequestC2S(4));
        // Block: hold the key; press and release are sent to the server, which validates them
        boolean blockDown = active && ClientState.kj && SaitamaKeyBindings.BLOCK.isDown();
        if (blockDown != lastBlockDown) SaitamaNetwork.CHANNEL.sendToServer(new SkillPackets.BlockC2S(blockDown));
        lastBlockDown = blockDown;
        // M1: rising edge of the attack key, unless the player is mining a block in reach
        boolean down = mc.options.keyAttack.isDown();
        if (down && !lastAttackDown && active) {
            boolean lookingAtBlock = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
            if (!lookingAtBlock || !mc.player.onGround())
                SaitamaNetwork.CHANNEL.sendToServer(new SkillPackets.M1RequestC2S());
        }
        lastAttackDown = down;
    }
}
