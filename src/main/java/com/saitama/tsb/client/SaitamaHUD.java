package com.saitama.tsb.client;

import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;

public final class SaitamaHUD {
    private static final String[] NORMAL_NAMES = {"Normal Punch", "Consecutive", "Shove", "Uppercut", "Time Chg."};
    private static final String[] SERIOUS_NAMES = {"Death Counter", "Table Flip", "Serious Punch", "Omni-Dir. Punch", "Time Chg."};
    private static final Item[] NORMAL_ICONS = {Items.PISTON, Items.BLAZE_ROD, Items.SHIELD, Items.FEATHER, Items.CLOCK};
    private static final String[] KJ_NAMES = {"Ravage", "Sweep", "Ruin", "Storm", "Time Chg."};
    private static final String[] KJ_SERIES = {"Stoic", "20-20-20", "Seasons", "Flex", "Time Chg."};
    private static final Item[] KJ_ICONS = {Items.IRON_AXE, Items.FEATHER, Items.ANVIL, Items.PHANTOM_MEMBRANE, Items.CLOCK};
    private static final Item[] KJ_SERIES_ICONS = {Items.FIRE_CHARGE, Items.GOLDEN_BOOTS, Items.CHERRY_SAPLING, Items.NETHER_STAR, Items.CLOCK};
    private static final Item[] SERIOUS_ICONS = {Items.TOTEM_OF_UNDYING, Items.CRAFTING_TABLE, Items.TNT, Items.NETHER_STAR, Items.CLOCK};

    private static final String[] TIDE_NAMES = {"Breaker", "Undertow", "Slip", "Surf", "Time Chg."};
    private static final String[] SPRING_NAMES = {"Leviathan", "Maelstrom", "100 Tides", "Abyss", "Time Chg."};
    private static final Item[] TIDE_ICONS = {Items.PRISMARINE_SHARD, Items.LEAD, Items.FEATHER, Items.HEART_OF_THE_SEA, Items.CLOCK};
    private static final Item[] SPRING_ICONS = {Items.TRIDENT, Items.NAUTILUS_SHELL, Items.PRISMARINE_CRYSTALS, Items.CONDUIT, Items.CLOCK};

