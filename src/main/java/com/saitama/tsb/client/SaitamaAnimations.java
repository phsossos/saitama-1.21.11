package com.saitama.tsb.client;

import com.saitama.tsb.combat.Timing;
import com.saitama.tsb.config.SaitamaConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Keyframed player-model animations (no extra library). */
public final class SaitamaAnimations {
    // pose: rArm pitch,yaw,roll | lArm pitch,yaw,roll | body yaw | crouch 0..1 | rLeg pitch | lLeg pitch
    private record Key(float t, float[] p) {}
    private static final class Playing {
        final String id; float start = Float.NaN; int life;
        Playing(String id) { this.id = id; }
    }
    private static final Map<String, Key[]> ANIMS = new HashMap<>();
    private static final Map<Integer, Playing> ACTIVE = new HashMap<>();
    private static CameraType previous;
    private static int thirdPersonTicks;

    private static Key k(float t, double... v) {
        float[] p = new float[10];
        for (int i = 0; i < 10; i++) p[i] = (float) v[i];
        return new Key(t, p);
    }
    private static void add(String id, Key... keys) { ANIMS.put(id, keys); }

    static {
        double[] guard = {-0.9, -0.3, 0, -0.9, 0.3, 0, 0, 0, -0.2, 0.2};
        double[] pullBack = {0.9, 0, 0.5, -1.3, 0.3, 0, 0.7, 0.2, -0.4, 0.4};
        double[] punchR = {-1.6, 0, 0, 0.6, 0, -0.3, -0.6, 0.2, 0.4, -0.5};
        double[] punchL = {0.6, 0, 0.3, -1.6, 0, 0, 0.6, 0.2, -0.5, 0.4};
        add("normal_punch", k(0, guard), k(6, pullBack), k(11, pullBack), k(13, punchR), k(22, punchR));
        add("shove", k(0, guard), k(4, -1.2, -0.9, 0, -0.4, 0, -0.3, 0.6, 0.2, -0.3, 0.3),
                k(7, -1.6, 0.6, 1.2, 0.5, 0, -0.3, -0.7, 0.4, 0.5, -0.5), k(18, -1.6, 0.6, 1.2, 0.5, 0, -0.3, -0.7, 0.4, 0.5, -0.5));
        Key[] upper = {k(0, guard), k(8, 0.9, 0, 0.2, -0.8, 0.3, 0, 0.6, 0.8, -0.5, 0.4),
                k(11, -3.0, 0, 0.1, 0.5, 0, -0.3, -0.5, 0, 0.2, -0.3), k(20, -3.0, 0, 0.1, 0.5, 0, -0.3, -0.5, 0, 0.2, -0.3)};
        add("uppercut", upper);
        add("m1_up", k(0, guard), k(2, 0.7, 0, 0.2, -0.8, 0.3, 0, 0.4, 0.4, -0.3, 0.3),
                k(5, -2.9, 0, 0.1, 0.3, 0, -0.2, -0.4, 0, 0.2, -0.2), k(13, -2.9, 0, 0.1, 0.3, 0, -0.2, -0.4, 0, 0.2, -0.2));
        add("m1_down", k(0, -3.0, 0, 0, -3.0, 0, 0, 0, 0, -0.4, 0.3), k(8, -3.0, 0, 0, -3.0, 0, 0, 0, 0.2, -0.6, 0.5),
                k(12, -0.5, -0.3, 0, -0.5, 0.3, 0, 0, 1, -0.3, 0.3), k(22, -0.5, -0.3, 0, -0.5, 0.3, 0, 0, 1, -0.3, 0.3));
        add("m1_0", k(0, guard), k(2, punchR), k(6, guard));
        add("m1_1", k(0, guard), k(2, punchL), k(6, guard));
        add("m1_2", k(0, guard), k(2, punchR), k(6, guard));
        add("m1_3", k(0, guard), k(1, pullBack), k(3, punchR), k(10, punchR));
        double[] stance = {0.2, 0, 0.45, 0.2, 0, -0.45, 0, 0.35, -0.15, 0.15};
        add("death_counter", k(0, stance), k(200, stance));
        add("counter_strike", k(0, pullBack), k(3, pullBack), k(5, punchR), k(14, punchR));
        double[] grab = {-0.5, -0.2, 0, -0.5, 0.2, 0, 0, 1, -0.1, 0.1};
        double[] flip = {-3.0, 0, 0.4, -3.0, 0, -0.4, 0, 0, 0.3, -0.3};
        add("table_flip", k(0, stance), k(12, stance), k(16, grab), k(30, grab), k(33, flip), k(50, flip));
        add("serious_punch", k(0, guard), k(10, pullBack), k(20, 1.4, 0, 0.8, -1.5, 0.4, 0, 1.0, 0.5, -0.6, 0.6),
                k(31, 1.4, 0, 0.8, -1.5, 0.4, 0, 1.0, 0.5, -0.6, 0.6), k(33, punchR), k(60, punchR));
        double[] clasp = {-1.2, -0.75, 0, -1.2, 0.75, 0, 0, 0, 0, 0};
        add("serious_mode", k(0, guard), k(8, clasp), k(24, clasp), k(28, 0.3, 0, 0.9, 0.3, 0, -0.9, 0, 0, -0.2, 0.2),
                k(34, 0.3, 0, 0.9, 0.3, 0, -0.9, 0, 0, -0.2, 0.2));
        add("serious_slap", k(0, guard), k(5, -1.6, 1.2, 1.4, -0.6, 0.3, 0, 0.8, 0.2, -0.4, 0.4),
                k(8, -1.6, -1.0, 0.2, 0.4, 0, -0.3, -0.8, 0.2, 0.4, -0.4), k(18, -1.6, -1.0, 0.2, 0.4, 0, -0.3, -0.8, 0.2, 0.4, -0.4));
        add("serious_sneeze", k(0, guard), k(13, 0.5, 0, 0.7, 0.5, 0, -0.7, 0, 0, 0, 0),
                k(17, -1.0, -0.6, 0, -1.0, 0.6, 0, 0, 1, -0.2, 0.2), k(30, -1.0, -0.6, 0, -1.0, 0.6, 0, 0, 1, -0.2, 0.2));
        add("serious_trashcan", k(0, guard), k(7, -3.4, 0, 0.3, -1.2, 0.3, 0, 0.6, 0, -0.4, 0.4),
                k(10, -0.8, 0, 0, 0.5, 0, -0.3, -0.6, 0.4, 0.4, -0.4), k(18, -0.8, 0, 0, 0.5, 0, -0.3, -0.6, 0.4, 0.4, -0.4));
        double[] wide = {0.2, 0, 1.4, 0.2, 0, -1.4, 0, 0, -0.2, 0.2};
        double[] squatPose = {0.8, 0, 0.3, 0.8, 0, -0.3, 0, 1, -0.2, 0.2};
        double[] high = {-3.0, 0, 0.5, -3.0, 0, -0.5, 0, 0, -0.2, 0.2};
        double[] kg = {-1.0, -0.35, 0, -1.2, 0.35, 0, 0.35, 0.15, -0.25, 0.3};
        double[] kjab = {-1.65, -0.1, 0, -1.0, 0.5, 0, -0.55, 0.2, 0.35, -0.45};
        double[] kcross = {-1.0, -0.5, 0, -1.65, 0.1, 0, 0.55, 0.2, -0.45, 0.35};
        double[] hook = {-1.5, -1.0, 0.3, -0.9, 0.4, 0, -0.8, 0.3, 0.4, -0.5};
        double[] chamber = {0.4, 0, 0.8, -0.6, 0, -0.5, 0.5, 0.2, 0.9, 0.0};
        double[] kickOut = {0.7, 0, 0.9, -0.5, 0, -0.7, -0.6, 0, -1.7, 0.25};
        double[] folded = {-1.25, -0.95, 0, -1.15, 0.95, 0, 0, 0, -0.15, 0.3};
        add("kj_m1_0", k(0, kg), k(1, chamber[0], -0.4, 0.2, -1.2, 0.35, 0, 0.5, 0.15, -0.25, 0.3), k(3, kjab), k(5, kjab), k(9, kg));
        add("kj_m1_1", k(0, kg), k(1, -1.0, -0.35, 0, 0.4, 0.4, -0.2, -0.5, 0.15, 0.3, -0.25), k(3, kcross), k(5, kcross), k(9, kg));
        add("kj_m1_2", k(0, kg), k(1, -0.2, 0.6, 0.9, -1.2, 0.35, 0, 0.8, 0.2, -0.3, 0.3), k(3, hook), k(5, hook), k(9, kg));
        add("kj_m1_3", k(0, kg), k(4, chamber), k(6, kickOut), k(9, kickOut), k(16, kg));
        add("kj_recover", k(0, kjab), k(6, kg));
        add("ravage", k(0, kg), k(3, -0.3, 0, 0.5, -0.3, 0, -0.5, 0, 0.6, -0.9, 0.9), k(7, 0.9, 0, 0.4, 0.9, 0, -0.4, 0, 0.6, 0.9, -0.9),
                k(10, -1.6, 0.35, 0, -1.6, -0.35, 0, 0, 0.3, 0.3, -0.3), k(12, kjab), k(15, hook), k(17, kcross), k(20, chamber),
                k(22, kjab), k(25, hook), k(27, kcross), k(32, chamber), k(36, kickOut), k(40, kickOut), k(46, kg));
        add("swift_sweep", k(0, kg), k(3, 0.6, 0, 0.9, -0.8, 0, -0.3, 0.9, 1, -0.4, 0.3), k(5, 0.2, 0, 1.2, -0.5, 0, -0.9, -0.4, 1, -1.55, 0.4),
                k(7, -0.5, 0, 0.8, 0.5, 0, -1.0, -1.1, 1, -1.55, 0.4), k(11, chamber), k(14, kickOut), k(17, kickOut), k(22, kg));
        add("collateral_ruin", k(0, kg), k(6, 0.5, 0, 0.7, 0.5, 0, -0.7, 0, 0.8, -0.3, 0.3), k(17, 0.8, 0, 0.9, 0.8, 0, -0.9, 0, 1, -0.4, 0.4),
                k(20, -1.55, -0.3, 0, -1.55, 0.3, 0, 0, 0.7, -0.8, 0.8), k(25, -1.55, -0.3, 0, -1.55, 0.3, 0, 0, 0.7, 0.8, -0.8),
                k(30, -1.55, -0.3, 0, -1.55, 0.3, 0, 0, 0.7, -0.8, 0.8), k(32, high), k(34, -0.4, 0, 0, -0.4, 0, 0, 0, 1, -0.3, 0.3),
                k(40, -0.4, 0, 0, -0.4, 0, 0, 0, 1, -0.3, 0.3), k(44, kg));
        add("spiraling_storm", k(0, kg), k(4, folded), k(40, folded));
        add("storm_counter", k(0, chamber), k(4, kjab), k(6, kg), k(9, kcross), k(11, kg),
                k(14, -1.55, -0.2, 0, -1.55, 0.2, 0, 0, 0.3, -0.3, 0.3), k(18, -1.55, -0.2, 0, -1.55, 0.2, 0, 1.2, 0.3, 0.4, -0.4),
                k(22, -1.55, -0.2, 0, -1.55, 0.2, 0, -1.2, 0.3, -0.4, 0.4), k(26, -1.55, -0.2, 0, -1.55, 0.2, 0, 1.2, 0.3, 0.4, -0.4),
                k(31, high), k(33, punchR), k(36, kg));
        add("wall_combo", k(0, kg), k(5, chamber), k(8, -1.55, -0.2, 0, -1.55, 0.2, 0, 0, 0.3, 0.3, -0.3), k(16, kg),
                k(21, -1.4, 1.3, 1.4, -0.9, 0.4, 0, 0.9, 0.2, -0.4, 0.4), k(24, -1.5, -1.1, 0.2, 0.4, 0, -0.4, -0.9, 0.2, 0.4, -0.4), k(32, kg));
        add("stoic_bomb", k(0, kg), k(5, squatPose), k(10, 0.3, 0, 0.3, 0.3, 0, -0.3, 0, 0, 0.1, 0.4), k(16, folded),
                k(35, folded), k(40, -1.25, -0.95, 0, -1.15, 0.95, 0, 0, 0.3, -0.9, -0.3),
                k(62, -1.25, -0.95, 0, -1.15, 0.95, 0, 0, 0.3, -0.9, -0.3),
                k(66, -0.4, 0, 0.3, -0.4, 0, -0.3, 0, 1, -0.6, 0.4), k(76, kg));
        add("dropkick", k(0, kg), k(3, 0.8, 0, 0.3, 0.8, 0, -0.3, 0, 0.8, -0.8, 0.8), k(8, 0.9, 0, 0.3, 0.9, 0, -0.3, 0, 0.8, 0.9, -0.9),
                k(14, 0.9, 0, 0.3, 0.9, 0, -0.3, 0, 0.8, -0.9, 0.9), k(33, kg));
        add("dropkick_combo", k(0, kg), k(2, kjab), k(5, kg), k(9, -0.5, 0, 0.7, -0.5, 0, -0.7, -0.5, 0, -1.6, 0.3),
                k(14, squatPose), k(19, 0.5, 0, 0.9, 0.5, 0, -0.9, 0, 0.6, -0.9, -0.9),
                k(23, 0.7, 0, 1.0, 0.7, 0, -1.0, 0, 0, -1.65, -1.65), k(29, 0.7, 0, 1.0, 0.7, 0, -1.0, 0, 0, -1.65, -1.65), k(34, kg));
        add("five_seasons", k(0, folded), k(12, folded), k(16, high), k(26, punchR), k(30, high), k(40, punchL), k(44, high),
                k(54, punchR), k(58, high), k(68, punchL), k(72, high), k(78, high), k(82, -0.6, 0, 0, -0.6, 0, 0, 0, 0.4, 0.2, -0.2), k(100, kg));
        add("flex_works", k(0, kg), k(4, -1.3, 0.2, 0, -1.3, -0.2, 0, 0, 0, 0, 0), k(6, clasp), k(10, -1.3, 0.2, 0, -1.3, -0.2, 0, 0, 0, 0, 0),
                k(12, clasp), k(16, -1.3, 0.2, 0, -1.3, -0.2, 0, 0, 0, 0, 0), k(18, clasp), k(24, wide),
                k(32, -3.0, 0, 0.3, 0.2, 0, -1.3, 0.9, 0, -0.6, 0.2), k(40, 0.2, 0, 1.3, -3.0, 0, -0.3, -0.9, 0, 0.2, -0.6),
                k(48, wide), k(52, 0.2, 0, 1.4, 0.2, 0, -1.4, 1.4, 0, -0.7, 0.7), k(58, 0.2, 0, 1.4, 0.2, 0, -1.4, -1.4, 0, 0.7, -0.7),
                k(62, kg), k(66, kjab), k(74, kcross), k(82, kickOut), k(90, hook), k(98, punchL), k(106, kickOut),
                k(114, pullBack), k(132, pullBack), k(135, punchR), k(146, punchR), k(154, kg));
        double[] low = {0.25, 0, 0.25, 0.25, 0, -0.25, 0, 0, -0.15, 0.15};
        double[] fistUp = {-1.6, -0.7, 0, 0.2, 0, -0.3, 0.2, 0, -0.15, 0.15};
        double[] open = {0.3, 0, 1.55, 0.3, 0, -1.55, 0, 0, -0.3, 0.3};
        double[] crossed = {-1.25, -0.95, 0, -1.15, 0.95, 0, 0, 0, -0.15, 0.3};
        add("kj_awaken", k(0, low), k(28, low), k(36, fistUp), k(46, fistUp), k(52, crossed), k(56, crossed),
                k(60, open), k(74, open), k(80, low));
        double[] kneel = {-0.2, -0.3, 0.2, -0.9, 0.3, 0, 0, 1, -1.5, 0.3};
        double[] wind = {-3.0, 0, 0.3, -0.5, 0.3, 0, -0.5, 0.4, -0.9, 0.3};
        double[] floor = {-0.35, -0.2, 0, 0.6, 0, -0.5, 0.4, 1, -1.4, 0.4};
        double[] curl = {-1.5, -1.0, 0, -1.3, 1.0, 0, 0, 1, -0.9, -0.6};
        double[] burst = {0.5, 0, 1.7, 0.5, 0, -1.7, 0, 0, -0.45, 0.45};
        double[] knuckles = {-1.2, -0.85, 0, -1.2, 0.85, 0, 0.15, 0, -0.2, 0.2};
        double[] squat = {0.8, 0, 0.3, 0.8, 0, -0.3, 0, 1, -0.2, 0.2};
        double[] rise = {-3.1, 0, 0.1, 0.4, 0, -0.3, 0, 0, 0.1, 0.5};
        add("time_jump", k(0, guard), k(6, squat), k(11, squat), k(14, rise), k(30, rise));
        add("time_dive", k(0, -3.1, 0, 0, -0.5, 0, -0.8, 0, 0, -0.8, 0.3),
                k(5, -0.3, 0, 0, 0.9, 0, -0.6, -0.4, 0.3, -1.0, 0.4), k(60, -0.3, 0, 0, 0.9, 0, -0.6, -0.4, 0.3, -1.0, 0.4));
        double[] slam = {-0.6, 0, 0, 0.9, 0, -0.9, -0.3, 1, -0.6, 0.4};
        add("time_land", k(0, slam), k(24, slam), k(36, -3.0, 0, 0.5, -3.0, 0, -0.5, 0, 0, 0, 0),
                k(56, -3.0, 0, 0.5, -3.0, 0, -0.5, 0, 0, 0, 0));
    }

