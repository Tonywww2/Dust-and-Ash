package com.tonywww.dustandash.platform.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
//? if >=26.1 {
/*import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.ArrayList;
import java.util.function.Consumer;
*///?} else {
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.UseAnim;
//?}
//? if forge {
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.client.AimPose;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import java.util.function.Consumer;
//?}

/** Base of the mod's items that are not tools or armor; behaviour goes into the methods of {@link ItemHooks}. */
public class PlatformItem extends Item implements ItemHooks {
    @Nullable
    private final Item repairMaterial;

    public PlatformItem(Properties properties) {
        super(properties);
        this.repairMaterial = null;
    }

    /** An item that {@code repairMaterial} repairs in an anvil. */
    protected PlatformItem(Properties properties, Item repairMaterial) {
        //? if >=26.1 {
        /*super(properties.repairable(repairMaterial));
        *///?} else {
        super(properties);
        //?}
        this.repairMaterial = repairMaterial;
    }

    //? if <26.1 {
    /** Its name where the game shows it without a stack. */
    @Override
    public Component getDescription() {
        return getName(getDefaultInstance());
    }
    //?}

    //? if >=26.1 {
    /*@Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        onUse(level, player, hand);
        return endsClick() && player.isUsingItem() ? InteractionResult.CONSUME : super.use(level, player, hand);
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
        return endsClick() && player.isUsingItem() ? InteractionResultHolder.consume(player.getItemInHand(hand)) : super.use(level, player, hand);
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

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return super.isValidRepairItem(stack, material) || repairMaterial != null && material.is(repairMaterial);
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

    /** NeoForge asks for this in an event, see {@link AimPose}. */
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (Platform.isPhysicalClient()) {
            if (useStyle() == UseStyle.AIM) {
                consumer.accept(AimPose.extensions());
            }
        }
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
