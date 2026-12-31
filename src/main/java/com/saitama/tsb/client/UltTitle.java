package com.saitama.tsb.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.saitama.tsb.combat.Timing;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.Set;

/**
 * Animated name reveals for the ultimates of Saitama and KJ. Every one moves in its own way.
 * Lam Trieu keeps the plain title and card.
 */
public final class UltTitle {
    /** animation id -> tick on the cutscene clock (before Timing) at which the name appears. */
    private static final Map<String, Integer> REVEAL = Map.of("counter_strike", 0, "table_flip", 27, "serious_punch", 27,
            "omni_directional_punch", 73, "stoic_bomb", 46, "five_seasons", 80, "flex_works", 130);
    private static final Map<String, Integer> LENGTH = Map.ofEntries(
            Map.entry("counter_armed", 26), Map.entry("counter_strike", 40), Map.entry("table_flip", 44),
            Map.entry("serious_punch", 42), Map.entry("omni_directional_punch", 44), Map.entry("serious_mode", 38),
            Map.entry("stoic_bomb", 46), Map.entry("stamp1", 16), Map.entry("stamp2", 40), Map.entry("dropkick", 36),
            Map.entry("five_seasons", 54), Map.entry("flex_works", 58), Map.entry("kj_awaken", 44));
    /** Server titles that an animated reveal stands in for. */
    private static final Set<String> REPLACED = Set.of("TABLE FLIP!", "SERIOUS PUNCH!", "OMNI-DIRECTIONAL PUNCH!",
            "STOIC BOMB!", "20-20-20 DROPKICK!", "FIVE SEASONS!", "UNLIMITED FLEX WORKS!");

    private static String style;
    private static int age, length;

    private UltTitle() {}

    /** The local player started a body animation. */
    public static void animation(String anim) {
        Integer at = REVEAL.get(anim);
        if (at != null) start(anim, Math.round(at * Timing.of(anim)));
    }

    /** Called for every server title; true means an animated reveal takes its place. */
    public static boolean replaces(String title) {
        switch (title) {
            case "SERIOUS MODE" -> start("serious_mode", 0);
            case "20 SERIES" -> start("kj_awaken", 0);
            case "DEATH COUNTER!" -> start("counter_armed", 0);
            case "20" -> start("stamp1", 0);
            case "20-20" -> start("stamp2", 0);
            case "20-20-20!" -> start("dropkick", 0);
            default -> { return REPLACED.contains(title); }
        }
        return true;
    }

    private static void start(String id, int delay) {
        style = id;
        age = -delay;
        length = LENGTH.get(id);
    }

    public static void tick() {
        if (style != null && ++age >= length) style = null;
    }

    public static void reset() { style = null; }

    public static void render(GuiGraphics g, float partial) {
        if (style == null || age < 0 || Minecraft.getInstance().options.hideGui) return;
        float t = age + partial;
        float fade = clamp((length - t) / 7f);
        int w = g.guiWidth(), h = g.guiHeight();
        float cx = w / 2f, cy = h * 0.4f;
        switch (style) {
            case "counter_armed" -> counterArmed(g, t, fade, cx, h * 0.24f);
            case "counter_strike" -> counter(g, t, fade, w, h, cx, cy);
            case "table_flip" -> tableFlip(g, t, fade, w, h, cx, cy);
            case "serious_punch" -> seriousPunch(g, t, fade, w, h, cx, cy);
            case "omni_directional_punch" -> omni(g, t, fade, w, cx, cy);
            case "serious_mode" -> seriousMode(g, t, fade, w, h, cx, cy);
            case "stoic_bomb" -> stoicBomb(g, t, fade, w, h, cx, cy);
            case "stamp1", "stamp2", "dropkick" -> dropkick(g, style, t, fade, w, cx, cy);
            case "five_seasons" -> fiveSeasons(g, t, fade, w, h, cx, cy);
            case "flex_works" -> flexWorks(g, t, fade, w, h, cx, cy);
            case "kj_awaken" -> series(g, t, fade, w, h, cx, cy);
            default -> {}
        }
    }

    // ---------------- Saitama ----------------

