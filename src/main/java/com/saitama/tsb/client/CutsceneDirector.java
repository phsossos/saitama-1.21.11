package com.saitama.tsb.client;

import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Client-side skill cutscenes: scripted camera shots around the caster (or the aimed point),
 * letterbox bars and captions. Only the player who used the skill sees it. Sneak skips it.
 */
public final class CutsceneDirector {
    /** Camera and look offsets are (right, up, forward) relative to the caster's facing at the start. */
    private record Shot(int from, int to, boolean target, Vec3 cam0, Vec3 cam1, Vec3 look0, Vec3 look1,
                        float fov0, float fov1, String caption) {}
    public record Frame(Vec3 position, float yaw, float pitch, float fov) {}

    private static final Map<String, Shot[]> SCENES = new HashMap<>();
    private static Shot[] scene;
    private static int age, length;
    private static Vec3 forward, aim;
    private static CameraType restore;
    private static net.minecraft.world.entity.Entity subject;      // who the shots are framed around
    private static float speed = 1f;
    private record Card(int at, String text) {}
    private static final Map<String, Card> CARDS = Map.of("tide_awaken", new Card(196, "SPRINGTIDE"));
    private static Card card;
    private static float fovNow = 1f;

    private static Vec3 v(double right, double up, double fwd) { return new Vec3(right, up, fwd); }
    private static Shot s(int from, int to, Vec3 c0, Vec3 c1, Vec3 l0, Vec3 l1, float f0, float f1, String text) {
        return new Shot(from, to, false, c0, c1, l0, l1, f0, f1, text);
    }
    /** Shot framed around the aimed point instead of the caster. */
    private static Shot t(int from, int to, Vec3 c0, Vec3 c1, Vec3 l0, Vec3 l1, float f0, float f1, String text) {
        return new Shot(from, to, true, c0, c1, l0, l1, f0, f1, text);
    }

