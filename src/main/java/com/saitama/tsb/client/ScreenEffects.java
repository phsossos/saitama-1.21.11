package com.saitama.tsb.client;

import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ScreenEffects {
    private static float flashAlpha; private static int flashTicks, flashTotal = 1;
    private static String title = ""; private static int titleTicks, titleTotal = 1; private static boolean titleRed;

    public static void flash(float a, int t) {
        if (!SaitamaConfig.I.enableCameraEffects) return;
        flashAlpha = a; flashTicks = t; flashTotal = Math.max(1, t);
    }
    public static void title(String s, boolean red, int t) {
        if (UltTitle.replaces(s)) { titleTicks = 0; return; }      // Saitama and KJ ultimates have their own reveals
        title = s; titleRed = red; titleTicks = t; titleTotal = Math.max(1, t);
    }
    public static void tick() { if (flashTicks > 0) flashTicks--; if (titleTicks > 0) titleTicks--; }

    public static void render(GuiGraphics ctx, float partial) {
        Minecraft mc = Minecraft.getInstance();
        int w = ctx.guiWidth(), h = ctx.guiHeight();
        if (flashTicks > 0) {
            int a = (int) (255 * flashAlpha * (flashTicks / (float) flashTotal));
            if (a > 3) ctx.fill(0, 0, w, h, (Math.min(255, a) << 24) | 0xFFFFFF);
        }
        if (titleTicks > 0 && !title.isEmpty()) {
            float f = titleTicks / (float) titleTotal;               // fades out
            int a = (int) (255 * Math.min(1f, f * 2f));
            if (a > 4) {
                float scale = 2.2f + (1f - f) * 0.4f;
                ctx.pose().pushPose();
                ctx.pose().translate(w / 2f, h * 0.28f, 0);
                ctx.pose().scale(scale, scale, 1f);
                int rgb = titleRed ? 0xFF3030 : 0xFFFFFF;
                ctx.drawCenteredString(mc.font, Component.literal(title), 0, 0, (a << 24) | rgb);
                ctx.pose().popPose();
            }
        }
    }
}