    /** Stance armed: a small clock ring around the name. */
    private static void counterArmed(GuiGraphics g, float t, float fade, float cx, float cy) {
        for (int i = 0; i < 12; i++) {
            if (i < t / 2.2f) continue;
            float a = i * 30 - 90;
            bar(g, cx + Mth.cos(rad(a)) * 58, cy + Mth.sin(rad(a)) * 17, a, 9, 2, argb(0xFF4040, fade));
        }
        text(g, "DEATH COUNTER", cx, cy, 1.8f * outBack(clamp(t / 5)), 0xFF6060, 0x140000, fade);
    }

    /** A countdown, then the name is cut in two. */
    private static void counter(GuiGraphics g, float t, float fade, int w, int h, float cx, float cy) {
        if (t < 11) {
            int n = Math.max(0, 9 - (int) t);
            for (int i = 0; i < 24; i++) {
                if (i < t * 2.4f) continue;
                float a = i * 15 - 90;
                bar(g, cx + Mth.cos(rad(a)) * 44, cy + Mth.sin(rad(a)) * 44, a, 11, 3, argb(0xE01818, 1));
            }
            float pop = 1.35f - 0.35f * clamp(t % 1f * 3);
            text(g, String.valueOf(n), cx + Mth.sin(t * 9) * 2, cy, 6 * pop, 0xFF2A2A, 0x000000, 1);
            return;
        }
        float u = t - 11;
        String name = "DEATH COUNTER";
        float size = fit(name, w, 3.8f) * (1.7f - 0.7f * outBack(clamp(u / 4)));
        float split = outCubic(clamp((u - 8) / 4)) * 8;
        g.fill(0, (int) (cy - 30), w, (int) (cy + 30), argb(0x100000, 0.55f * fade));
        if (split <= 0) {
            text(g, name, cx, cy, size, 0xFFFFFF, 0xB00000, fade);
        } else {
            g.enableScissor(0, 0, w, (int) cy);
            text(g, name, cx - split, cy - split * 0.35f, size, 0xFFFFFF, 0xB00000, fade);
            g.disableScissor();
            g.enableScissor(0, (int) cy, w, h);
            text(g, name, cx + split, cy + split * 0.35f, size, 0xFFFFFF, 0xB00000, fade);
            g.disableScissor();
        }
        float cut = outCubic(clamp((u - 4) / 4));
        if (cut > 0) {
            float len = w * 0.84f * cut;
            bar(g, w * 0.08f, cy + 24, -6.5f, len, 7, argb(0xFF0000, 0.35f * fade));
            bar(g, w * 0.08f, cy + 24, -6.5f, len, 2, argb(0xFFFFFF, fade));
        }
    }

    /** A plank flips up and the letters are thrown onto it, tumbling. */
    private static void tableFlip(GuiGraphics g, float t, float fade, int w, int h, float cx, float cy) {
        String name = "TABLE FLIP";
        float size = fit(name, w * 0.85f, 4.4f);
        float k = clamp(t / 13);
        float flip = Math.abs(Mth.cos((1 - outBack(k)) * Mth.PI));
        float half = width(name) * size / 2 + 16;
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(cx, cy + (1 - outCubic(k)) * 50, 0);
        p.scale(1, Math.max(0.06f, flip), 1);
        g.fill((int) -half, -26, (int) half, 26, argb(0x3A2210, fade));
        g.fill((int) -half + 3, -23, (int) half - 3, 23, argb(0x9A6A36, fade));
        for (int y = -11; y <= 11; y += 22) g.fill((int) -half + 3, y, (int) half - 3, y + 1, argb(0x5A3A1A, fade));
        p.popPose();

        float x = cx - width(name) * size / 2;
        for (int i = 0; i < name.length(); i++) {
            String ch = name.substring(i, i + 1);
            float cw = width(ch) * size;
            float lt = clamp((t - 4 - i * 1.2f) / 10);
            if (lt > 0) {
                float y = cy + (1 - outCubic(lt)) * h * 0.55f - Mth.sin(lt * Mth.PI) * 42;
                float turn = Math.max(0.1f, Math.abs(Mth.cos((1 - lt) * 3 * Mth.PI)));
                p.pushPose();
                p.translate(x + cw / 2, y, 0);
                p.mulPose(Axis.ZP.rotationDegrees((1 - lt) * (i % 2 == 0 ? -80 : 80)));
                p.scale(size, size * turn, 1);
                raw(g, ch, -width(ch) / 2, -4, 0xFFF0C8, 0x2A1404, fade);
                p.popPose();
            }
            x += cw;
        }
        float d = t - 7;
        if (d > 0)
            for (int i = 0; i < 28; i++) {
                float vx = (rnd(i, 1) - 0.5f) * 13, vy = -3 - rnd(i, 2) * 6;
                square(g, cx + vx * d + (rnd(i, 3) - 0.5f) * half, cy + 20 + vy * d + 0.32f * d * d,
                        2 + rnd(i, 4) * 5, d * 20 * (rnd(i, 5) - 0.5f), argb(i % 2 == 0 ? 0x8A5A2A : 0xC89050, fade));
            }
    }

