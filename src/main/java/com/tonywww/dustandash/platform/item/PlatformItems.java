package com.tonywww.dustandash.platform.item;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
//? if neoforge {
/*import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
*///?}

/** Item stack operations and item lookup that differ between the nodes. */
public final class PlatformItems {
    private PlatformItems() {
    }

    /** {@code namespace:path} of a registered item. */
    public static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    /** The item registered as {@code id}, or {@code null}. */
    @Nullable
    public static Item byId(String id) {
        var key = PlatformIdentifier.tryParse(id);
        if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) {
            return null;
        }
        //? if >=26.1 {
        /*return BuiltInRegistries.ITEM.getValue(key);
        *///?} else {
        return BuiltInRegistries.ITEM.get(key);
        //?}
    }

    /** The item of a {@code namespace:path}, or all items of a {@code #namespace:path}; empty if there is nothing of that name. */
    public static List<Item> named(String name) {
        return named(BuiltInRegistries.ITEM, name);
    }

    /** The same for blocks. */
    public static List<Block> blocksNamed(String name) {
        return named(BuiltInRegistries.BLOCK, name);
    }

    private static <T> List<T> named(Registry<T> registry, String name) {
        var key = PlatformIdentifier.tryParse(name.startsWith("#") ? name.substring(1) : name);
        if (key == null) {
            return List.of();
        }
        if (name.startsWith("#")) {
            List<T> all = new ArrayList<>();
            registry.getTagOrEmpty(TagKey.create(registry.key(), key)).forEach(holder -> all.add(holder.value()));
            return all;
        }
        //? if >=26.1 {
        /*return registry.containsKey(key) ? List.of(registry.getValue(key)) : List.of();
        *///?} else {
        return registry.containsKey(key) ? List.of(registry.get(key)) : List.of();
        //?}
    }

    /** Same item with the same data; the count may differ. */
    public static boolean sameStack(ItemStack first, ItemStack second) {
        //? if forge {
        return ItemStack.isSameItemSameTags(first, second);
        //?} else {
        /*return ItemStack.isSameItemSameComponents(first, second);
        *///?}
    }

    /** The holder's item in {@code hand} loses durability and may break. */
    public static void damageItem(ItemStack stack, int damage, LivingEntity holder, InteractionHand hand) {
        //? if forge {
        stack.hurtAndBreak(damage, holder, entity -> entity.broadcastBreakEvent(hand));
        //?} else {
        /*stack.hurtAndBreak(damage, holder, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        *///?}
    }

    /** An item without a holder loses durability; {@code true} once it is used up. The caller removes it then. */
    public static boolean damageConsumable(ItemStack stack, int damage, RandomSource random) {
        //? if forge {
        return stack.hurt(damage, random, null);
        //?} else {
        /*if (!stack.isDamageableItem()) {
            return false;
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        int applied = server != null && damage > 0
            ? EnchantmentHelper.processDurabilityChange(server.overworld(), stack, damage) : damage;
        stack.setDamageValue(stack.getDamageValue() + applied);
        return stack.getDamageValue() >= stack.getMaxDamage();
        *///?}
    }
}
