package com.saitama.tsb;

import com.saitama.tsb.ability.DeathCounterAbility;
import com.saitama.tsb.ability.TimeShifter;
import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.client.ClientState;
import com.saitama.tsb.combat.TaskScheduler;
import com.saitama.tsb.command.SaitamaCommands;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.destruction.BlockDestructionManager;
import com.saitama.tsb.item.ModItems;
import com.saitama.tsb.network.SaitamaNetwork;
import com.saitama.tsb.progression.SaitamaProgression;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(SaitamaTSB.MOD_ID)
public class SaitamaTSB {
    public static final String MOD_ID = "saitama_tsb";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) { return new ResourceLocation(MOD_ID, path); }

    public SaitamaTSB() {
        SaitamaConfig.load();
        SaitamaProgression.load();
        com.saitama.tsb.entity.ModEntities.register(FMLJavaModLoadingContext.get().getModEventBus());
        com.saitama.tsb.particle.ModParticles.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModItems.register(FMLJavaModLoadingContext.get().getModEventBus());
        SaitamaNetwork.registerCommon();
        MinecraftForge.EVENT_BUS.register(this);
        LOGGER.info("Saitama The Strongest Battlegrounds loaded");
    }

    @SubscribeEvent
    public void commands(RegisterCommandsEvent e) { SaitamaCommands.register(e.getDispatcher()); }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        TaskScheduler.tick();
        com.saitama.tsb.combat.GiantFistManager.tick();
        TimeShifter.tick(e.getServer());
        BlockDestructionManager.tick(e.getServer());
        AwakeningManager.tick(e.getServer());
        SaitamaProgression.tick(e.getServer());
    }

    @SubscribeEvent
    public void stopped(ServerStoppedEvent e) { TimeShifter.clear(); com.saitama.tsb.combat.GiantFistManager.clear(); }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && SaitamaConfig.I.enableSaitamaMode && SaitamaProgression.isPowered(p))
            AwakeningManager.enable(p);
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) SaitamaProgression.onRespawn(p);
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) AwakeningManager.remove(p);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) AwakeningManager.onDeath(p);
        if (e.getEntity() instanceof Mob mob && e.getSource().getEntity() instanceof ServerPlayer killer)
            SaitamaProgression.onMobKilled(mob, killer);
    }

    /** Weapons, arrows and other mods' attacks also fill the Awakening meter. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void dealt(LivingDamageEvent e) {
        if (!AwakeningManager.ownHit && e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p)
            AwakeningManager.addDamage(p, e.getAmount());
    }

    @SubscribeEvent
    public void armorOverflow(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !e.getSource().is(DamageTypeTags.BYPASSES_ARMOR))
            e.setAmount(e.getAmount() * (1f - SaitamaProgression.armorOverflowReduction(p)));
    }

    /** Level is armor. Applied after vanilla armor, so it also softens true damage such as the bosses'. */
    @SubscribeEvent
    public void levelArmor(LivingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            e.setAmount(e.getAmount() * (1f - SaitamaProgression.levelDefense(SaitamaProgression.getLevel(p))));
    }

    /** KJ passive: a perfectly timed shield block stores a Black Flash. */
    @SubscribeEvent
    public void blocked(net.minecraftforge.event.entity.living.ShieldBlockEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) com.saitama.tsb.combat.KjCombat.onBlock(p);
    }

    /** Never keep VFX display entities that were saved to disk by a crash. */
    @SubscribeEvent
    public void staleVfx(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() && e.getEntity().getTags().contains(com.saitama.tsb.combat.GiantFistManager.TAG))
            e.setCanceled(true);
    }

    /** A powered player lands a full charged jump unhurt; falling further than that still hurts. */
    @SubscribeEvent
    public void softLanding(net.minecraftforge.event.entity.living.LivingFallEvent e) {
        if (!SaitamaConfig.I.enableChargedJump || !(e.getEntity() instanceof ServerPlayer p)) return;
        var data = com.saitama.tsb.awakening.AwakeningManager.peek(p);
        if (data == null || !data.enabled) return;
        int level = com.saitama.tsb.progression.SaitamaProgression.getLevel(p);
        float safe = (float) com.saitama.tsb.combat.JumpPower.maxHeight(level) + 1f;
        e.setDistance(Math.max(0f, e.getDistance() - safe));
    }

    /** Death Counter: cancel the incoming hit and counter-attack. */
    @SubscribeEvent
    public void attacked(LivingAttackEvent e) {
        // nobody is hurt while watching the boss transform
        if (e.getEntity() instanceof ServerPlayer watcher && com.saitama.tsb.entity.TideEntity.isProtected(watcher)
                && !e.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) {
            e.setCanceled(true);
            return;
        }
        // cutscene invulnerability and blocking come before any counter
        if (e.getEntity() instanceof ServerPlayer guarded
                && com.saitama.tsb.combat.DefenseManager.absorbs(guarded, e.getSource())) {
            e.setCanceled(true);
            return;
        }
        if (e.getEntity() instanceof ServerPlayer p && (DeathCounterAbility.tryCounter(p, e.getSource())
                || com.saitama.tsb.ability.KjAbilities.tryCounter(p, e.getSource())
                || com.saitama.tsb.ability.TideAbilities.tryCounter(p, e.getSource()))) e.setCanceled(true);
    }

    /** Saitama's vanilla melee is replaced by the M1 combo system. */
    @SubscribeEvent
    public void melee(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            AwakeningData d = AwakeningManager.peek(sp);
            if (d != null && d.enabled) e.setCanceled(true);
        } else if (e.getEntity().level().isClientSide && ClientState.enabled) {
            e.setCanceled(true);
        }
    }
}