    /** The name slams in from huge, cracks the screen, then comes apart in slices. */
    private static void seriousPunch(GuiGraphics g, float t, float fade, int w, int h, float cx, float cy) {
        String name = "SERIOUS PUNCH";
        if (t < 4) g.fill(0, 0, w, h, argb(0xFFFFFF, 0.85f * (1 - t / 4)));
        float crack = outCubic(clamp((t - 4) / 5));
        if (crack > 0)
            for (int i = 0; i < 15; i++) {
                float a = i * 24 + rnd(i, 1) * 18, x = cx + Mth.cos(rad(a)) * 16, y = cy + Mth.sin(rad(a)) * 10;
                for (int s = 0; s < 3; s++) {
                    a += (rnd(i, s + 2) - 0.5f) * 60;
                    float len = (26 + rnd(i, s + 7) * 46) * crack;
                    bar(g, x, y, a, len, 3 - s, argb(0xFFFFFF, 0.9f * fade * clamp((30 - t) / 10)));
                    x += Mth.cos(rad(a)) * len;
                    y += Mth.sin(rad(a)) * len;
                }
            }
        for (int j = 0; j < 2; j++) {
            float e = clamp((t - 4 - j * 4) / 12);
            if (e > 0 && e < 1) ring(g, cx, cy, 24 + e * w * 0.42f, 7 * (1 - e) + 1, 4, 45 + e * 40, argb(0xFF3A2A, 1 - e));
        }
        float size = fit(name, w, 4.6f) * (1 + (1 - outCubic(clamp(t / 5))) * 3);
        float shake = t > 5 ? Math.max(0, 1 - (t - 5) / 14) * 5 : 0;
        float x = cx + Mth.sin(t * 9.1f) * shake, y = cy + Mth.cos(t * 7.7f) * shake;
        float apart = Math.max(0, t - (length - 11));
        if (apart <= 0) {
            text(g, name, x, y, size, 0xFFFFFF, 0xE01818, 1);
        } else {
            float band = size * 11 / 5;
            for (int i = 0; i < 5; i++) {
                int top = (int) (y - size * 5.5f + i * band);
                g.enableScissor(0, top, w, (int) (top + band));
                text(g, name, x + (i % 2 == 0 ? 1 : -1) * apart * apart * 1.4f, y, size, 0xFFFFFF, 0xE01818, fade);
                g.disableScissor();
            }
        }
        float line = outCubic(clamp((t - 7) / 6)) * width(name) * fit(name, w, 4.6f) / 2;
        g.fill((int) (cx - line), (int) (cy + 26), (int) (cx + line), (int) (cy + 29), argb(0xE01818, fade));
    }

