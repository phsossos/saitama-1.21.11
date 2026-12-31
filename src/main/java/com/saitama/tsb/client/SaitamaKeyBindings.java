package com.saitama.tsb.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.saitama.tsb.SaitamaTSB;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Fabric key mappings; players can rebind every action in Options > Controls. */
public final class SaitamaKeyBindings {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(SaitamaTSB.id("controls"));

    public static final KeyMapping[] SKILLS = {
            key("skill1", GLFW.GLFW_KEY_Z), key("skill2", GLFW.GLFW_KEY_X),
            key("skill3", GLFW.GLFW_KEY_C), key("skill4", GLFW.GLFW_KEY_V)};
    public static final KeyMapping SERIOUS = key("serious", GLFW.GLFW_KEY_G);
    public static final KeyMapping HUD = key("hud", GLFW.GLFW_KEY_B);
    public static final KeyMapping TIME = key("time_changer", GLFW.GLFW_KEY_R);
    public static final KeyMapping BLOCK = key("block", GLFW.GLFW_KEY_LEFT_ALT);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.saitama_tsb." + name, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    public static void register() {
        for (KeyMapping key : SKILLS) KeyBindingHelper.registerKeyBinding(key);
        KeyBindingHelper.registerKeyBinding(SERIOUS);
        KeyBindingHelper.registerKeyBinding(HUD);
        KeyBindingHelper.registerKeyBinding(TIME);
        KeyBindingHelper.registerKeyBinding(BLOCK);
    }

    private SaitamaKeyBindings() {}
}
