package com.saitama.tsb.item;

import com.saitama.tsb.ability.SeriousTrashcanAbility;
import com.saitama.tsb.awakening.AwakeningData;
import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.config.SaitamaConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;

public class SaitamaTrashCanItem extends Item {
    public SaitamaTrashCanItem(Properties s) { super(s); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide || !(user instanceof ServerPlayer p)) return InteractionResultHolder.pass(stack);
        AwakeningData d = AwakeningManager.peek(p);
        if (d == null || !d.enabled || !d.serious || d.kj) {
            p.displayClientMessage(Component.literal("Serious Trashcan needs Serious Mode"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (SeriousTrashcanAbility.use(p, d) && SaitamaConfig.I.consumeTrashCan && !p.isCreative()) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
