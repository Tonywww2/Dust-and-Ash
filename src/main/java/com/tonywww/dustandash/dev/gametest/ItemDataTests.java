package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.weapon.WhiteLightning;
import com.tonywww.dustandash.content.reactor.simulation.NeutronContainerUpdater;
import com.tonywww.dustandash.content.world.WorldItems;
import com.tonywww.dustandash.platform.data.PlatformNbt;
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

    private static void neutrons(GameTestContext context) {
        ItemStack stack = new ItemStack(Items.IRON_INGOT);
        CompoundTag tag = new CompoundTag();
        tag.putInt(NeutronContainerUpdater.NEUTRON_TAG, NeutronContainerUpdater.MAX_NEUTRON - 1);
        tag.putString("extra", "kept");
        PlatformItemData.write(stack, tag);
        context.check(!NeutronContainerUpdater.isFull(stack), "Full too early");
        context.check(NeutronContainerUpdater.absorbOne(stack).absorbed(), "The last neutron was not absorbed");
        context.check(NeutronContainerUpdater.isFull(stack), "Not full");
        context.checkEqual("kept", PlatformNbt.getString(PlatformItemData.read(stack), "extra"), "Other data");
        context.check(!NeutronContainerUpdater.absorbOne(stack).absorbed(), "More neutrons than fit");
    }

    private static void unbreakable(GameTestContext context) {
        ItemStack stack = new ItemStack(WorldItems.IRON_VACUUM.get());
        PlatformItemData.makeUnbreakable(stack);
        context.check(!stack.isDamageableItem(), "It can be damaged");
        context.check(!PlatformItems.damageConsumable(stack, 1, context.level().getRandom()), "It broke");
    }
}
