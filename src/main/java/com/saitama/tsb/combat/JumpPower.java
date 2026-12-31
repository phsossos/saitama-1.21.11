package com.saitama.tsb.combat;

import com.saitama.tsb.config.SaitamaConfig;

/** Numbers of the charged jump, shared by the client (the jump) and the server (the landing). */
public final class JumpPower {
    public static final int TAP_TICKS = 4;          // released this fast = an ordinary jump
    public static final int FULL_TICKS = 20;        // one second fills the bar
    private static final double VANILLA_HEIGHT = 1.25;

    private JumpPower() {}

    /** Blocks reached by a full bar: grows with level up to 1000. */
    public static double maxHeight(int level) {
        double t = Math.max(0, Math.min(1, (level - 1) / 999.0));
        return SaitamaConfig.I.chargedJumpBaseHeight
                + (SaitamaConfig.I.chargedJumpMaxHeight - SaitamaConfig.I.chargedJumpBaseHeight) * t;
    }

    /** Blocks reached after holding jump for this many ticks. */
    public static double height(int level, int ticks) {
        double f = Math.max(0, Math.min(1, (ticks - TAP_TICKS) / (double) (FULL_TICKS - TAP_TICKS)));
        return VANILLA_HEIGHT + (maxHeight(level) - VANILLA_HEIGHT) * f;
    }

    /** Upward speed that peaks at the given height with vanilla gravity and drag. */
    public static double velocityFor(double height) {
        double low = 0.42, high = 6;
        for (int i = 0; i < 30; i++) {
            double mid = (low + high) / 2, reached = 0;
            for (double v = mid; v > 0; v = (v - 0.08) * 0.98) reached += v;
            if (reached < height) low = mid; else high = mid;
        }
        return low;
    }
}