    static {
        Vec3 chest = v(0, 1.2, 0), face = v(0, 1.6, 0), feet = v(0, 0.3, 0), ahead = v(0, 1.2, 6);
        // -------- Saitama --------
        SCENES.put("serious_mode", new Shot[]{
                s(0, 22, v(0, 1.6, 2.6), v(0, 1.7, 1.6), face, face, 1f, 0.75f, ""),
                s(22, 40, v(1.5, 0.4, 3.5), v(2.5, 0.6, 5), chest, chest, 1f, 1.15f, "")});
        SCENES.put("counter_strike", new Shot[]{
                s(0, 4, v(0.9, 1.8, -1.5), v(0.7, 1.75, -1.0), ahead, ahead, 0.75f, 0.55f, ""),
                s(4, 6, v(-1.1, 1.4, 1.2), v(-0.9, 1.4, 0.9), v(0.3, 1.3, 0.6), v(0.3, 1.3, 0.8), 0.65f, 0.55f, ""),
                s(6, 10, v(-3.2, 0.5, 0.8), v(-3.6, 0.6, 1.4), v(0, 1.3, 1.4), v(0, 1.3, 2), 0.9f, 1f, ""),
                s(10, 20, v(-6, 2, 0), v(-12, 5, 3), v(0, 1.2, 3), v(0, 1.2, 7), 1.05f, 1.25f, "")});
        SCENES.put("table_flip", new Shot[]{
                s(0, 8, v(0, 1.65, 1.0), v(0, 1.65, 0.75), face, face, 0.7f, 0.55f, ""),
                s(8, 18, v(3, 0.4, 1.2), v(1.3, 0.3, 3), chest, chest, 0.95f, 0.85f, ""),
                s(18, 26, v(-1.1, 0.2, 1.7), v(-0.8, 0.2, 1.3), v(0, 0.2, 0.7), v(0, 0.2, 0.7), 0.75f, 0.6f, ""),
                s(26, 31, v(0, 7, -1), v(0, 9, -1), v(0, 0, 4), v(0, 0, 5), 1f, 1.1f, ""),
                s(31, 40, v(0.9, 0.35, -2.6), v(1.4, 0.35, -3.6), v(0, 3, 7), v(0, 5, 9), 1.15f, 1.3f, ""),
                s(40, 58, v(9, 4, -4), v(15, 12, 5), v(0, 2, 8), v(0, 2, 8), 1.15f, 1.3f, "")});
        SCENES.put("serious_punch", new Shot[]{
                s(0, 10, v(0, 1.62, 1.6), v(0, 1.62, 0.85), face, face, 0.8f, 0.55f, ""),
                s(10, 18, v(1.5, 1.1, 0.4), v(1.2, 1.05, -0.3), v(0.3, 1.0, -0.2), v(0.3, 1.0, -0.2), 0.75f, 0.6f, "SERIOUS SERIES"),
                s(18, 24, v(0.7, 0.2, 2.2), v(0.4, 0.2, 1.8), face, face, 0.85f, 0.75f, ""),
                s(24, 30, v(-1.2, 1.85, -2.6), v(1.0, 1.8, -1.9), v(0, 1.2, 10), v(0, 1.2, 10), 0.8f, 0.65f, ""),
                s(30, 33, v(0, 1.3, 2.8), v(0, 1.3, 1.5), v(0, 1.3, 0), v(0, 1.3, 0), 0.9f, 0.6f, ""),
                s(33, 44, v(22, 6, 6), v(26, 8, 14), v(0, 2, 12), v(0, 2, 20), 1.15f, 1.3f, ""),
                s(44, 68, v(10, 16, -12), v(18, 32, -20), v(0, 0, 22), v(0, 0, 30), 1.2f, 1.3f, "")});
        // t(..) shots are centred on the cluster hanging in the air
        SCENES.put("omni_directional_punch", new Shot[]{
                s(0, 8, v(1.7, 0.3, 2.1), v(1.1, 0.2, 1.5), feet, feet, 0.85f, 0.65f, ""),              // the stomp
                t(8, 22, v(6, -5, -5), v(3.5, -4.4, -3), v(0, -3, 0), v(0, 0.6, 0), 1.05f, 0.9f, ""),     // they rise
                t(22, 28, v(8.5, 0.6, 0), v(6, 1, 6), v(0, 0.8, 0), v(0, 0.8, 0), 1f, 0.95f, ""),         // orbit
                t(28, 34, v(6, 1, 6), v(0, 1.6, 8.5), v(0, 0.8, 0), v(0, 0.8, 0), 0.95f, 0.9f, ""),
                t(34, 42, v(0.5, 11, -1.5), v(-1.5, 8.5, 1), v(0, 0, 0), v(0, 0, 0), 1.1f, 0.9f, ""),     // from above
                t(42, 50, v(-7, -3.5, -5), v(-7.5, -1, 4), v(0, 0.8, 0), v(0, 0.8, 0), 1.05f, 0.95f, ""), // from below
                t(50, 56, v(4, 0.9, 4), v(-4, 1.2, 4), v(0, 0.8, 0), v(0, 0.8, 0), 0.9f, 0.72f, ""),      // close
                s(56, 63, v(1.3, 1.9, 2.0), v(0.6, 1.75, 1.25), face, face, 0.78f, 0.52f, ""),            // wind-up
                t(63, 68, v(11, 0, 1), v(12, -2, 0), v(0, 0.5, 0), v(0, -4, 0), 1f, 1.15f, ""),           // the blow
                t(68, 84, v(11, -1, -10), v(22, 11, -20), v(0, -4.5, 0), v(0, -3, 0), 1.15f, 1.3f, "")});
        SCENES.put("time_jump", new Shot[]{
                s(0, 12, v(1.8, 0.4, 2.2), v(1.4, 0.4, 2), chest, chest, 0.85f, 0.75f, ""),
                s(12, 36, v(2, -1, 5), v(3, -3, 6), chest, face, 1.1f, 1.2f, "")});
        SCENES.put("time_dive", new Shot[]{
                s(0, 70, v(1.5, 4, -2.5), v(1.5, 5, -3), v(0, -3, 2), v(0, -4, 2), 1.15f, 1.25f, "")});
        SCENES.put("time_land", new Shot[]{
                s(0, 20, v(10, 6, 10), v(14, 9, 14), chest, chest, 1.1f, 1.3f, ""),
                s(20, 58, v(14, 14, 0), v(0, 18, 16), v(0, 2, 0), v(0, 4, 0), 1.2f, 1.2f, "TIME CHANGER")});
        // -------- KJ --------
        SCENES.put("kj_awaken", new Shot[]{
                s(0, 16, v(1.6, 0.2, 2.0), v(0.9, 0.25, 1.4), v(0, 0.4, 0), v(0, 0.7, 0), 0.85f, 0.7f, ""),
                s(16, 30, v(1.0, 1.65, 0.9), v(0.6, 1.65, 0.75), face, face, 0.65f, 0.5f, ""),
                s(30, 46, v(2.8, 1.0, 2.0), v(-2.8, 1.5, 2.0), chest, chest, 0.95f, 0.85f, "It's time."),
                s(46, 56, v(0.7, 1.1, -1.9), v(0.5, 1.0, -1.4), v(0, 2.4, 3), v(0, 3, 3), 0.9f, 0.75f, ""),
                s(56, 80, v(0, 0.3, 3.5), v(0, 0.5, 10), v(0, 2, 0), v(0, 4.5, 0), 1.1f, 1.3f, "")});
        SCENES.put("tide_awaken", new Shot[]{
                s(0, 36, v(-2.2, 0.3, 1.2), v(-1.4, 0.35, 1.8), v(0, 0.8, 0), v(0, 0.9, 0), 0.85f, 0.7f, "The tide turns."),
                s(36, 48, v(1.0, 0.25, 1.6), v(0.8, 0.25, 1.2), v(0, 0.4, 0.4), v(0, 0.2, 0.5), 0.8f, 0.65f, ""),
                s(48, 70, v(0, 6, 3), v(0, 8, 2), v(0, 0, 0), v(0, 0, 0), 0.95f, 1.15f, ""),
                s(70, 100, v(5, 1.4, 1), v(3, 1.4, 3.5), chest, chest, 1f, 0.85f, ""),
                s(100, 138, v(0, 1.2, 6), v(0, 1.2, 2.6), chest, chest, 0.95f, 0.6f, ""),
                s(138, 152, v(0, 0.8, 4), v(0, 0.6, 7), chest, v(0, 1.6, 0), 1.2f, 1.35f, ""),
                s(152, 180, v(-9, 2, 6), v(-6, 5, 11), v(0, 1, 0), v(0, 1, 0), 1.1f, 1.2f, ""),
                s(180, 220, v(0.6, 0.4, 3.2), v(-0.4, 0.5, 4.4), v(0, 1.4, 0), v(0, 1.6, 0), 0.85f, 1f, "SPRINGTIDE")});
        SCENES.put("stoic_bomb", new Shot[]{
                s(0, 14, v(2, 0.2, 3), v(2, -2, 4), chest, face, 1f, 1.1f, ""),
                s(14, 26, v(0, 1.5, 2.6), v(0, 1.6, 2), face, face, 0.85f, 0.75f, ""),
                s(26, 36, v(1.6, -0.4, 1.8), v(1.2, -0.4, 1.4), feet, feet, 0.75f, 0.65f, ""),
                s(36, 52, v(2.5, 3.5, -3), v(3, 4, -4), v(0, -2, 4), v(0, -3, 4), 1.15f, 1.25f, ""),
                s(52, 76, v(16, 8, 6), v(20, 12, 8), chest, v(0, 3, 0), 1.15f, 1.3f, "")});
        SCENES.put("dropkick_combo", new Shot[]{
                s(0, 6, v(3.2, 1.4, 0.8), v(2.6, 1.3, 1.2), v(0, 1.2, 1), v(0, 1.2, 1), 0.85f, 0.75f, ""),
                s(6, 12, v(0.3, 1.65, 1.9), v(0.1, 1.65, 1.1), face, face, 0.75f, 0.55f, ""),
                s(12, 16, v(1.6, 0.3, 1.2), v(1.3, 0.3, 0.8), v(0, 1.5, 0), v(0, 1.8, 0), 0.9f, 0.85f, ""),
                s(16, 22, v(0.9, 2.4, -3), v(0.6, 2.0, -2.2), v(0, 1, 5), v(0, 1, 5), 0.95f, 0.75f, ""),
                s(22, 26, v(-5, 1.1, 1.0), v(-4.5, 1.1, 2.5), v(0, 1.1, 1.2), v(0, 1.1, 2.8), 0.8f, 0.7f, ""),
                s(26, 32, v(-2.2, 0.9, 5.0), v(-3.2, 1.6, 6.5), v(0, 1, 3), v(0, 1, 4), 0.8f, 1f, ""),
                s(32, 44, v(-9, 3.5, 2), v(-16, 7, 5), v(0, 1, 9), v(0, 1, 14), 1.15f, 1.3f, "")});
        SCENES.put("five_seasons", new Shot[]{
                s(0, 16, v(1.8, 1.6, 2.6), v(1.1, 1.5, 2.1), face, face, 0.85f, 0.72f, ""),
                t(16, 30, v(13, 2, -6), v(12, 2, -5), v(0, 14, -4), v(0, 3, 0), 1.15f, 1.05f, "SPRING"),
                t(30, 44, v(-13, 3, -5), v(-12, 2, -4), v(0, 13, -4), v(0, 3, 0), 1.15f, 1.05f, "SUMMER"),
                t(44, 58, v(4, 1.5, -16), v(3, 1.5, -14), v(0, 14, -3), v(0, 3, 0), 1.2f, 1.1f, "AUTUMN"),
                t(58, 72, v(-9, 16, -14), v(-8, 14, -12), v(0, 8, -2), v(0, 1, 0), 1.1f, 1.05f, "WINTER"),
                t(72, 88, v(16, 2, -12), v(15, 2, -11), v(0, 20, -5), v(0, 5, 0), 1.3f, 1.2f, "THE FIFTH SEASON"),
                t(88, 106, v(14, 14, -18), v(20, 20, -24), v(0, 2, 0), v(0, 2, 0), 1.15f, 1.3f, "")});
        SCENES.put("flex_works", new Shot[]{
                s(0, 12, v(0, 1.55, 2.2), v(0, 1.6, 1.2), face, face, 0.85f, 0.6f, "It doesn't matter."),
                s(12, 22, v(0.8, 1.35, 1.8), v(0.4, 1.3, 1.3), v(0, 1.3, 0.4), v(0, 1.3, 0.4), 0.75f, 0.6f, ""),
                s(22, 32, v(3.4, 0.4, 2.8), v(1.8, 0.5, 3.6), chest, chest, 1f, 0.95f, ""),
                s(32, 42, v(-3.4, 2.6, 2.8), v(-1.8, 2.4, 3.6), chest, chest, 1f, 0.95f, ""),
                s(42, 52, v(3, 6, 2), v(-3, 6, 2), chest, chest, 1.05f, 0.95f, ""),
                s(52, 64, v(1.6, 1.5, 2.0), v(-1.6, 1.5, 2.0), face, face, 0.8f, 0.7f, "This should end it all."),
                s(64, 74, v(1.3, 1.9, -2.2), v(1.0, 1.8, -1.7), v(0, 1.2, 2.2), v(0, 1.2, 2.2), 0.85f, 0.7f, ""),
                s(74, 84, v(4, 1.3, 1.1), v(3.2, 1.3, 1.4), v(0, 1.2, 1.2), v(0, 1.2, 1.2), 0.85f, 0.75f, ""),
                s(84, 94, v(-2.2, 0.4, 4.2), v(-1.6, 0.4, 3.6), v(0, 1.4, 0.4), v(0, 1.4, 0.4), 0.9f, 0.75f, ""),
                s(94, 104, v(0.9, 1.5, 4.5), v(0.5, 1.5, 3.4), v(0, 1.2, 1), v(0, 1.2, 1), 0.85f, 0.65f, ""),
                s(104, 114, v(0, 8, 1.5), v(2, 6, 2.5), v(0, 0, 2), v(0, 0, 2), 1f, 0.8f, ""),
                s(114, 132, v(0.5, 1.75, -4.5), v(0.2, 1.6, -1.1), ahead, ahead, 1.35f, 0.55f, ""),
                s(132, 135, v(0, 1.35, 3.6), v(0, 1.35, 2.4), v(0, 1.3, 0), v(0, 1.3, 0), 0.9f, 0.6f, ""),
                s(135, 160, v(13, 7, 2), v(26, 18, 4), v(0, 1, 3), v(0, 3, 4), 1.15f, 1.3f, "")});
        SCENES.put("wall_combo", new Shot[]{
                s(0, 14, v(3, 1.4, 0.8), v(2.4, 1.4, 1.2), v(0, 1.2, 1), v(0, 1.2, 1), 0.85f, 0.75f, ""),
                s(14, 25, v(1.2, 1.7, -1.4), v(1.0, 1.7, -1.0), v(0, 1.4, 1.8), v(0, 1.4, 1.8), 0.75f, 0.65f, "THIS SHOULD END IT"),
                s(25, 36, v(-4, 1.5, 0), v(-5, 2, -1), v(0, 1.2, 1.5), v(0, 1.2, 1.5), 1.1f, 1.2f, "")});
    }

