package com.tonywww.dustandash.content.equipment.utility;

import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.item.UseStyle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Used from the main hand, it improves what the other hand holds: usually the item no longer wears out, and a few items of
 * other mods get better ones. Used from the off hand, the player takes it and becomes nearly invincible for some minutes.
 */
public class NanoMachine extends PlatformItem {
    private static final int HIGHEST_BLUE_FACTOR = 7;
    private static final int HIGHEST_RED_FACTOR = 5;

    public NanoMachine(Properties properties) {
        super(properties);
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            return;
        }
        if (hand == InteractionHand.OFF_HAND) {
            player.startUsingItem(hand);
            return;
        }
        ItemStack nano = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack target = player.getItemInHand(InteractionHand.OFF_HAND);
        if (target.isEmpty() || nano.isEmpty()) {
            return;
        }
        switch (PlatformItems.id(target.getItem())) {
            case "umapyoi:uma_factor_item" -> {
                if (upgradeFactors(target)) {
                    nano.shrink(1);
                    player.sendSystemMessage(Component.literal("Factors Upgraded"));
                }
            }
            case "create:brass_casing" -> {
                exchange(player, target, "create:brass_block");
                player.sendSystemMessage(Component.literal("Gears and Brass"));
            }
            case "botania:mana_pool" -> {
                exchange(player, target, "botania:fabulous_pool");
                player.sendSystemMessage(Component.literal("Dancing Plants"));
            }
            default -> {
                if (!target.is(ModTags.Items.NANO_BLACKLIST)) {
                    PlatformItemData.makeUnbreakable(target);
                    nano.shrink(1);
                    player.sendSystemMessage(Component.literal("Immortal"));
                }
            }
        }
    }

    /** Raises the first two factors of an Umapyoi factor item by one; {@code false} if both are at their highest. */
    private static boolean upgradeFactors(ItemStack stack) {
        CompoundTag data = PlatformItemData.getOrCreate(stack);
        ListTag factors = PlatformNbt.getList(data, "factors");
        boolean blue = upgradeFactor(PlatformNbt.getCompound(factors, 0), HIGHEST_BLUE_FACTOR);
        boolean red = upgradeFactor(PlatformNbt.getCompound(factors, 1), HIGHEST_RED_FACTOR);
        if (blue || red) {
            PlatformItemData.write(stack, data);
        }
        return blue || red;
    }

    private static boolean upgradeFactor(CompoundTag factor, int highest) {
        int level = PlatformNbt.getInt(factor, "level");
        if (level >= highest) {
            return false;
        }
        factor.putInt("level", level + 1);
        return true;
    }

    private static void exchange(Player player, ItemStack input, String output) {
        Item item = PlatformItems.byId(output);
        if (item != null) {
            player.addItem(item.getDefaultInstance());
        }
        input.shrink(1);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && !stack.isEmpty()) {
            entity.addEffect(StatusEffect.ABSORPTION.of(2400, 10));
            entity.addEffect(StatusEffect.REGENERATION.of(2400, 4));
            entity.addEffect(StatusEffect.RESISTANCE.of(12000, 3));
            entity.addEffect(StatusEffect.STRENGTH.of(12000, 8));
            entity.addEffect(StatusEffect.FIRE_RESISTANCE.of(24000, 0));
            entity.addEffect(StatusEffect.WATER_BREATHING.of(24000, 0));
            entity.addEffect(StatusEffect.SPEED.of(24000, 2));
            entity.addEffect(StatusEffect.JUMP_BOOST.of(24000, 1));
            stack.shrink(1);
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public UseStyle useStyle() {
        return UseStyle.DRINK;
    }

    @Override
    public int useTicks(ItemStack stack) {
        return 60;
    }
}
