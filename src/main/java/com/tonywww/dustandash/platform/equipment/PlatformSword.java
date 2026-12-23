package com.tonywww.dustandash.platform.equipment;

import com.tonywww.dustandash.platform.item.ItemHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
//? if forge {
import org.jetbrains.annotations.Nullable;
//?}
//? if <26.1 {
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.UseAnim;
//?}
//? if >=26.1 {
/*import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.function.Consumer;
*///?}

/** Base of the mod's swords; behaviour goes into the methods of {@link ItemHooks}. */
//? if <26.1 {
public class PlatformSword extends SwordItem implements ItemHooks {
//?} else {
/*public class PlatformSword extends Item implements ItemHooks {
*///?}
    private final float damage;

    /** Damage and speed are added to the player's 1 and 4. */
    public PlatformSword(ToolTier tier, int damage, float speed, Properties properties) {
        //? if forge {
        super(tier, damage, speed, properties);
        //?}
        //? if neoforge && <26.1 {
        /*super(tier, properties.attributes(SwordItem.createAttributes(tier, damage, speed)));
        *///?}
        //? if >=26.1 {
        /*super(tier.repairable(properties.sword(tier.material(), damage, speed)));
        *///?}
        this.damage = tier.getAttackDamageBonus() + damage;
    }

    /** Damage of a full hit without the player's own 1. */
    public float getDamage() {
        return damage;
    }

    //? if >=26.1 {
    /*@Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        onUse(level, player, hand);
        return super.use(level, player, hand);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int ticksLeft) {
        onReleaseUsing(stack, level, user, ticksLeft);
        return super.releaseUsing(stack, level, user, ticksLeft);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return useStyle().animation();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        List<Component> added = new ArrayList<>();
        appendTooltip(stack, context.level(), added);
        added.forEach(lines);
    }
    *///?} else {
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        onUse(level, player, hand);
        return super.use(level, player, hand);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int ticksLeft) {
        onReleaseUsing(stack, level, user, ticksLeft);
        super.releaseUsing(stack, level, user, ticksLeft);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return useStyle().animation();
    }
    //?}

    //? if forge {
    @Override
    public int getUseDuration(ItemStack stack) {
        return useTicks(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        appendTooltip(stack, level, lines);
    }
    //?} else {
    /*@Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return useTicks(stack);
    }
    *///?}

    //? if neoforge && <26.1 {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        appendTooltip(stack, context.level(), lines);
    }
    *///?}
}
