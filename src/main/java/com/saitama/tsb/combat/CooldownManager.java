package com.saitama.tsb.combat;

import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.config.SaitamaConfig;

public final class CooldownManager {
    public static boolean ready(AwakeningData d, String id, long now) {
        return now >= d.cooldownEnd.getOrDefault(id, 0L);
    }
    public static int remaining(AwakeningData d, String id, long now) {
        return (int) Math.max(0, d.cooldownEnd.getOrDefault(id, 0L) - now);
    }
    public static void start(AwakeningData d, String id, int baseTicks, long now) {
        int total = (int) Math.max(1, Math.round(baseTicks * SaitamaConfig.I.cooldownMultiplier));
        d.cooldownEnd.put(id, now + total);
        d.cooldownTotal.put(id, total);
        d.dirty = true;
    }
}