    public static void render(GuiGraphics ctx, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        ScreenEffects.render(ctx, partial);
        if (CutsceneDirector.active()) {
            CutsceneDirector.render(ctx, partial);
            return;
        }
        if (!ClientState.hud || !SaitamaConfig.I.enableHud) return;
        int w = ctx.guiWidth(), h = ctx.guiHeight();
        boolean s = ClientState.serious;
        boolean tide = ClientState.tide;
        int accent = s ? (tide ? 0xFF35D8CC : 0xFFE02020) : 0xFFF0F0F0;
        var tr = mc.font;

        // Progression and Iron Heart display stays visible even with Saitama Mode disabled.
        int px = 8, py = 8, pw = 202;
        ctx.fill(px - 2, py - 2, px + pw + 2, py + 47, 0xB0000000);
        ctx.drawString(tr, Component.literal((tide ? "LAM TRI\u1ec0U  Lv." : ClientState.kj ? "KJ  Lv." : "SAITAMA  Lv.") + ClientState.level), px + 3, py + 2, 0xFFFFD86B);
        String killsText = "KOs " + ClientState.kills;
        ctx.drawString(tr, Component.literal(killsText), px + pw - tr.width(killsText) - 3, py + 2, 0xFFE0E0E0);
        int xpBarY = py + 16;
        ctx.fill(px + 3, xpBarY, px + pw - 3, xpBarY + 7, 0xFF303030);
        float xpRatio = ClientState.xpRequired <= 0 ? 1f : Math.min(1f, ClientState.xp / (float) ClientState.xpRequired);
        ctx.fill(px + 3, xpBarY, px + 3 + (int) ((pw - 6) * xpRatio), xpBarY + 7, 0xFFE8B84B);
        String xpText = ClientState.xpRequired <= 0 ? "MAX LEVEL" : ClientState.xp + " / " + ClientState.xpRequired + " XP";
        ctx.drawCenteredString(tr, Component.literal(xpText), px + pw / 2, py + 23, 0xFFD8D8D8);
        ctx.renderItem(new ItemStack(Items.IRON_INGOT), px + 4, py + 32);
        ctx.drawString(tr, Component.literal("IRON HEARTS: " + ClientState.ironHearts + "  |  DEF " + Math.round(com.saitama.tsb.progression.SaitamaProgression.levelDefense(ClientState.level) * 100) + "%"),
                px + 23, py + 36, 0xFFE0E8F0);

        if (!ClientState.enabled) return;

        if (s) { // subtle red frame so Serious Mode is obvious without covering the screen
            int c = 0x30FF0000;
            ctx.fill(0, 0, w, 3, c); ctx.fill(0, h - 3, w, h, c); ctx.fill(0, 0, 3, h, c); ctx.fill(w - 3, 0, w, h, c);
        }
        // Awakening bar (top centre)
        int bw = 200, bx = w / 2 - bw / 2, by = 8;
        boolean timed = ClientState.kj || tide;
        float ratio = s ? (timed ? Math.min(1f, ClientState.awakening / (float) ClientState.required) : 1f) : Math.min(1f, ClientState.awakening / (float) ClientState.required);
        ctx.fill(bx - 1, by - 1, bx + bw + 1, by + 9, 0xFF000000);
        ctx.fill(bx, by, bx + bw, by + 8, 0xFF303030);
        boolean full = ratio >= 1f;
        int fill = s ? (tide ? 0xFF35D8CC : 0xFFE02020) : (full ? ((mc.level != null && (mc.level.getGameTime() / 4) % 2 == 0) ? 0xFFFFFFFF : 0xFFFFC0C0) : 0xFFD8D8D8);
        ctx.fill(bx, by, bx + (int) (bw * ratio), by + 8, fill);
        String mode = tide ? "SPRINGTIDE" : ClientState.kj ? "20 SERIES" : "SERIOUS MODE";
        String label = s ? (timed ? mode + "  " + ClientState.awakening / 60 + ":" + String.format("%02d", ClientState.awakening % 60) : mode) : (full ? mode + " READY! [" + SaitamaKeyBindings.SERIOUS.getTranslatedKeyMessage().getString() + "]"
                : "AWAKENING " + ClientState.awakening + " / " + ClientState.required + " (" + (int) (ratio * 100) + "%)");
        ctx.drawCenteredString(tr, Component.literal(label), w / 2, by + 11, accent);

        if (s && ClientState.kj)
            ctx.drawCenteredString(tr, Component.literal("FLEX WORKS  " + Math.min(ClientState.seriesDamage, SaitamaConfig.I.kjFlexDamageRequired)
                    + " / " + SaitamaConfig.I.kjFlexDamageRequired), w / 2, by + 22, 0xFFFFD86B);
        // Skill slots (bottom right)
        String[] names = tide ? (s ? SPRING_NAMES : TIDE_NAMES) : ClientState.kj ? (s ? KJ_SERIES : KJ_NAMES) : (s ? SERIOUS_NAMES : NORMAL_NAMES);
        Item[] icons = tide ? (s ? SPRING_ICONS : TIDE_ICONS) : ClientState.kj ? (s ? KJ_SERIES_ICONS : KJ_ICONS) : (s ? SERIOUS_ICONS : NORMAL_ICONS);
        int sw = 52, gap = 4, x0 = w - (sw + gap) * 5 - 6, y0 = h - 100;
        for (int i = 0; i < 5; i++) {
            int x = x0 + i * (sw + gap);
            ctx.fill(x - 1, y0 - 1, x + sw + 1, y0 + 44, 0xFF000000);
            ctx.fill(x, y0, x + sw, y0 + 43, s ? 0xC0301010 : 0xC0202020);
            ctx.renderItem(new ItemStack(icons[i]), x + sw / 2 - 8, y0 + 3);
            ctx.pose().pushPose();
            ctx.pose().translate(0, 0, 250);          // text and shading above the item icon
            ctx.drawCenteredString(tr, Component.literal("[" + (i < 4 ? SaitamaKeyBindings.SKILLS[i] : SaitamaKeyBindings.TIME).getTranslatedKeyMessage().getString() + "]"), x + sw / 2, y0 + 21, accent);
            ctx.drawCenteredString(tr, Component.literal(names[i].length() > 9 ? names[i].substring(0, 9) : names[i]), x + sw / 2, y0 + 31, 0xFFB0B0B0);
            int cd = ClientState.cd[i];
            if (i == 4 && ClientState.level < SaitamaConfig.I.timeChangerUnlockLevel) {
                ctx.fill(x, y0, x + sw, y0 + 43, 0xC0000000);
                ctx.drawCenteredString(tr, Component.literal("Lv." + SaitamaConfig.I.timeChangerUnlockLevel), x + sw / 2, y0 + 12, 0xFFFFD86B);
            } else if (i < 4 && (ClientState.locked & (1 << i)) != 0) {
                ctx.fill(x, y0, x + sw, y0 + 43, 0xC0000000);
                ctx.drawCenteredString(tr, Component.literal(i == 3 && ClientState.seriesDamage < SaitamaConfig.I.kjFlexDamageRequired ? "LOCKED" : "USED"), x + sw / 2, y0 + 12, 0xFFFF5555);
            } else if (cd > 0) {
                int hgt = (int) (43f * cd / ClientState.cdTotal[i]);
                ctx.fill(x, y0, x + sw, y0 + hgt, 0xA0000000);
                ctx.drawCenteredString(tr, Component.literal(String.format("%.1f", cd / 20f)), x + sw / 2, y0 + 12, 0xFFFF5555);
            } else {
                ctx.fill(x, y0 + 41, x + sw, y0 + 43, 0xFF55FF55);   // ready indicator
            }
            ctx.pose().popPose();
        }
    }
}
