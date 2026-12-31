package com.saitama.tsb.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Registered through Forge so they appear (and can be rebound) in Options > Controls > Key Binds. */
public final class SaitamaKeyBindings {
    public static final String CATEGORY = "category.saitama_tsb";
    public static final KeyMapping[] SKILLS = {
            key("skill1", GLFW.GLFW_KEY_Z), key("skill2", GLFW.GLFW_KEY_X),
            key("skill3", GLFW.GLFW_KEY_C), key("skill4", GLFW.GLFW_KEY_V)};
    public static final KeyMapping SERIOUS = key("serious", GLFW.GLFW_KEY_G);
    public static final KeyMapping HUD = key("hud", GLFW.GLFW_KEY_B);
    public static final KeyMapping TIME = key("time_changer", GLFW.GLFW_KEY_R);

    public static final KeyMapping BLOCK = key("block", GLFW.GLFW_KEY_LEFT_ALT);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.saitama_tsb." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent e) {
        for (KeyMapping k : SKILLS) e.register(k);
        e.register(SERIOUS); e.register(HUD); e.register(TIME); e.register(BLOCK);
    }
}