    /** Letters arrive from every direction with afterimages, and leave the same way. */
    private static void omni(GuiGraphics g, float t, float fade, int w, float cx, float cy) {
        String[] lines = {"OMNI-DIRECTIONAL", "PUNCH"};
        float burst = clamp((t - 17) / 4) * fade;
        if (burst > 0)
            for (int i = 0; i < 30; i++) {
                float a = i * 12, r = 100 + (t * 11 + i * 37) % 80;
                bar(g, cx + Mth.cos(rad(a)) * r, cy + Mth.sin(rad(a)) * r * 0.55f, a, 26, 1.6f, argb(0xFFD860, 0.7f * burst));
            }
        int n = 0;
        for (int line = 0; line < 2; line++) {
            float size = fit(lines[line], w * 0.9f, line == 0 ? 2.8f : 5.4f);
            float y = cy + (line == 0 ? -18 : 22);
            float x = cx - width(lines[line]) * size / 2;
            for (int i = 0; i < lines[line].length(); i++, n++) {
                String ch = lines[line].substring(i, i + 1);
                float cw = width(ch) * size, lt = clamp((t - n * 0.5f) / 7);
                float exit = clamp((t - (length - 9)) / 9);
                float a = n * 137.5f;
                for (int ghost = 3; ghost >= 0; ghost--) {
                    float lg = clamp(lt - ghost * 0.13f);
                    if (lg <= 0 || ghost > 0 && lt >= 1 && exit <= 0) continue;
                    float far = (1 - outCubic(lg)) * w * 0.6f + Math.max(0, exit - ghost * 0.12f) * w * 0.6f;
                    text(g, ch, x + cw / 2 + Mth.cos(rad(a)) * far, y + Mth.sin(rad(a)) * far, size,
                            0xFFFFFF, 0xC08000, ghost == 0 ? 1 - exit * 0.4f : 0.3f / ghost * (1 - exit));
                }
                x += cw;
            }
        }
    }

    /** The screen narrows to a slit and the words open out of a single red line. */
    private static void seriousMode(GuiGraphics g, float t, float fade, int w, int h, float cx, float cy) {
        String name = "SERIOUS MODE";
        float close = outCubic(clamp(t / 8)) * fade;
        float slit = 30 + (1 - close) * h;
        g.fill(0, 0, w, (int) (cy - slit), argb(0x000000, 0.72f * close));
        g.fill(0, (int) (cy + slit), w, h, argb(0x000000, 0.72f * close));
        float draw = outCubic(clamp((t - 5) / 6)), open = clamp((t - 11) / 7);
        float len = w * draw / 2;
        for (int side = -1; side <= 1; side += 2) {
            float y = cy + side * 30 * outCubic(open);
            g.fill((int) (cx - len), (int) y - 1, (int) (cx + len), (int) y + 1, argb(0xFF2020, fade));
        }
        if (open <= 0) return;
        float size = fit(name, w * 0.68f, 4.2f), gap = 1 + clamp((t - 11) / 27) * 6;
        float x = cx - (width(name) * size + gap * (name.length() - 1)) / 2;
        PoseStack p = g.pose();
        for (int i = 0; i < name.length(); i++) {
            String ch = name.substring(i, i + 1);
            float cw = width(ch) * size;
            boolean flicker = (int) t % 9 == i % 9 && t > 18;
            p.pushPose();
            p.translate(x + cw / 2, cy, 0);
            p.scale(size, size * Math.max(0.05f, outBack(open)), 1);
            raw(g, ch, -width(ch) / 2, -4, flicker ? 0xFF4040 : 0xFFFFFF, 0x7A0000, fade);
            p.popPose();
            x += cw + gap;
        }
    }

    // ---------------- KJ ----------------

    /** The words collapse into a point, which detonates. */
    private static void stoicBomb(GuiGraphics g, float t, float fade, int w, int h, float cx, float cy) {
        String name = "STOIC BOMB";
        if (t < 13) {
            float k = clamp(t / 13), size = fit(name, w, 3.2f);
            float x = cx - width(name) * size / 2;
            for (int i = 0; i < name.length(); i++) {
                String ch = name.substring(i, i + 1);
                float cw = width(ch) * size, off = x + cw / 2 - cx;
                text(g, ch, cx + off * (1 - k * k) * (2.2f - 1.2f * clamp(t / 5)), cy, size * (1 - 0.8f * k), 0xFFD0A0, 0x200800, clamp(t / 3));
                x += cw;
            }
        }
        if (t >= 9 && t < 19) {                                           // the charge
            float r = 4 + clamp((t - 9) / 8) * 12 + Mth.sin(t * 4) * 2;
            disc(g, cx, cy, r + 3, argb(0x1A0800, 0.9f));
            disc(g, cx, cy, r, argb(0xFF7A10, 1));
            disc(g, cx, cy, r * 0.5f, argb(0xFFF0B0, 1));
        }
        if (t < 18) return;
        float u = t - 18;
        if (u < 5) g.fill(0, 0, w, h, argb(0xFF9020, 0.55f * (1 - u / 5)));
        float reach = outCubic(clamp(u / 4));
        for (int i = 0; i < 22; i++) {
            float a = i * (360f / 22) + rnd(i, 1) * 8;
            bar(g, cx, cy, a, (70 + rnd(i, 2) * 110) * reach, i % 2 == 0 ? 7 : 3, argb(i % 2 == 0 ? 0x1A0800 : 0xFF8A10, 0.85f * fade));
        }
        for (int i = 0; i < 40; i++) {
            float a = rnd(i, 3) * 360, v = 4 + rnd(i, 4) * 9;
            square(g, cx + Mth.cos(rad(a)) * v * u, cy + Mth.sin(rad(a)) * v * u * 0.6f + 0.22f * u * u,
                    2 + rnd(i, 5) * 4, u * 30, argb(i % 3 == 0 ? 0xFFE060 : 0xFF6A10, fade));
        }
        float shake = Math.max(0, 1 - u / 12) * 6;
        text(g, name, cx + Mth.sin(t * 11) * shake, cy + Mth.cos(t * 13) * shake,
                fit(name, w, 5.2f) * (0.2f + 0.8f * outBack(clamp(u / 6))), 0xFFB428, 0x180600, fade);
    }

