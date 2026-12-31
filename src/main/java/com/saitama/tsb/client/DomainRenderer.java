package com.saitama.tsb.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import org.joml.Matrix4f;

/**
 * The kaleidoscope domain of Unlimited Flex Works: a mirrored colour dome, a turning mandala floor,
 * light lattice, aurora ribbons, floating shards and three gyroscope rings around whoever hangs inside.
 * Drawing only; no block is placed or changed.
 */
public final class DomainRenderer {
    private static final float RADIUS = 19f;
    private static final float OPEN = 16f, CLOSE = 24f;
    private static final float TAU = (float) (Math.PI * 2);

    private static Vec3 centre;
    private static int casterId, age, hold;

    private DomainRenderer() {}

    public static void open(Entity caster, int holdTicks) {
        centre = caster.position();
        casterId = caster.getId();
        age = 0;
        hold = holdTicks;
        ScreenEffects.flash(0.7f, 10);
    }

    public static void tick() {
        if (centre == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { centre = null; return; }
        Entity caster = mc.level.getEntity(casterId);
        if (age < hold && (caster == null || !caster.isAlive())) hold = age;      // shatter early
        if (++age >= hold + CLOSE) centre = null;
    }

    public static void reset() { centre = null; }

    public static void render(WorldRenderContext context) {
        if (centre == null) return;
        // Fabric's 1.21.11 drawing event exposes the current pose stack. The main camera is
        // queried from GameRenderer because camera extraction data is no longer part of this phase.
        float t = age;
        float k = Math.min(1f, t / OPEN) - 1;
        float radius = RADIUS * Math.max(0.02f, 1 + 2.7f * k * k * k + 1.7f * k * k);     // overshoot on opening
        float shatter = Mth.clamp((t - hold) / CLOSE, 0f, 1f);
        float alpha = 1 - shatter;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        boolean inside = camera.distanceTo(centre) < radius;

        PoseStack pose = context.matrices();
        pose.pushPose();
        pose.translate(centre.x - camera.x, centre.y - camera.y, centre.z - camera.z);
        Matrix4f m = pose.last().pose();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();

        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        shell(b, m, t, radius, shatter, (inside ? 0.95f : 0.28f) * alpha);       // see-through from outside
        floor(b, m, t, radius * 0.95f, 0.62f * alpha);
        Tesselator.getInstance().end();

        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);   // glow
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        lattice(b, m, t, radius * 0.985f, alpha);
        ribbons(b, m, t, radius, alpha);
        shards(b, m, t, radius, alpha);
        rings(b, m, t, radius / RADIUS, alpha);
        Tesselator.getInstance().end();

        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        pose.popPose();
    }

    // ---------------- layers ----------------

    private static void shell(BufferBuilder b, Matrix4f m, float t, float r, float shatter, float alpha) {
        int lats = 22, lons = 64;
        float low = -0.45f, high = Mth.HALF_PI;
        for (int i = 0; i < lats; i++) {
            float a0 = low + (high - low) * i / lats, a1 = low + (high - low) * (i + 1) / lats;
            for (int j = 0; j < lons; j++) {
                float o0 = TAU * j / lons, o1 = TAU * (j + 1) / lons;
                // closing: every panel flies off along its own normal
                float push = shatter * shatter * (4 + rnd(i * 97 + j, 1) * 14);
                float nx = Mth.cos(a0) * Mth.cos(o0), ny = Mth.sin(a0), nz = Mth.cos(a0) * Mth.sin(o0);
                float shade = (i + j) % 2 == 0 ? 1f : 0.82f;
                shellPoint(b, m, t, r, a0, o0, nx * push, ny * push, nz * push, shade, alpha);
                shellPoint(b, m, t, r, a0, o1, nx * push, ny * push, nz * push, shade, alpha);
                shellPoint(b, m, t, r, a1, o1, nx * push, ny * push, nz * push, shade, alpha);
                shellPoint(b, m, t, r, a1, o0, nx * push, ny * push, nz * push, shade, alpha);
            }
        }
    }

    /** Colour mirrored eight ways around the dome, with bands of light climbing it. */
    private static void shellPoint(BufferBuilder b, Matrix4f m, float t, float r, float lat, float lon,
                                   float ox, float oy, float oz, float shade, float alpha) {
        float mirror = Math.abs(frac(lon / TAU * 8 + t * 0.006f) * 2 - 1);
        float band = Math.max(0, Mth.sin(lat * 11 - t * 0.24f + mirror * 5));
        float hue = frac(mirror * 0.45f + lat / Mth.HALF_PI * 0.55f + t * 0.007f);
        int rgb = Mth.hsvToRgb(hue, 0.92f - 0.3f * band, Math.min(1f, (0.4f + 0.6f * band) * shade));
        point(b, m, r * Mth.cos(lat) * Mth.cos(lon) + ox, r * Mth.sin(lat) + oy, r * Mth.cos(lat) * Mth.sin(lon) + oz, rgb, alpha);
    }

