package com.saitama.tsb.particle;

import com.saitama.tsb.SaitamaTSB;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Water particles with their own sprites (textures/particle/tide_*.png). */
public final class ModParticles {
    private static final DeferredRegister<ParticleType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, SaitamaTSB.MOD_ID);

    public static final RegistryObject<SimpleParticleType> SPLASH = type("tide_splash"), FOAM = type("tide_foam"),
            CRESCENT = type("tide_crescent"), RIPPLE = type("tide_ripple"), HALO = type("tide_halo"),
            WAVE = type("tide_wave"), STREAK = type("tide_streak");

    private static RegistryObject<SimpleParticleType> type(String name) {
        return TYPES.register(name, () -> new SimpleParticleType(false));
    }

    public static void register(IEventBus modBus) { TYPES.register(modBus); }
}
