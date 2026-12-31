package com.saitama.tsb.item;

import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.network.EffectPackets;
import com.saitama.tsb.progression.SaitamaProgression;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Drinkable potion that grants Saitama power permanently. */
public class SaitamaSerumItem extends Item {
    public enum Power { SAITAMA, KJ, TIDE }

    private final Power power;

    public SaitamaSerumItem(Properties s) { this(s, Power.SAITAMA); }
    public SaitamaSerumItem(Properties s, Power power) { super(s); this.power = power; }

    @Override public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(world, user, hand);
    }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }
    @Override public int getUseDuration(ItemStack stack) { return 32; }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
        if (!(user instanceof ServerPlayer p)) return stack;
        if (!SaitamaConfig.I.enableSaitamaMode) {
            p.displayClientMessage(Component.literal("Saitama Mode is disabled in the server config"), true);
            return stack;
        }
        SaitamaProgression.setPowered(p, true);
        SaitamaProgression.setKj(p, power == Power.KJ);
        SaitamaProgression.setTide(p, power == Power.TIDE);
        AwakeningManager.reset(p);
        AwakeningManager.enable(p);
        EffectPackets.title(p, power == Power.TIDE ? "LAM TRI\u1ec0U!" : power.name() + " POWER!", true);
        if (p.isCreative()) return stack;
        stack.shrink(1);
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        if (stack.isEmpty()) return bottle;
        if (!p.getInventory().add(bottle)) p.drop(bottle, false);
        return stack;
    }
}