    private static void floor(BufferBuilder b, Matrix4f m, float t, float r, float alpha) {
        int rings = 9, parts = 48;
        for (int k = 0; k < rings; k++) {
            float r0 = r * k / rings, r1 = r * (k + 0.84f) / rings;
            float spin = t * 0.014f * (k % 2 == 0 ? 1 : -1);
            for (int s = 0; s < parts; s++) {
                float a0 = spin + TAU * s / parts, a1 = spin + TAU * (s + 0.9f) / parts;
                int rgb = Mth.hsvToRgb(frac(k * 0.12f + (s % 2) * 0.5f + t * 0.009f), 0.85f, s % 4 < 2 ? 0.95f : 0.45f);
                flat(b, m, r0, r1, a0, a1, 0.07f, rgb, alpha);
            }
        }
        for (int s = 0; s < 16; s++) {                                      // star in the middle
            float a = t * 0.03f + TAU * s / 16, half = TAU / 40;
            float reach = s % 2 == 0 ? r * 0.55f : r * 0.34f;
            int rgb = Mth.hsvToRgb(frac(s / 16f - t * 0.012f), 0.55f, 1f);
            point(b, m, 0, 0.09f, 0, 0xFFFFFF, alpha);
            point(b, m, Mth.cos(a - half) * reach * 0.35f, 0.09f, Mth.sin(a - half) * reach * 0.35f, rgb, alpha);
            point(b, m, Mth.cos(a) * reach, 0.09f, Mth.sin(a) * reach, rgb, alpha);
            point(b, m, Mth.cos(a + half) * reach * 0.35f, 0.09f, Mth.sin(a + half) * reach * 0.35f, rgb, alpha);
        }
    }

    /** Thin meridians that turn and parallels that climb. */
    private static void lattice(BufferBuilder b, Matrix4f m, float t, float r, float alpha) {
        for (int k = 0; k < 16; k++) {
            float lon = TAU * k / 16 + t * 0.011f;
            int rgb = Mth.hsvToRgb(frac(k / 16f + t * 0.012f), 0.45f, 1f);
            for (int s = 0; s < 14; s++) {
                float a0 = Mth.HALF_PI * s / 14, a1 = Mth.HALF_PI * (s + 1) / 14;
                sphere(b, m, r, a0, lon - 0.006f, rgb, 0.6f * alpha);
                sphere(b, m, r, a0, lon + 0.006f, rgb, 0.6f * alpha);
                sphere(b, m, r, a1, lon + 0.006f, rgb, 0.6f * alpha);
                sphere(b, m, r, a1, lon - 0.006f, rgb, 0.6f * alpha);
            }
        }
        for (int p = 0; p < 6; p++) {
            float lat = frac(p / 6f + t * 0.007f) * 1.45f;
            int rgb = Mth.hsvToRgb(frac(p / 6f + t * 0.01f), 0.5f, 1f);
            for (int s = 0; s < 64; s++) {
                float o0 = TAU * s / 64, o1 = TAU * (s + 1) / 64;
                sphere(b, m, r, lat, o0, rgb, 0.5f * alpha);
                sphere(b, m, r, lat, o1, rgb, 0.5f * alpha);
                sphere(b, m, r, lat + 0.012f, o1, rgb, 0.5f * alpha);
                sphere(b, m, r, lat + 0.012f, o0, rgb, 0.5f * alpha);
            }
        }
    }

    private static void ribbons(BufferBuilder b, Matrix4f m, float t, float r, float alpha) {
        int steps = 22;
        for (int k = 0; k < 10; k++) {
            float base = TAU * k / 10 + t * 0.019f;
            for (int s = 0; s < steps; s++) {
                for (int end = 0; end < 4; end++) {
                    int j = end < 2 ? s : s + 1;
                    float wide = (end == 1 || end == 2) ? 0.08f : 0f;
                    float a = base + Mth.sin(j * 0.45f - t * 0.13f + k) * 0.36f + wide;
                    float rr = r * 0.74f + Mth.sin(j * 0.6f + t * 0.09f) * 1.3f;
                    int rgb = Mth.hsvToRgb(frac(k / 10f + j * 0.022f + t * 0.01f), 0.85f, 1f);
                    point(b, m, Mth.cos(a) * rr, j * r * 0.82f / steps, Mth.sin(a) * rr, rgb, 0.4f * alpha * (1 - j / (float) steps));
                }
            }
        }
    }