    /** Three "20" stamps in time with the kicks, then DROPKICK rides in. */
    private static void dropkick(GuiGraphics g, String which, float t, float fade, int w, float cx, float cy) {
        float side = Math.min(110, w * 0.26f);
        if (which.equals("stamp1")) {
            stamp(g, cx - side, cy, 4.6f, -11, t, fade);
        } else if (which.equals("stamp2")) {
            stamp(g, cx - side, cy, 4.6f, -11, 9, fade);
            stamp(g, cx, cy, 4.6f, 7, t, fade);
        } else {
            float move = outCubic(clamp((t - 7) / 6));
            float size = Mth.lerp(move, 4.6f, 2.3f), gap = Mth.lerp(move, side, side * 0.56f), y = cy - 34 * move;
            stamp(g, cx - gap, y, size, -11 * (1 - move), 9, fade);
            stamp(g, cx, y, size, 7 * (1 - move), 9, fade);
            stamp(g, cx + gap, y, size, -5 * (1 - move), t, fade);
            float ride = outBack(clamp((t - 8) / 7));
            if (t < 8) return;
            float x = cx + (1 - ride) * w * 0.8f, ky = cy + 14;
            PoseStack p = g.pose();
            p.pushPose();
            p.translate(x, ky, 0);
            p.mulPose(Axis.ZP.rotationDegrees(-6));
            float half = width("DROPKICK") * fit("DROPKICK", w * 0.8f, 5.6f) / 2;
            g.fill((int) -half - 18, -24, (int) half + 18, 24, argb(0xC01010, 0.9f * fade));
            g.fill((int) -half - 18, -28, (int) half + 18, -26, argb(0xFFFFFF, fade));
            g.fill((int) -half - 18, 26, (int) half + 18, 28, argb(0xFFFFFF, fade));
            for (int i = 0; i < 11; i++) {                                // speed lines behind
                float lx = half + 24 + (t * 17 + i * 53) % 120;
                g.fill((int) lx, -30 + i * 6, (int) (lx + 30 + rnd(i, 1) * 50), -29 + i * 6, argb(0xFFFFFF, 0.7f * fade));
            }
            text(g, "DROPKICK", 0, 0, fit("DROPKICK", w * 0.8f, 5.6f), 0xFFFFFF, 0x200000, fade);
            p.popPose();
        }
    }

    private static void stamp(GuiGraphics g, float x, float y, float size, float tilt, float t, float fade) {
        float k = outCubic(clamp(t / 3)), s = size * (2.6f - 1.6f * k);
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(x, y, 0);
        p.mulPose(Axis.ZP.rotationDegrees(tilt));
        p.scale(s, s, 1);
        int red = argb(0xE81C1C, fade * clamp(t / 2));
        g.fill(-10, -8, 10, -6, red);
        g.fill(-10, 6, 10, 8, red);
        g.fill(-10, -6, -8, 6, red);
        g.fill(8, -6, 10, 6, red);
        raw(g, "20", -width("20") / 2, -4, 0xFFFFFF, 0x8A0000, fade * clamp(t / 2));
        p.popPose();
        if (t > 2 && t < 8) ring(g, x, y, size * 9 + (t - 2) * 8, 3, 12, 0, argb(0xFF4040, (8 - t) / 6));
    }

