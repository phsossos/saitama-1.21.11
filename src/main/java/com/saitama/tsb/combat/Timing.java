package com.saitama.tsb.combat;

import java.util.Map;

/**
 * Ultimate moves are played slower/longer. The same factor stretches the server timeline, the body
 * animation, the cutscene and the invulnerability, so they stay in step. Shared by client and server.
 */
public final class Timing {
    private static final Map<String, Float> STRETCH = Map.of(
            "table_flip", 2.5f, "serious_punch", 2.6f, "omni_directional_punch", 2.2f, "counter_strike", 3.2f,
            "stoic_bomb", 1.8f, "dropkick", 1.6f, "dropkick_combo", 2.8f, "five_seasons", 1.9f, "flex_works", 2.2f,
            "kj_awaken", 1.4f);

    public static float of(String id) { return STRETCH.getOrDefault(id, 1f); }
}
