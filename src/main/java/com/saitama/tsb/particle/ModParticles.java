package com.saitama.tsb.particle;

import com.saitama.tsb.SaitamaTSB;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/** Registered water particles with sprites under assets/saitama_tsb/textures/particle/. */
public final class ModParticles {
    public static final SimpleParticleType SPLASH = register("tide_splash");
    public static final SimpleParticleType FOAM = register("tide_foam");
    public static final SimpleParticleType CRESCENT = register("tide_crescent");
    public static final SimpleParticleType RIPPLE = register("tide_ripple");
    public static final SimpleParticleType HALO = register("tide_halo");
    public static final SimpleParticleType WAVE = register("tide_wave");
    public static final SimpleParticleType STREAK = register("tide_streak");

    private static SimpleParticleType register(String path) {
        ResourceLocation id = SaitamaTSB.id(path);
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, id, new SimpleParticleType(false));
    }

    public static void register() { /* static fields perform registration */ }
    private ModParticles() {}
}