    private record Fx(int from, int to, float roll0, float roll1, int tint, boolean lines) {}
    private static final Map<String, Fx[]> EFFECTS = Map.of(
            "table_flip", new Fx[]{new Fx(8, 18, -10, -4, 0, false), new Fx(18, 26, 8, 8, 0x30000000, false),
                    new Fx(31, 40, -14, -6, 0x18FF8030, true)},
            "serious_punch", new Fx[]{new Fx(0, 18, 0, 0, 0x40000000, false), new Fx(18, 24, 12, 8, 0x30FF2020, false),
                    new Fx(30, 33, 0, 0, 0x50FF0000, true), new Fx(33, 44, -6, 0, 0, true)},
            "omni_directional_punch", new Fx[]{new Fx(0, 8, 10, 6, 0, false), new Fx(8, 22, -4, 4, 0x18203050, false),
                    new Fx(22, 34, -9, 9, 0, true), new Fx(42, 50, 10, -6, 0, true), new Fx(50, 56, -4, 4, 0x20000000, true),
                    new Fx(56, 63, 0, -11, 0x48000000, false), new Fx(63, 68, -12, 7, 0x30FF2020, true),
                    new Fx(68, 70, 6, 0, 0x90FFFFFF, false)},
            "counter_strike", new Fx[]{new Fx(0, 4, -12, -8, 0x50200030, false), new Fx(4, 6, 10, 14, 0x40FF0000, false),
                    new Fx(6, 10, 16, 8, 0, true)},
            "dropkick_combo", new Fx[]{new Fx(6, 12, 8, 4, 0x30000000, false), new Fx(12, 16, -16, -10, 0, false),
                    new Fx(22, 26, 0, 0, 0x20FF2020, true), new Fx(26, 32, 18, 6, 0, true)},
            "flex_works", new Fx[]{new Fx(0, 22, 0, 0, 0x40000000, false), new Fx(22, 32, 10, -6, 0x28FF2020, false),
                    new Fx(32, 42, -10, 6, 0x282040FF, false), new Fx(84, 94, 14, 8, 0, true),
                    new Fx(114, 132, -4, 10, 0x60900000, true), new Fx(132, 135, 0, 0, 0x60FF0000, true)},
            "tide_awaken", new Fx[]{new Fx(0, 36, -10, -6, 0x50002028, false), new Fx(36, 48, 8, 14, 0x2000C8C0, true),
                    new Fx(70, 100, 4, -4, 0x30082830, false), new Fx(100, 138, 0, 0, 0x60000000, false),
                    new Fx(138, 152, 10, -6, 0x3040E0D0, true), new Fx(180, 220, -5, 0, 0x1820C0B0, false)},
            "kj_awaken", new Fx[]{new Fx(0, 30, 8, 12, 0x48400000, false), new Fx(30, 46, -8, 8, 0x30600000, false),
                    new Fx(46, 56, 10, 6, 0x50900000, true), new Fx(56, 80, -6, 0, 0x20FF2020, true)});
    private static Fx[] effects;
    private static float rollNow;