    static {   // Lam Trieu: open-palm stance, turning dodges, throws and heel drops
        add("tide_m1_0", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(1, -0.9, -0.5, 0.1, -1.4, 1, -0.6, 0.6, 0.25, -0.35, 0.35),
                k(3, -0.7, -0.3, 0, -1.6, -0.5, -0.1, -0.35, 0.25, -0.3, 0.45),
                k(5, -0.7, -0.3, 0, -1.6, -0.5, -0.1, -0.35, 0.25, -0.3, 0.45),
                k(8, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_m1_1", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(1, 0.35, 0, 0.5, -1.2, 0.4, 0, 0.7, 0.3, -0.35, 0.4),
                k(3, -1.65, 0.05, 0, -0.5, 0.3, -0.7, -0.65, 0.3, 0.45, -0.5),
                k(5, -1.65, 0.05, 0, -0.5, 0.3, -0.7, -0.65, 0.3, 0.45, -0.5),
                k(8, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_m1_2", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(2, -1.5, -0.9, 0, -1, 0.5, 0, 0.6, 0.2, -0.2, 0.2),
                k(4, -1.55, 1.1, 1.2, -0.9, 0.4, 0, 0, 0.2, 0.1, -0.2),
                k(7, -1.55, 1.1, 1.2, -0.9, 0.4, 0, 0, 0.2, 0.1, -0.2),
                k(10, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_m1_3", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(3, 0.6, 0, 0.5, 0.6, 0, -0.5, 0, 0.65, -0.6, 0.55),
                k(5, -1.6, -0.2, 0, -1.6, 0.2, 0, 0, 0.4, -0.9, 0.75),
                k(10, -1.6, -0.2, 0, -1.6, 0.2, 0, 0, 0.4, -0.9, 0.75),
                k(13, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_recover", k(0, -1.6, -0.2, 0, -1.6, 0.2, 0, 0, 0.4, -0.9, 0.75),
                k(6, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_breaker", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(6, 0.3, 0, 0.5, -1.3, 0.3, 0, 0.8, 0.45, -0.5, 0.5),
                k(9, -0.9, 0, 0, -0.4, 0.2, -0.5, -0.5, 0.55, 0.4, -0.5),
                k(12, -0.6, 0, 0.3, 0.4, 0, -0.5, -0.6, 0.3, -0.4, 0.4),
                k(14, -0.3, 0, 0.4, -2, 0.15, 0, 0.6, 0.15, -0.45, 0.4),
                k(18, -1.5, -1.35, 0, -0.8, 0.4, 0, -0.8, 0.3, 0.45, -0.45),
                k(23, -2.5, 0, 0.3, 0.2, 0, -0.6, -0.4, 0, -0.2, 0.2),
                k(28, -1.6, -0.4, 0, -1.6, 0.4, 0, 0, 0, -1.6, 0.35),
                k(31, 0.6, 0, 0.5, 0.6, 0, -0.5, 0, 0.65, -0.6, 0.55),
                k(34, -1.6, -0.2, 0, -1.6, 0.2, 0, 0, 0.4, -0.9, 0.75),
                k(40, -1.6, -0.2, 0, -1.6, 0.2, 0, 0, 0.4, -0.9, 0.75));
        add("tide_undertow", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(3, -1.6, 0.25, 0, -1.6, -0.25, 0, 0, 0.35, -0.55, 0.5),
                k(7, -0.9, -0.35, 0, -0.9, 0.35, 0, 0, 0.8, -0.5, 0.4),
                k(12, -2.9, -0.35, 0, -2.7, 0.5, 0, 0.7, 0.35, -0.2, 0.2),
                k(17, -0.5, -0.4, 0, -0.5, 0.4, 0, -0.3, 1, -0.7, 0.6),
                k(28, -0.5, -0.4, 0, -0.5, 0.4, 0, -0.3, 1, -0.7, 0.6),
                k(34, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_slip", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(4, -0.4, 0.2, 0.9, -1.7, 0.7, 0, -0.5, 0.45, 0.3, -0.4),
                k(14, -1.7, -0.7, 0, -0.4, -0.2, -0.9, 0.5, 0.45, -0.4, 0.3),
                k(24, -0.4, 0.2, 0.9, -1.7, 0.7, 0, -0.5, 0.45, 0.3, -0.4),
                k(30, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_riposte", k(0, -1.7, -0.7, 0, -0.4, -0.2, -0.9, 0.5, 0.45, -0.4, 0.3),
                k(6, -1.5, -1.4, 0, -0.4, 0, -0.8, 0.8, 0.3, -0.3, 0.3),
                k(10, -1.65, 0, 0, -0.5, 0.3, -0.6, -0.6, 0.3, 0.4, -0.5),
                k(16, 0.8, 0, 0.4, 0.8, 0, -0.4, 0, 1, -0.2, 0.2),
                k(22, -3, -0.3, 0, -3, 0.3, 0, 0, 0, 0.3, 0.4),
                k(26, -0.6, -0.3, 0, -0.6, 0.3, 0, 0, 0.9, -0.8, 0.6),
                k(34, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_surf", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(3, -0.2, 0, 0.3, -0.9, 0.3, -0.9, 0.5, 1, -0.3, 0.5),
                k(5, -0.3, 0, 0.9, -0.9, 0, -1, -0.6, 1, -1.55, 0.5),
                k(10, -0.3, 0, 0.9, -0.9, 0, -1, -0.6, 1, -1.55, 0.5),
                k(13, 0.7, 0, 0.4, -0.8, 0.4, 0, 0.4, 0.8, -0.4, 0.4),
                k(16, -3, 0, 0.2, 0.3, 0, -0.5, -0.3, 0, -1.7, 0.3),
                k(26, -3, 0, 0.2, 0.3, 0, -0.5, -0.3, 0, -1.7, 0.3),
                k(32, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_leviathan", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(6, 0.5, 0, 0.2, -0.6, 0.9, 0, 1, 0.5, -0.5, 0.5),
                k(18, 0.5, 0, 0.2, -0.6, 0.9, 0, 1, 0.5, -0.5, 0.5),
                k(22, -1.55, -0.2, 0, -1.55, 0.2, 0, -0.1, 0.45, -0.9, 0.8),
                k(38, -1.55, -0.2, 0, -1.55, 0.2, 0, -0.1, 0.45, -0.9, 0.8),
                k(44, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_maelstrom", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(6, 0.8, 0, 0.4, 0.8, 0, -0.4, 0, 1, -0.2, 0.2),
                k(12, 0, 0, 1.65, 0, 0, -1.65, 0, 0, -0.3, 0.6),
                k(34, 0, 0, 1.65, 0, 0, -1.65, 0, 0, -0.3, 0.6),
                k(38, -0.3, -0.2, 0, 0.7, 0, -0.6, 0.3, 1, -1.4, 0.4),
                k(50, -0.3, -0.2, 0, 0.7, 0, -0.6, 0.3, 1, -1.4, 0.4),
                k(56, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_blitz", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(4, -1.65, 0, 0, 0.4, 0, -0.4, -0.6, 0.2, 0.4, -0.5),
                k(8, 0.4, 0, 0.4, -1.65, 0, 0, 0.6, 0.2, -0.5, 0.4),
                k(12, 0, 0, 1.65, 0, 0, -1.65, 0, 0, -0.3, 0.6),
                k(16, -0.7, 0, 0, -0.7, 0, 0, 0.3, 0.9, -0.4, 0.3),
                k(20, -0.4, 0, 0.5, -2.2, 0.1, 0, 0.5, 0.1, -0.3, 0.3),
                k(24, -1.5, -1.4, 0, -0.6, 0.3, 0, -0.9, 0.3, 0.5, -0.4),
                k(28, -0.9, 0, 0.7, -0.9, 0, -0.7, 0, 0, -1.7, 0.4),
                k(31, 0.3, 0, 1, 0.3, 0, -1, 0, 0, -2.7, 0.3),
                k(34, -0.6, 0, 0.6, -0.6, 0, -0.6, 0, 0.6, -0.6, 0.7),
                k(42, -0.6, 0, 0.6, -0.6, 0, -0.6, 0, 0.6, -0.6, 0.7));
        add("tide_abyss", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(7, 0.8, 0, 0.4, 0.8, 0, -0.4, 0, 1, -0.2, 0.2),
                k(11, -3.1, 0, 0.15, -3.1, 0, -0.15, 0, 0, -0.6, 0.3),
                k(22, -1.2, -0.6, 0, -1.2, 0.6, 0, 0, 0.6, -1.5, -1.2),
                k(27, -3.2, -0.25, 0, -3.2, 0.25, 0, 0, 0, 0.4, 0.5),
                k(31, -0.55, -0.3, 0, -0.55, 0.3, 0, 0, 1, -1, 0.7),
                k(56, -0.55, -0.3, 0, -0.55, 0.3, 0, 0, 1, -1, 0.7),
                k(62, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_awaken", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(18, -0.35, -0.15, 0, 0.2, 0, -0.25, 0, 1, -1.5, 0.3),
                k(46, -0.35, -0.15, 0, 0.2, 0, -0.25, 0, 1, -1.5, 0.3),
                k(60, -1.25, -0.75, 0, -1.25, 0.75, 0, 0, 0, 0, 0),
                k(100, -1, -0.2, 0.8, -1, 0.2, -0.8, 0, 0.1, -0.2, 0.2),
                k(136, -1.7, -1, 0, -1.5, 1, 0, 0, 0.9, -0.5, -0.2),
                k(142, 0.4, 0, 1.8, 0.4, 0, -1.8, 0, 0, -0.4, 0.4),
                k(170, 0.4, 0, 1.8, 0.4, 0, -1.8, 0, 0, -0.4, 0.4),
                k(188, -0.2, 0, 0.5, -2.9, 0, -0.3, 0, 0, -0.3, 0.3),
                k(204, -0.2, 0, 0.5, -2.9, 0, -0.3, 0, 0, -0.3, 0.3),
                k(216, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_rise", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(6, -1.7, -1, 0, -1.5, 1, 0, 0, 0.9, -0.5, -0.2),
                k(28, -1.7, -1, 0, -1.5, 1, 0, 0, 0.9, -0.5, -0.2),
                k(32, 0.4, 0, 1.8, 0.4, 0, -1.8, 0, 0, -0.4, 0.4),
                k(40, 0.4, 0, 1.8, 0.4, 0, -1.8, 0, 0, -0.4, 0.4));
        add("tide_dodge", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(3, -0.4, 0.5, 0.7, -0.4, -0.5, -0.7, 0, 0.5, -0.5, 0.5),
                k(8, -0.4, 0.5, 0.7, -0.4, -0.5, -0.7, 0, 0.5, -0.5, 0.5),
                k(10, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35));
        add("tide_stomp", k(0, -1.05, -0.55, 0.15, -0.35, 0.25, -0.55, 0.5, 0.3, -0.4, 0.35),
                k(8, 0.8, 0, 0.4, 0.8, 0, -0.4, 0, 1, -0.2, 0.2),
                k(12, 0.9, 0, 0.4, 0.9, 0, -0.4, 0, 0, -1.2, 0.6),
                k(22, -0.5, 0, 1.2, -0.5, 0, -1.2, 0, 0, -1.8, 0.2),
                k(26, 0.2, 0, 1, 0.2, 0, -1, 0, 0.8, -0.5, 0.9),
                k(40, 0.2, 0, 1, 0.2, 0, -1, 0, 0.8, -0.5, 0.9));
    }

    private static int duration(String id) { return Math.round(baseDuration(id) * Timing.of(id)); }

    private static int baseDuration(String id) {
        if (id.equals("consecutive_punches")) return 34;
        if (id.equals("omni_directional_punch")) return 76;
        Key[] k = ANIMS.get(id);
        return k == null ? 0 : (int) k[k.length - 1].t() + 4;
    }

    private static final Map<Integer, Integer> KJ = new HashMap<>();        // entity id -> ticks left
    private static final Map<Integer, int[]> TIDE = new HashMap<>();        // entity id -> {springtide, ticks left}

    /** null = not drawn as Lam Trieu; otherwise whether in Springtide. */
    public static Boolean tideLook(int entityId) {
        int[] v = TIDE.get(entityId);
        return v == null ? null : v[0] == 1;
    }
    private static final Map<Integer, Float> LAST_AIR = new HashMap<>();

    private static final Map<Integer, Integer> BLOCK = new HashMap<>();     // entity id -> ticks left

    public static void start(int entityId, String id) {
        if (id.equals("flex_domain")) {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            net.minecraft.world.entity.Entity caster = level == null ? null : level.getEntity(entityId);
            if (caster != null) DomainRenderer.open(caster, Math.round(134 * com.saitama.tsb.combat.Timing.of("flex_works")));
            return;
        }
        if (id.startsWith("tide_look")) {
            if (id.equals("tide_look_off")) TIDE.remove(entityId);
            else TIDE.put(entityId, new int[]{id.equals("tide_look_wild") ? 1 : 0, 45});
            return;
        }
        if (id.equals("kj_stance")) { KJ.put(entityId, 45); return; }
        var me = net.minecraft.client.Minecraft.getInstance().player;
        if (me != null && me.getId() == entityId) UltTitle.animation(id);
        if (id.equals("kj_block")) { BLOCK.put(entityId, 8); ACTIVE.remove(entityId); return; }
        if (id.equals("kj_block_end")) { BLOCK.remove(entityId); return; }
        int dur = duration(id);
        if (dur <= 0) return;
        Playing pl = new Playing(id);
        pl.life = dur;
        ACTIVE.put(entityId, pl);
        if (CutsceneDirector.start(id, entityId)) return;
        Minecraft mc = Minecraft.getInstance();
        boolean cinematic = id.equals("table_flip") || id.equals("serious_punch")
                || id.equals("omni_directional_punch") || id.startsWith("time_")
                || id.equals("stoic_bomb") || id.equals("dropkick") || id.equals("five_seasons") || id.equals("flex_works") || id.equals("dropkick_combo");
        if (cinematic && mc.player != null && mc.player.getId() == entityId
                && SaitamaConfig.I.autoThirdPerson && SaitamaConfig.I.enableCameraEffects) {
            if (previous == null && mc.options.getCameraType().isFirstPerson()) {
                previous = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            if (previous != null) thirdPersonTicks = dur + 6;
        }
    }

    public static void tick() {
        ACTIVE.values().removeIf(p -> --p.life <= 0);
        KJ.replaceAll((id, t) -> t - 1);
        KJ.values().removeIf(t -> t <= 0);
        BLOCK.replaceAll((id, t) -> t - 1);
        BLOCK.values().removeIf(t -> t <= 0);
        TIDE.values().removeIf(v -> --v[1] <= 0);
        if (previous != null && !CutsceneDirector.active() && --thirdPersonTicks <= 0) {
            Minecraft.getInstance().options.setCameraType(previous);
            previous = null;
        }
    }

    public static void reset() {
        ACTIVE.clear();
        KJ.clear();
        TIDE.clear();
        BLOCK.clear();
        LAST_AIR.clear();
        if (previous != null) Minecraft.getInstance().options.setCameraType(previous);
        previous = null;
    }

    /** Called from the model mixin after vanilla has posed the model. */
    public static void apply(HumanoidModel<?> m, LivingEntity entity, float age) {
        Playing pl = ACTIVE.get(entity.getId());
        if (pl == null) {
            if (BLOCK.containsKey(entity.getId())) {          // forearms crossed in front of the face
                m.rightArm.xRot = -1.55f; m.rightArm.yRot = -0.85f; m.rightArm.zRot = 0.1f;
                m.leftArm.xRot = -1.7f; m.leftArm.yRot = 0.85f; m.leftArm.zRot = -0.1f;
                m.rightLeg.xRot = -0.2f; m.leftLeg.xRot = 0.3f;
                return;
            }
            if (KJ.containsKey(entity.getId())) locomotion(m, entity, age);
            else if (TIDE.containsKey(entity.getId())) tideLocomotion(m, entity, age);
            return;
        }
        if (Float.isNaN(pl.start)) pl.start = age;
        float t = Math.max(0, age - pl.start);
        int dur = duration(pl.id);
        if (t >= dur) return;
        float[] p = sample(pl.id, t / Timing.of(pl.id));
        float w = Mth.clamp(Math.min(t / 2f + 0.3f, (dur - t) / 4f), 0f, 1f);

        m.rightArm.xRot = Mth.lerp(w, m.rightArm.xRot, p[0]);
        m.rightArm.yRot = Mth.lerp(w, m.rightArm.yRot, p[1]);
        m.rightArm.zRot = Mth.lerp(w, m.rightArm.zRot, p[2]);
        m.leftArm.xRot = Mth.lerp(w, m.leftArm.xRot, p[3]);
        m.leftArm.yRot = Mth.lerp(w, m.leftArm.yRot, p[4]);
        m.leftArm.zRot = Mth.lerp(w, m.leftArm.zRot, p[5]);
        m.rightLeg.xRot = Mth.lerp(w, m.rightLeg.xRot, p[8]);
        m.leftLeg.xRot = Mth.lerp(w, m.leftLeg.xRot, p[9]);
        float yaw = p[6] * w, crouch = p[7] * w;
        m.body.yRot = yaw;
        m.rightArm.z = Mth.sin(yaw) * 5f;
        m.rightArm.x = -Mth.cos(yaw) * 5f;
        m.leftArm.z = -Mth.sin(yaw) * 5f;
        m.leftArm.x = Mth.cos(yaw) * 5f;
        if (crouch > 0.01f) {   // same offsets as vanilla sneaking, scaled
            m.body.xRot = 0.5f * crouch;
            m.body.y += 3.2f * crouch;
            m.head.y += 4.2f * crouch;
            m.rightArm.y += 3.2f * crouch;
            m.leftArm.y += 3.2f * crouch;
            m.rightLeg.z += 4f * crouch;
            m.leftLeg.z += 4f * crouch;
        }
        m.hat.copyFrom(m.head);
    }

    /** KJ idle, walk, run, jump, fall and landing poses layered over vanilla movement. */
    private static void locomotion(HumanoidModel<?> m, LivingEntity e, float age) {
        if (e.isUsingItem() || e.isPassenger() || e.isSwimming() || e.isFallFlying() || e.isShiftKeyDown()
                || !e.getMainHandItem().isEmpty()) return;          // never fight item / blocking poses
        int id = e.getId();
        if (!e.onGround()) {
            LAST_AIR.put(id, age);
            boolean rising = e.getY() > e.yo;
            m.rightArm.zRot += rising ? 0.5f : 1.1f;
            m.leftArm.zRot -= rising ? 0.5f : 1.1f;
            m.rightLeg.xRot = rising ? -0.7f : 0.25f;
            m.leftLeg.xRot = rising ? 0.35f : -0.25f;
            return;
        }
        float landed = age - LAST_AIR.getOrDefault(id, -100f);
        float speed = Math.min(1f, e.walkAnimation.speed());
        if (landed >= 0 && landed < 6) {                             // landing: absorb the impact
            float f = 1 - landed / 6f;
            m.rightArm.zRot += 0.6f * f;
            m.leftArm.zRot -= 0.6f * f;
            m.rightLeg.xRot -= 0.5f * f;
            m.leftLeg.xRot += 0.5f * f;
        } else if (e.isSprinting()) {                                // run: arms swept back
            m.rightArm.xRot = 1.1f;
            m.leftArm.xRot = 1.1f;
            m.rightArm.zRot = 0.3f;
            m.leftArm.zRot = -0.3f;
        } else {                                                     // idle guard, relaxing while walking
            float g = 1 - speed;
            float breathe = net.minecraft.util.Mth.sin(age * 0.12f) * 0.05f;
            m.rightArm.xRot = m.rightArm.xRot * speed + (-0.95f + breathe) * g;
            m.leftArm.xRot = m.leftArm.xRot * speed + (-1.15f - breathe) * g;
            m.rightArm.yRot = -0.3f * g;
            m.leftArm.yRot = 0.3f * g;
            m.body.yRot = 0.25f * g;
        }
    }

    /** Lam Trieu's own idle, run and air poses. */
    private static void tideLocomotion(HumanoidModel<?> m, LivingEntity e, float age) {
        if (e.isUsingItem() || e.isPassenger() || e.isSwimming() || e.isFallFlying() || e.isShiftKeyDown()
                || !e.getMainHandItem().isEmpty()) return;
        float breathe = Mth.sin(age * 0.09f);
        if (!e.onGround()) {                                         // airborne: one knee up, arms spread
            m.rightArm.zRot += 0.9f;
            m.leftArm.zRot -= 0.9f;
            m.rightLeg.xRot = -1.0f;
            m.leftLeg.xRot = 0.3f;
        } else if (e.isSprinting()) {                                // skimming run: lead hand low, rear hand trailing
            m.rightArm.xRot = -0.55f + breathe * 0.08f;
            m.rightArm.yRot = -0.45f;
            m.leftArm.xRot = 1.35f;
            m.leftArm.zRot = -0.5f;
        } else {                                                     // flowing open-palm guard
            float g = 1 - Math.min(1f, e.walkAnimation.speed());
            m.rightArm.xRot = Mth.lerp(g, m.rightArm.xRot, -1.05f + breathe * 0.09f);
            m.rightArm.yRot = -0.55f * g;
            m.leftArm.xRot = Mth.lerp(g, m.leftArm.xRot, -0.35f - breathe * 0.06f);
            m.leftArm.zRot = Mth.lerp(g, m.leftArm.zRot, -0.55f);
            m.body.yRot = 0.35f * g;
            m.rightLeg.xRot -= 0.3f * g;
            m.leftLeg.xRot += 0.3f * g;
        }
    }

    // whole-body motion {tick, spin degrees, forward lean degrees, height}: what arms and legs alone cannot show
    private static final Map<String, float[][]> BODY = Map.ofEntries(
            Map.entry("omni_directional_punch", new float[][]{{0, 0, 0, 0}, {52, 0, 0, 0}, {60, 0, -22, 0.2f}, {63, 0, 48, 0}, {70, 0, 34, 0}, {76, 0, 0, 0}}),
            Map.entry("tide_m1_2", new float[][]{{0, 0, 0, 0}, {5, 360, -6, 0.05f}, {10, 360, 0, 0}}),
            Map.entry("tide_m1_3", new float[][]{{0, 0, 0, 0}, {3, 0, -12, 0}, {5, 0, 24, -0.15f}, {10, 0, 20, -0.12f}, {13, 0, 0, 0}}),
            Map.entry("tide_breaker", new float[][]{{0, 0, 0, 0}, {9, 0, 14, -0.1f}, {14, 0, -8, 0}, {18, 0, 6, -0.05f}, {23, 360, -10, 0.15f}, {28, 360, -14, 0.2f}, {31, 360, 8, -0.15f}, {34, 360, 22, -0.12f}, {40, 360, 14, 0}, {44, 360, 0, 0}}),
            Map.entry("tide_undertow", new float[][]{{0, 0, 0, 0}, {7, 0, 24, -0.25f}, {12, 180, -14, 0.05f}, {17, 180, 46, -0.3f}, {28, 180, 40, -0.3f}, {34, 360, 0, 0}}),
            Map.entry("tide_slip", new float[][]{{0, 0, 0, 0}, {4, -25, -18, -0.05f}, {14, 25, -12, -0.15f}, {24, -20, -16, -0.05f}, {30, 0, 0, 0}}),
            Map.entry("tide_riposte", new float[][]{{0, 0, 0, 0}, {6, 360, 0, 0}, {10, 360, 10, 0}, {16, 360, 0, -0.3f}, {22, 360, -18, 0.35f}, {26, 360, 36, -0.2f}, {34, 360, 0, 0}}),
            Map.entry("tide_surf", new float[][]{{0, 0, 0, 0}, {3, 0, 10, -0.55f}, {10, 360, 10, -0.55f}, {13, 360, 14, -0.35f}, {17, 360, -16, 0.7f}, {24, 360, -10, 0.6f}, {31, 360, 0, 0}}),
            Map.entry("tide_leviathan", new float[][]{{0, 0, 0, 0}, {8, -35, -8, -0.1f}, {18, -45, -12, -0.15f}, {22, 10, 24, -0.1f}, {38, 6, 18, -0.1f}, {44, 0, 0, 0}}),
            Map.entry("tide_maelstrom", new float[][]{{0, 0, 0, 0}, {6, 0, 10, -0.3f}, {14, 240, -6, 1.1f}, {32, 1440, -4, 1.2f}, {38, 1440, 30, -0.35f}, {50, 1440, 22, -0.3f}, {56, 1440, 0, 0}}),
            Map.entry("tide_blitz", new float[][]{{0, 0, 0, 0}, {4, 0, 14, 0}, {12, 360, 0, 0.15f}, {16, 360, 20, -0.35f}, {20, 360, -10, 0.1f}, {28, 720, -12, 0.25f}, {31, 720, -30, 0.6f}, {34, 720, 32, -0.25f}, {42, 720, 0, 0}}),
            Map.entry("tide_abyss", new float[][]{{0, 0, 0, 0}, {7, 0, 14, -0.3f}, {12, 0, -8, 0.6f}, {24, 0, 360, 0.9f}, {28, 0, 345, 0.9f}, {31, 0, 395, -0.35f}, {56, 0, 390, -0.3f}, {62, 0, 360, 0}}),
            Map.entry("tide_awaken", new float[][]{{0, 0, 0, 0}, {18, 0, 14, -0.1f}, {46, 0, 14, -0.1f}, {60, 0, 0, 0.1f}, {136, 0, 8, 1}, {142, 0, -16, 1.35f}, {170, 0, -10, 1.1f}, {188, 0, 0, 0}, {216, 0, 0, 0}}),
            Map.entry("tide_rise", new float[][]{{0, 0, 0, 0}, {6, 0, 26, -0.4f}, {28, 0, 26, -0.4f}, {32, 720, -16, 0.5f}, {40, 720, -8, 0.3f}, {44, 720, 0, 0}}),
            Map.entry("tide_dodge", new float[][]{{0, 0, 0, 0}, {4, 180, -20, -0.2f}, {10, 360, 0, 0}}),
            Map.entry("tide_stomp", new float[][]{{0, 0, 0, 0}, {8, 0, 12, -0.35f}, {18, 0, -12, 0.5f}, {22, 0, -20, 0.6f}, {26, 0, 16, -0.3f}, {40, 0, 12, -0.25f}, {44, 0, 0, 0}}),
            Map.entry("kj_awaken", new float[][]{{0, 0, 0, 0}, {8, 0, 16, -0.05f}, {30, 0, 16, -0.05f}, {44, 0, 0, 0}, {55, 0, 20, -0.3f}, {60, 0, -18, 0.45f}, {74, 0, -14, 0.45f}, {80, 0, 0, 0}}),
            Map.entry("kj_m1_3", new float[][]{{0, 0, 0, 0}, {3, 120, -8, 0.05f}, {6, 360, -18, 0.1f}, {12, 360, 0, 0}}),
            Map.entry("ravage", new float[][]{{0, 0, 0, 0}, {5, 0, 35, -0.1f}, {10, 0, 5, 0}, {30, 0, 8, 0}, {36, 360, -20, 0.15f}, {44, 360, 0, 0}}),
            Map.entry("swift_sweep", new float[][]{{0, 0, 0, 0}, {3, 0, 18, -0.55f}, {10, 360, 18, -0.55f}, {14, 360, -28, 0.1f}, {20, 360, 0, 0}}),
            Map.entry("collateral_ruin", new float[][]{{0, 0, 0, 0}, {16, 0, 22, -0.2f}, {20, 0, 40, -0.1f}, {31, 0, 40, -0.1f}, {34, 0, 25, -0.3f}, {42, 0, 0, 0}}),
            Map.entry("storm_counter", new float[][]{{0, 0, 0, 0}, {14, 0, 0, 0}, {30, 1080, 6, 0}, {33, 1080, 25, 0}, {36, 1080, 0, 0}}),
            Map.entry("stoic_bomb", new float[][]{{0, 0, 0, 0}, {16, 0, 0, 0}, {26, 0, -6, 0.1f}, {36, 0, 0, 0}, {40, 0, -28, 0}, {62, 0, -28, 0}, {66, 0, 20, -0.35f}, {76, 0, 0, 0}}),
            Map.entry("dropkick", new float[][]{{0, 0, 0, 0}, {4, 0, 30, -0.1f}, {30, 0, 38, -0.1f}, {34, 0, 0, 0}}),
            Map.entry("dropkick_combo", new float[][]{{0, 0, 0, 0}, {2, 0, 18, 0}, {13, 0, 0, -0.3f}, {19, 0, -30, 0.3f}, {23, 0, -82, 0.45f}, {28, 0, -82, 0.45f}, {34, 0, -360, 0.6f}, {38, 0, -360, 0}}),
            Map.entry("five_seasons", new float[][]{{0, 0, 0, 0}, {12, 0, -10, 0.1f}, {28, 0, 16, 0}, {34, 0, -6, 0}, {42, 0, 16, 0}, {48, 0, -6, 0}, {56, 0, 16, 0}, {62, 0, -6, 0}, {70, 0, 16, 0}, {78, 0, -22, 0.15f}, {84, 0, 35, -0.1f}, {100, 0, 0, 0}}),
            Map.entry("flex_works", new float[][]{{0, 0, 0, 0}, {22, 0, 0, 0}, {28, 40, 0, 0.15f}, {32, -40, 0, 0}, {36, 40, 0, 0.15f}, {40, -40, 0, 0}, {44, 0, 0, 0}, {62, 1080, 0, 0.25f}, {66, 1080, 14, 0}, {82, 1080, -25, 0.3f}, {90, 1440, 8, 0}, {114, 1440, -12, 0}, {134, 1440, 28, -0.15f}, {154, 1440, 0, 0}}),
            Map.entry("table_flip", new float[][]{{0, 0, 0, 0}, {16, 0, 30, -0.3f}, {30, 0, 30, -0.3f}, {34, 0, -18, 0.1f}, {54, 0, 0, 0}}),
            Map.entry("serious_punch", new float[][]{{0, 0, 0, 0}, {20, -25, 6, -0.1f}, {31, -40, 6, -0.15f}, {33, 15, 24, -0.1f}, {60, 15, 24, -0.1f}, {64, 0, 0, 0}}));

    /** Rotates the whole player model. Returns true when a pose was pushed (the caller must pop it). */
    public static boolean transformBody(PoseStack pose, LivingEntity entity, float partial) {
        Playing pl = ACTIVE.get(entity.getId());
        float[][] keys = pl == null ? null : BODY.get(pl.id);
        if (keys == null) return false;
        float age = entity.tickCount + partial;
        if (Float.isNaN(pl.start)) pl.start = age;
        float t = Math.max(0, age - pl.start) / Timing.of(pl.id);
        float[] a = keys[0], b = keys[0];
        for (float[] key : keys) {
            b = key;
            if (key[0] >= t) break;
            a = key;
        }
        float f = b[0] <= a[0] ? 1f : Mth.clamp((t - a[0]) / (b[0] - a[0]), 0f, 1f);
        f = f * f * (3 - 2 * f);
        float spin = Mth.lerp(f, a[1], b[1]), lean = Mth.lerp(f, a[2], b[2]), lift = Mth.lerp(f, a[3], b[3]);
        float yaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        pose.pushPose();
        pose.translate(0, 0.9 + lift, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(lean));
        pose.mulPose(Axis.YP.rotationDegrees(-spin));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0, -0.9, 0);
        return true;
    }

    private static float[] sample(String id, float t) {
        if (id.equals("consecutive_punches") || (id.equals("omni_directional_punch") && t >= 22 && t < 58))
            return rush(t);
        if (id.equals("omni_directional_punch")) {
            Key[] keys = {k(0, 0.3, 0, 0.8, 0.3, 0, -0.8, 0, 1, -0.3, 0.3), k(18, 0.3, 0, 0.8, 0.3, 0, -0.8, 0, 1, -0.3, 0.3),
                    k(56, -2.4, 0, 0.3, -0.6, 0, -0.5, 0.4, 0.2, -0.5, 0.2), k(61, -3.3, 0, 0.35, -0.3, 0, -0.9, 0.8, 0.1, -0.9, 0.3),
                    k(63, -0.5, -0.2, 0, 0.9, 0, -0.6, -0.8, 0.5, 0.3, -0.7), k(72, -0.5, -0.2, 0, 0.9, 0, -0.6, -0.8, 0.5, 0.3, -0.7)};
            return between(keys, t);
        }
        return between(ANIMS.get(id), t);
    }

    private static float[] rush(float t) {
        float s = Mth.sin(t * Mth.PI / 2f);    // one full left+right cycle every 4 ticks
        float r = Math.max(0, s), l = Math.max(0, -s);
        return new float[]{-0.6f - r, -0.15f, 0, -0.6f - l, 0.15f, 0, (l - r) * 0.5f, 0.2f, 0.35f, -0.35f};
    }

    private static float[] between(Key[] keys, float t) {
        if (t <= keys[0].t()) return keys[0].p();
        for (int i = 1; i < keys.length; i++) {
            if (t > keys[i].t()) continue;
            float f = (t - keys[i - 1].t()) / (keys[i].t() - keys[i - 1].t());
            f = f * f * (3 - 2 * f);
            float[] out = new float[10];
            for (int j = 0; j < 10; j++) out[j] = Mth.lerp(f, keys[i - 1].p()[j], keys[i].p()[j]);
            return out;
        }
        return keys[keys.length - 1].p();
    }
}