    /** Each letter cycles through the seasons while petals, sparks, leaves and snow fall. */
    private static void fiveSeasons(GuiGraphics g, float t, float fade, int w, int h, float cx, float cy) {
        int[] season = {0xFF9ECF, 0xFFD23C, 0xFF7426, 0x96E6FF, 0xC89CFF};
        for (int i = 0; i < 90; i++) {
            int s = i % 5;
            float x = rnd(i, 1) * w + Mth.sin(t * 0.17f + i) * 9;
            float y = (rnd(i, 2) * h + t * (1.6f + rnd(i, 3) * 3.4f)) % (h + 20) - 10;
            int c = argb(season[s], 0.9f * fade * clamp(t / 10));
            switch (s) {
                case 0 -> bar(g, x, y, t * 11 + i * 40, 6, 3.4f, c);                              // petal
                case 1 -> { bar(g, x - 4, y, 0, 8, 1, c); bar(g, x, y - 4, 90, 8, 1, c); }         // sun spark
                case 2 -> square(g, x, y, 5, t * 8 + i * 25, c);                                   // leaf
                case 3 -> square(g, x, y, 2.4f, 0, c);                                             // snow
                default -> square(g, x, y, 3.5f, 45, c);                                           // the fifth
            }
        }
        float open = outBack(clamp(t / 12));
        for (int i = 0; i < 40; i++) {                                    // turning five-colour wheel
            float a = i * 9 + t * 4;
            bar(g, cx + Mth.cos(rad(a)) * 118 * open, cy + Mth.sin(rad(a)) * 46 * open, a + 90, 15 * open, 3, argb(season[i / 8], 0.75f * fade));
        }
        String name = "FIVE SEASONS";
        float size = fit(name, w * 0.82f, 4.6f);
        float x = cx - width(name) * size / 2;
        for (int i = 0; i < name.length(); i++) {
            String ch = name.substring(i, i + 1);
            float cw = width(ch) * size, lt = clamp((t - 3 - i * 1.3f) / 6);
            if (lt > 0) {
                float c = (t * 0.2f - i * 0.33f + 50) % 5;
                int colour = mix(season[(int) c], season[((int) c + 1) % 5], c - (int) c);
                text(g, ch, x + cw / 2, cy + Mth.sin(t * 0.45f + i * 0.65f) * 6 - (1 - outBack(lt)) * 46,
                        size, colour, 0x14081E, fade * lt);
            }
            x += cw;
        }
    }

    /** A banner tears across, the first word is typed, the rest is forged in gold. */
    private static void flexWorks(GuiGraphics g, float t, float fade, int w, int h, float cx, float cy) {
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(0, cy + 40, 0);
        p.mulPose(Axis.ZP.rotationDegrees(-8));
        int reach = (int) (w * 1.15f * outCubic(clamp(t / 8)));
        g.fill(-10, -62, reach, 38, argb(0x8A0E0E, 0.88f * fade));
        g.fill(-10, -68, reach, -65, argb(0xFFD060, fade));
        g.fill(-10, 41, reach, 44, argb(0xFFD060, fade));
        g.enableScissor(0, 0, (int) (w * outCubic(clamp(t / 8))), h);
        String echo = "FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX  FLEX";
        int period = width("FLEX  ");
        for (int row = 0; row < 5; row++) {
            p.pushPose();
            p.translate(-((t * (row % 2 == 0 ? 2.5f : -2.5f) % period) + period) * 1.6f, -55 + row * 20, 0);
            p.scale(1.6f, 1.6f, 1);
            g.drawString(Minecraft.getInstance().font, bold(echo), 0, 0, argb(0xFF9070, 0.22f * fade), false);
            p.popPose();
        }
        g.disableScissor();
        p.popPose();

        String first = "UNLIMITED";
        float size = fit(first, w * 0.6f, 2.8f);
        int typed = Mth.clamp((int) ((t - 6) / 1.1f), 0, first.length());
        float left = cx - width(first) * size / 2;
        float typedWidth = width(first.substring(0, typed)) * size;
        if (typed > 0)
            text(g, first.substring(0, typed), left + typedWidth / 2, cy - 22, size, 0xFFFFFF, 0x1A0000, fade);
        if (t > 6 && t < 19 && (int) t % 4 < 2)
            g.fill((int) (left + typedWidth + 2), (int) (cy - 22 - size * 4), (int) (left + typedWidth + 5), (int) (cy - 22 + size * 4), argb(0xFFFFFF, fade));

        float u = t - 18;
        if (u < 0) return;
        String second = "FLEX WORKS";
        float big = fit(second, w * 0.9f, 5.4f);
        float drop = bounce(clamp(u / 12));
        float y = Mth.lerp(drop, h + 50, cy + 20);          // up from below, clear of the first word
        float x = cx + (u > 4 && u < 11 ? Mth.sin(t * 12) * (11 - u) * 0.6f : 0);
        g.enableScissor(0, 0, w, (int) y);
        text(g, second, x, y, big, 0xFFF4B0, 0x2A0A00, fade);
        g.disableScissor();
        g.enableScissor(0, (int) y, w, h);
        text(g, second, x, y, big, 0xFF9A1E, 0x2A0A00, fade);
        g.disableScissor();
        float d = u - 4;
        if (d > 0 && d < 16)
            for (int i = 0; i < 30; i++) {
                float vx = (rnd(i, 1) - 0.5f) * 16, vy = -1 - rnd(i, 2) * 4;
                square(g, cx + vx * d, cy + 40 + vy * d + 0.3f * d * d, 2 + rnd(i, 3) * 4, d * 25, argb(0xFFD878, fade * (1 - d / 16)));
            }
    }

