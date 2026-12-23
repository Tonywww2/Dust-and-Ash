package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Weapons, tools, armor and curios. */
final class EquipmentTests {
    private EquipmentTests() {
    }

    static void register() {
        PlatformGameTests.register("equipment/next_hit", 20, EquipmentTests::nextHit);
        PlatformGameTests.register("equipment/enchantments", 20, EquipmentTests::enchantments);
        PlatformGameTests.register("equipment/curio_attributes", 20, EquipmentTests::curioAttributes);
        PlatformGameTests.register("equipment/nano_machine", 20, EquipmentTests::nanoMachine);
    }

    /** Many weapons hit several times at once, which the game normally prevents. */
    private static void nextHit(GameTestContext context) {
        LivingEntity target = context.target();
        DamageSource source = context.level().damageSources().generic();
        context.check(!PlatformEntities.recentlyHurt(target), "Hurt before the first hit");
        target.hurt(source, 2F);
        float afterFirst = target.getHealth();
        context.check(afterFirst < target.getMaxHealth(), "The first hit did nothing");
        context.check(PlatformEntities.recentlyHurt(target), "Not hurt after the first hit");
        target.hurt(source, 2F);
        context.checkEqual(afterFirst, target.getHealth(), "Health after a second hit at once");
        PlatformEntities.allowNextHit(target);
        target.hurt(source, 2F);
        context.check(target.getHealth() < afterFirst, "The next hit did nothing although it was allowed");
    }

    private static void enchantments(GameTestContext context) {
        takes(context, "sharpness", EquipmentItems.ASH_STEEL_SWORD, EquipmentItems.TITANIUM_ALLOY_SWORD, EquipmentItems.WHITE_LIGHTNING,
            EquipmentItems.LORD_OF_BLOOD);
        takes(context, "efficiency", EquipmentItems.FLINT_PICKAXE, EquipmentItems.ASH_STEEL_PICKAXE, EquipmentItems.TITANIUM_ALLOY_PICKAXE,
            EquipmentItems.ASH_STEEL_AXE, EquipmentItems.ASH_STEEL_SHOVEL, EquipmentItems.ASH_STEEL_HOE);
        takes(context, "protection", EquipmentItems.ASH_STEEL_HELMET, EquipmentItems.ASH_STEEL_CHESTPLATE, EquipmentItems.ASH_STEEL_LEGGING,
            EquipmentItems.ASH_STEEL_BOOTS);
        takes(context, "unbreaking", EquipmentItems.ASH_STEEL_SWORD, EquipmentItems.ASH_STEEL_PICKAXE, EquipmentItems.ASH_STEEL_HELMET);
    }

    @SafeVarargs
    private static void takes(GameTestContext context, String enchantment, Supplier<Item>... items) {
        for (Supplier<Item> item : items) {
            context.check(context.takesEnchantment(new ItemStack(item.get()), enchantment), item.get() + " does not take " + enchantment);
        }
    }

    /** A Nano Machine makes tools unbreakable, but neither itself nor what a reactor uses up. */
    private static void nanoMachine(GameTestContext context) {
        context.check(nanoMachineChanges(context, () -> Items.IRON_PICKAXE), "The pickaxe still wears");
        for (Supplier<Item> item : List.of(EquipmentItems.NANO_MACHINE, ReactorItems.U235_FUEL, ReactorItems.U235_FUEL_METAL,
                ReactorItems.U235_FUEL_LIFE, ReactorItems.U235_FUEL_ORDER, ReactorItems.U235_FUEL_FIRE, ReactorItems.U235_FUEL_EARTH,
                ReactorItems.BASIC_COOLING, ReactorItems.COOLING_TIER_1, ReactorItems.COOLING_TIER_2, ReactorItems.COOLING_TIER_3)) {
            context.check(!nanoMachineChanges(context, item), item.get() + " was changed");
        }
    }

    /** Uses a Nano Machine with {@code item} in the other hand. It is used up only if it changes something. */
    private static boolean nanoMachineChanges(GameTestContext context, Supplier<Item> item) {
        ServerPlayer player = context.fakePlayer();
        ItemStack nanoMachine = new ItemStack(EquipmentItems.NANO_MACHINE.get());
        ItemStack target = new ItemStack(item.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, nanoMachine);
        player.setItemInHand(InteractionHand.OFF_HAND, target);
        nanoMachine.use(context.level(), player, InteractionHand.MAIN_HAND);
        boolean changed = !PlatformItems.sameStack(new ItemStack(item.get()), target);
        context.checkEqual(changed, nanoMachine.isEmpty(), "Nano Machine used up by " + item.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        return changed;
    }

    private static void curioAttributes(GameTestContext context) {
        checkModifiers(context, EquipmentItems.LIGHT_FORGED_HALO, EquipmentConfig.CURIOS.lightHaloAttackDamageBonus,
            EquipmentConfig.CURIOS.lightHaloAttackSpeedBonus);
        checkModifiers(context, EquipmentItems.DARK_FORGED_HALO, EquipmentConfig.CURIOS.darkHaloMaxHealthBonus,
            EquipmentConfig.CURIOS.darkHaloArmorBonus);
    }

    @SafeVarargs
    private static void checkModifiers(GameTestContext context, Supplier<Item> halo, Supplier<Double>... amounts) {
        List<Double> expected = Stream.of(amounts).map(Supplier::get).sorted().toList();
        context.checkEqual(expected, context.curioModifiers(new ItemStack(halo.get()), "back"), halo.get() + ", attribute changes");
    }
}