    private static void shards(BufferBuilder b, Matrix4f m, float t, float r, float alpha) {
        for (int i = 0; i < 110; i++) {
            float rr = 4 + rnd(i, 1) * Math.max(0, r - 6);
            float a = rnd(i, 2) * TAU + t * 0.02f * (rnd(i, 3) - 0.5f);
            float x = Mth.cos(a) * rr, z = Mth.sin(a) * rr;
            float y = 0.8f + rnd(i, 4) * r * 0.55f + Mth.sin(t * 0.09f + i) * 0.7f;
            float size = 0.16f + rnd(i, 5) * 0.34f, spin = t * 0.11f + i;
            float sx = Mth.cos(spin) * size * 0.65f, sz = Mth.sin(spin) * size * 0.65f;
            int rgb = Mth.hsvToRgb(frac(rnd(i, 6) + t * 0.006f), 0.75f, 1f);
            point(b, m, x, y + size * 1.4f, z, 0xFFFFFF, 0.9f * alpha);
            point(b, m, x + sx, y, z + sz, rgb, 0.8f * alpha);
            point(b, m, x, y - size * 1.4f, z, rgb, 0.5f * alpha);
            point(b, m, x - sx, y, z - sz, rgb, 0.8f * alpha);
        }
    }

    /** Three tilted rings turning around the height where the characters hang. */
    private static void rings(BufferBuilder b, Matrix4f m, float t, float scale, float alpha) {
        int[] colours = {0xFFD040, 0xFF50C8, 0x40E0FF};
        for (int k = 0; k < 3; k++) {
            float radius = (8.2f + k * 1.2f) * scale, tilt = 0.28f + k * 0.22f, turn = t * (0.035f - k * 0.028f) + k * 2.1f;
            for (int s = 0; s < 96; s++) {
                if (s % 12 == 11) continue;                                     // gaps show the turning
                float a0 = TAU * s / 96 + t * 0.03f, a1 = TAU * (s + 1) / 96 + t * 0.03f;
                tilted(b, m, radius, a0, tilt, turn, colours[k], 0.85f * alpha);
                tilted(b, m, radius + 0.24f, a0, tilt, turn, colours[k], 0.25f * alpha);
                tilted(b, m, radius + 0.24f, a1, tilt, turn, colours[k], 0.25f * alpha);
                tilted(b, m, radius, a1, tilt, turn, colours[k], 0.85f * alpha);
            }
        }
    }

    // ---------------- geometry ----------------

    private static void tilted(BufferBuilder b, Matrix4f m, float r, float a, float tilt, float turn, int rgb, float alpha) {
        float x = Mth.cos(a) * r, z = Mth.sin(a) * r;
        float y = -z * Mth.sin(tilt), z2 = z * Mth.cos(tilt);
        point(b, m, x * Mth.cos(turn) - z2 * Mth.sin(turn), 6.2f + y, x * Mth.sin(turn) + z2 * Mth.cos(turn), rgb, alpha);
    }

    private static void flat(BufferBuilder b, Matrix4f m, float r0, float r1, float a0, float a1, float y, int rgb, float alpha) {
        point(b, m, Mth.cos(a0) * r0, y, Mth.sin(a0) * r0, rgb, alpha);
        point(b, m, Mth.cos(a0) * r1, y, Mth.sin(a0) * r1, rgb, alpha);
        point(b, m, Mth.cos(a1) * r1, y, Mth.sin(a1) * r1, rgb, alpha);
        point(b, m, Mth.cos(a1) * r0, y, Mth.sin(a1) * r0, rgb, alpha);
    }

    private static void sphere(BufferBuilder b, Matrix4f m, float r, float lat, float lon, int rgb, float alpha) {
        point(b, m, r * Mth.cos(lat) * Mth.cos(lon), r * Mth.sin(lat), r * Mth.cos(lat) * Mth.sin(lon), rgb, alpha);
    }

    private static void point(BufferBuilder b, Matrix4f m, float x, float y, float z, int rgb, float alpha) {
        b.vertex(m, x, y, z).color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, (int) (Mth.clamp(alpha, 0f, 1f) * 255)).endVertex();
    }

    private static float frac(float v) { return v - Mth.floor(v); }

    /** A repeatable "random" number in 0..1. */
    private static float rnd(int i, int k) {
        double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453;
        return (float) (v - Math.floor(v));
    }
}