    public static float roll() { return rollNow; }

    public static boolean active() { return scene != null; }
    public static float fov() { return fovNow; }

    /** Returns true when a cutscene took over the camera for this animation. */
    public static boolean start(String id, int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.getId() != entityId) return false;
        return startOn(id, mc.player);
    }

    public static boolean startOn(String id, net.minecraft.world.entity.Entity focus) {
        Minecraft mc = Minecraft.getInstance();
        Shot[] next = SCENES.get(id);
        if (next == null || mc.player == null || mc.level == null
                || !SaitamaConfig.I.enableCutscenes || !SaitamaConfig.I.enableCameraEffects || mc.screen != null) return false;
        subject = focus;
        if (restore == null) restore = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);        // makes the player model render
        float yaw = (focus instanceof net.minecraft.world.entity.LivingEntity l ? l.yBodyRot : focus.getYRot()) * Mth.DEG_TO_RAD;
        forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 eye = mc.player.getEyePosition();
        aim = mc.level.clip(new ClipContext(eye, eye.add(mc.player.getViewVector(1f).scale(32)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getLocation();
        scene = next;
        age = 0;
        speed = com.saitama.tsb.combat.Timing.of(id);
        card = CARDS.get(id);
        effects = EFFECTS.get(id);
        rollNow = 0;
        if (id.equals("omni_directional_punch")) {       // frame the same target the move will pick
            var near = mc.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                    mc.player.getBoundingBox().inflate(22), e -> e != mc.player && e.isAlive());
            Vec3 ground = near.stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(mc.player)))
                    .map(net.minecraft.world.entity.Entity::position).orElse(mc.player.position().add(forward.scale(5)));
            aim = ground.add(0, com.saitama.tsb.ability.OmniDirectionalPunchAbility.liftHeight(mc.level, mc.player, ground), 0);
        }
        length = Math.round(next[next.length - 1].to() * speed);
        return true;
    }

    public static void tick() {
        if (scene == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive() || subject == null || subject.isRemoved() || mc.options.keyShift.isDown() || ++age >= length) stop();
    }

    public static void stop() {
        rollNow = 0;
        if (restore != null) Minecraft.getInstance().options.setCameraType(restore);
        restore = null;
        scene = null;
        fovNow = 1f;
    }

    private static Shot current() {
        for (Shot shot : scene) if (age / speed >= shot.from() && age / speed < shot.to()) return shot;
        return scene[scene.length - 1];
    }

    private static Vec3 place(Vec3 anchor, Vec3 offset) {
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        return anchor.add(right.scale(offset.x)).add(0, offset.y, 0).add(forward.scale(offset.z));
    }

    /** Camera for the frame being rendered, or null when no cutscene is running. */
    public static Frame frame(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (scene == null || subject == null || mc.player == null || mc.level == null) return null;
        Shot shot = current();
        float k = Mth.clamp(((age + partial) / speed - shot.from()) / (shot.to() - shot.from()), 0f, 1f);
        k = k * k * (3 - 2 * k);
        Vec3 anchor = shot.target() ? aim : subject.getPosition(partial);
        Vec3 look = place(anchor, shot.look0().lerp(shot.look1(), k));
        Vec3 cam = place(anchor, shot.cam0().lerp(shot.cam1(), k));
        HitResult wall = mc.level.clip(new ClipContext(look, cam, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        if (wall.getType() == HitResult.Type.BLOCK) cam = look.lerp(wall.getLocation(), 0.85);   // never inside a wall
        Vec3 d = look.subtract(cam);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        fovNow = Mth.lerp(k, shot.fov0(), shot.fov1());
        Fx fx = effect(partial);
        rollNow = fx == null ? 0 : Mth.lerp(Mth.clamp(((age + partial) / speed - fx.from()) / (fx.to() - fx.from()), 0f, 1f),
                fx.roll0(), fx.roll1());
        return new Frame(cam, yaw, pitch, fovNow);
    }

    private static Fx effect(float partial) {
        if (effects == null) return null;
        float at = (age + partial) / speed;
        for (Fx fx : effects) if (at >= fx.from() && at < fx.to()) return fx;
        return null;
    }

    /** Colour grade, radial speed lines and a white flash on every cut (reworked scenes only). */
    private static void grade(GuiGraphics g, int w, int h, float partial) {
        if (effects == null) return;
        Fx fx = effect(partial);
        if (fx != null && fx.tint() != 0) g.fill(0, 0, w, h, fx.tint());
        if (fx != null && fx.lines()) {
            java.util.Random r = new java.util.Random(age / 2);
            float far = (float) Math.hypot(w, h) / 2f;
            for (int i = 0; i < 46; i++) {
                g.pose().pushPose();
                g.pose().translate(w / 2f, h / 2f, 0);
                g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(r.nextFloat() * 360f));
                g.fill((int) (far * (0.45f + r.nextFloat() * 0.3f)), 0, (int) far + 4, 1 + r.nextInt(2), 0x90FFFFFF);
                g.pose().popPose();
            }
        }
        Shot shot = current();
        float since = age + partial - shot.from() * speed;
        if (shot.from() > 0 && since >= 0 && since < 3) g.fill(0, 0, w, h, ((int) (110 * (1 - since / 3))) << 24 | 0xFFFFFF);
    }

    public static void render(GuiGraphics g, float partial) {
        if (scene == null) return;
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        float in = Mth.clamp((age + partial) / 5f, 0f, 1f), out = Mth.clamp((length - age - partial) / 5f, 0f, 1f);
        int bar = (int) (h * 0.12f * Math.min(in, out));
        grade(g, w, h, partial);
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);
        int cardAt = card == null ? 0 : Math.round(card.at() * speed);
        if (card != null && age >= cardAt && age < cardAt + 10) {
            g.fill(0, 0, w, h, 0xD0000000);                               // black impact frame
            for (int i = 0; i < 5; i++) g.fill(0, h / 2 - 34 + i * 17, w, h / 2 - 33 + i * 17, 0x40FF2A2A);
            float size = Math.min(4f, w * 0.85f / Math.max(1, mc.font.width(card.text())));
            g.pose().pushPose();
            g.pose().translate(w / 2f, h / 2f - 4 * size, 0);
            g.pose().scale(size, size, 1f);
            g.drawCenteredString(mc.font, Component.literal(card.text()), 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
        }
        String text = current().caption();
        if (ClientState.kj && text.equals("SERIOUS MODE")) text = "20 SERIES";
        int tone = switch (text) {
            case "SPRING" -> 0xFFFF9ECF;
            case "SUMMER" -> 0xFFFFD23C;
            case "AUTUMN" -> 0xFFFF7426;
            case "WINTER" -> 0xFF96E6FF;
            case "THE FIFTH SEASON" -> 0xFFC89CFF;
            default -> 0xFFFFFFFF;
        };
        if (!text.isEmpty()) g.drawCenteredString(mc.font, Component.literal(text), w / 2, h - bar - 14, tone);
    }
}