    /** Two reels spin and lock on 20, then SERIES is sliced open. */
    private static void series(GuiGraphics g, float t, float fade, int w, int h, float cx, float cy) {
        for (int i = 0; i < 22; i++) {                                    // rising red bars
            float x = rnd(i, 1) * w, y = h - (t * (8 + rnd(i, 2) * 12) + rnd(i, 3) * h) % (h + 90);
            g.fill((int) x, (int) y, (int) x + 2, (int) (y + 30 + rnd(i, 4) * 60), argb(0xE01818, 0.6f * fade * clamp(t / 6)));
        }
        float size = 6, cell = 54, top = cy - 46;
        for (int reel = 0; reel < 2; reel++) {
            float x = cx + (reel == 0 ? -27 : 27);
            int target = reel == 0 ? 2 : 0;
            float spin = (1 - outCubic(clamp(t / (14 + reel * 7)))) * (30 + reel * 14);
            float value = target + spin;
            g.fill((int) x - 25, (int) top - 2, (int) x + 25, (int) (top + cell) + 2, argb(0xE01818, fade));
            g.fill((int) x - 23, (int) top, (int) x + 23, (int) (top + cell), argb(0x0A0000, fade));
            g.enableScissor((int) x - 23, (int) top, (int) x + 23, (int) (top + cell));
            for (int k = -1; k <= 1; k++) {
                int digit = Mth.floor(value) + k;
                text(g, String.valueOf(Math.floorMod(digit, 10)), x, top + cell / 2 + (digit - value) * cell, size,
                        spin < 0.05f ? 0xFFFFFF : 0xC08080, 0x500000, fade);
            }
            g.disableScissor();
        }
        float u = t - 22;
        if (u < 0) return;
        if (u < 4) g.fill(0, 0, w, h, argb(0xFF2020, 0.4f * (1 - u / 4)));
        float wide = width("SERIES") * 4.6f;
        g.enableScissor((int) (cx - wide / 2 - 10), 0, (int) (cx - wide / 2 - 10 + (wide + 20) * outCubic(clamp(u / 7))), h);
        text(g, "SERIES", cx, cy + 36, 4.6f, 0xFFFFFF, 0xC00000, fade);
        g.disableScissor();
        float cut = outCubic(clamp(u / 7));
        bar(g, cx - wide / 2 - 30, cy + 52, -10, (wide + 70) * cut, 2.5f, argb(0xFF3030, fade * clamp((18 - u) / 6)));
    }

    // ---------------- drawing helpers ----------------

    private static Component bold(String s) { return Component.literal(s).withStyle(ChatFormatting.BOLD); }

    private static int width(String s) { return Minecraft.getInstance().font.width(bold(s)); }

