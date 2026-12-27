package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.weapon.WhiteLightning;
import com.tonywww.dustandash.content.reactor.item.ItemNeutrons;
import com.tonywww.dustandash.content.world.WorldItems;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What items remember. */
final class ItemDataTests {
    private ItemDataTests() {
    }

    static void register() {
        PlatformGameTests.register("item/weapon_counters", 20, ItemDataTests::weaponCounters);
        PlatformGameTests.register("item/neutrons", 20, ItemDataTests::neutrons);
        PlatformGameTests.register("item/unbreakable", 20, ItemDataTests::unbreakable);
    }

    private static void weaponCounters(GameTestContext context) {
        ItemStack stack = new ItemStack(EquipmentItems.WHITE_LIGHTNING.get());
        WhiteLightning.setCharges(stack, 2);
        WhiteLightning.setAdvCharges(stack, 1);
        WhiteLightning.setAttackCounts(stack, 123456);
        context.checkEqual(2, WhiteLightning.getCharges(stack), "Charges");
        context.checkEqual(1, WhiteLightning.getAdvCharges(stack), "Advanced charges");
        context.checkEqual(123456, WhiteLightning.getAttackCounts(stack), "Attacks");
    }

    /** What older versions wrote into an item still counts. */
    private static void neutrons(GameTestContext context) {
        ItemStack stack = new ItemStack(Items.IRON_INGOT);
        context.check(!ItemNeutrons.isPresent(stack), "Neutrons in a new item");
        for (int neutrons : new int[]{ItemNeutrons.MOST - 1, ItemNeutrons.MOST}) {
            CompoundTag tag = new CompoundTag();
            tag.putInt(ItemNeutrons.TAG, neutrons);
            PlatformItemData.write(stack, tag);
            context.checkEqual(neutrons, ItemNeutrons.get(stack), "Neutrons");
            context.checkEqual(neutrons == ItemNeutrons.MOST, ItemNeutrons.isFull(stack), "Full with " + neutrons);
        }
    }

    private static void unbreakable(GameTestContext context) {
        ItemStack stack = new ItemStack(WorldItems.IRON_VACUUM.get());
        PlatformItemData.makeUnbreakable(stack);
        context.check(!stack.isDamageableItem(), "It can be damaged");
        context.check(!PlatformItems.damageConsumable(stack, 1, context.level().getRandom()), "It broke");
    }
}
