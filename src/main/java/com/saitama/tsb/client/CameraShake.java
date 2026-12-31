package com.saitama.tsb.client;

import com.saitama.tsb.config.SaitamaConfig;

import java.util.Random;

public final class CameraShake {
    private static float intensity; private static int ticks, total = 1;
    private static final Random R = new Random();

    public static void start(float i, int t) {
        SaitamaConfig c = SaitamaConfig.I;
        if (!c.enableScreenShake || !c.enableCameraEffects) return;
        float v = i * (float) c.cameraShakeIntensity;
        if (v >= intensity * ((float) ticks / total)) { intensity = Math.min(v, 4f); ticks = Math.min(t, 80); total = Math.max(1, ticks); }
    }
    public static void tick() { if (ticks > 0) ticks--; else intensity = 0; }
    public static boolean isActive() { return ticks > 0 && intensity > 0; }
    private static float amp() { return intensity * ((float) ticks / total) * 2.2f; }
    public static float yaw() { return (R.nextFloat() - 0.5f) * 2f * amp(); }
    public static float pitch() { return (R.nextFloat() - 0.5f) * 2f * amp(); }
}