    private static float fit(String s, float room, float wanted) { return Math.min(wanted, room * 0.9f / Math.max(1, width(s))); }

    /** Text centred on (x, y) at the given size, with an outline. */
    private static void text(GuiGraphics g, String s, float x, float y, float size, int colour, int outline, float alpha) {
        if (alpha < 0.03f || size <= 0.02f) return;
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(x, y, 0);
        p.scale(size, size, 1);
        raw(g, s, -width(s) / 2, -4, colour, outline, alpha);
        p.popPose();
    }

    private static void raw(GuiGraphics g, String s, int x, int y, int colour, int outline, float alpha) {
        if (alpha < 0.03f) return;               // the font draws alpha 0 as fully opaque
        Font font = Minecraft.getInstance().font;
        Component c = bold(s);
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++)
                if (dx != 0 || dy != 0) g.drawString(font, c, x + dx, y + dy, argb(outline, alpha), false);
        g.drawString(font, c, x, y, argb(colour, alpha), false);
    }

    /** A rectangle that starts at (x, y) and runs along an angle. */
    private static void bar(GuiGraphics g, float x, float y, float degrees, float length, float thick, int argb) {
        if ((argb >>> 24) == 0 || length <= 0) return;
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(x, y, 0);
        p.mulPose(Axis.ZP.rotationDegrees(degrees));
        p.scale(length / 100f, thick / 10f, 1);
        g.fill(0, -5, 100, 5, argb);
        p.popPose();
    }

    private static void square(GuiGraphics g, float x, float y, float size, float degrees, int argb) {
        if ((argb >>> 24) == 0) return;
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(x, y, 0);
        p.mulPose(Axis.ZP.rotationDegrees(degrees));
        p.scale(size / 10f, size / 10f, 1);
        g.fill(-5, -5, 5, 5, argb);
        p.popPose();
    }

    /** A hollow polygon; 4 sides makes a square, many make a circle. */
    private static void ring(GuiGraphics g, float cx, float cy, float radius, float thick, int sides, float turn, int argb) {
        float edge = 2 * radius * Mth.sin(Mth.PI / sides);
        for (int i = 0; i < sides; i++) {
            float a = turn + i * 360f / sides, b = a + 360f / sides;
            float x0 = cx + Mth.cos(rad(a)) * radius, y0 = cy + Mth.sin(rad(a)) * radius;
            float x1 = cx + Mth.cos(rad(b)) * radius, y1 = cy + Mth.sin(rad(b)) * radius;
            bar(g, x0, y0, (float) Math.toDegrees(Math.atan2(y1 - y0, x1 - x0)), edge, thick, argb);
        }
    }

    private static void disc(GuiGraphics g, float cx, float cy, float r, int argb) {
        for (int y = (int) -r; y <= r; y++) {
            int half = (int) Math.sqrt(Math.max(0, r * r - y * y));
            g.fill((int) cx - half, (int) cy + y, (int) cx + half, (int) cy + y + 1, argb);
        }
    }

    private static int argb(int rgb, float alpha) { return ((int) (clamp(alpha) * 255) << 24) | (rgb & 0xFFFFFF); }

    private static int mix(int a, int b, float f) {
        int r = (int) Mth.lerp(f, (a >> 16) & 255, (b >> 16) & 255), gr = (int) Mth.lerp(f, (a >> 8) & 255, (b >> 8) & 255);
        return (r << 16) | (gr << 8) | (int) Mth.lerp(f, a & 255, b & 255);
    }

    private static float clamp(float v) { return Mth.clamp(v, 0f, 1f); }

    private static float rad(float degrees) { return degrees * Mth.PI / 180f; }

    /** A repeatable "random" number in 0..1. */
    private static float rnd(int i, int k) {
        double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static float outCubic(float k) { float i = 1 - k; return 1 - i * i * i; }

    private static float outBack(float k) { float i = k - 1; return 1 + 2.7f * i * i * i + 1.7f * i * i; }

    private static float bounce(float k) {
        if (k < 0.45f) return (k / 0.45f) * (k / 0.45f);
        if (k < 0.8f) { float m = (k - 0.625f) / 0.175f; return 1 - 0.14f * (1 - m * m); }
        float m = (k - 0.9f) / 0.1f;
        return 1 - 0.04f * (1 - m * m);
    }
}
