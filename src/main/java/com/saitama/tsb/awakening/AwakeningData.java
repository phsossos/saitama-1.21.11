package com.saitama.tsb.awakening;

import java.util.HashMap;
import java.util.Map;

public class AwakeningData {
    public boolean enabled, serious, readyAnnounced, dirty = true;
    public double awakening;
    public final Map<String, Long> cooldownEnd = new HashMap<>();
    public final Map<String, Integer> cooldownTotal = new HashMap<>();
    public long busyUntil, lastRequest, lastM1;
    public int combo;
    public long counterUntil = -1;
    public boolean kj;
    public boolean tide;            // playing Lam Trieu; 'serious' then means Springtide
    public long guardUntil = -1;    // Lam Trieu's Slipstream stance
    public long stormUntil = -1;
    public long blackFlashUntil = -1, wallComboReady;
    public long seriesUntil, flexUntil;
    public long cutsceneUntil, blockStart, blockReady;
    public boolean blocking, perfectArmed;
    public int seriesUsed;          // bit per 20 Series move already spent
    public double seriesDamage;

    public void reset() {
        serious = false; readyAnnounced = false; awakening = 0; combo = 0;
        counterUntil = -1; busyUntil = 0; stormUntil = -1; blackFlashUntil = -1; wallComboReady = 0; cutsceneUntil = 0; blockReady = 0; blocking = false; seriesUsed = 0; seriesDamage = 0; guardUntil = -1;
        cooldownEnd.clear(); cooldownTotal.clear(); dirty = true;
    }
}
