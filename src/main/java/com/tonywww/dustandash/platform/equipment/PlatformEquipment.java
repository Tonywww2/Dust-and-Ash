package com.tonywww.dustandash.platform.equipment;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;
import java.util.function.UnaryOperator;
//? if <26.4 {
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ShovelItem;
//?}
//? if <26.1 {
import net.minecraft.world.item.PickaxeItem;
//?}
//? if neoforge && <26.1 {
/*import net.minecraft.world.item.DiggerItem;
*///?}

/**
 * Registers tools without behaviour of their own. Damage and speed are added to the player's 1 and 4; {@code properties}
 * sets what the tool has besides durability and repair.
 */
public final class PlatformEquipment {
    private PlatformEquipment() {
    }

    //? if forge {
    public static Supplier<Item> pickaxe(String name, ToolTier tier, int damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new PickaxeItem(tier, damage, speed, prepared), properties);
    }

    public static Supplier<Item> shovel(String name, ToolTier tier, float damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new ShovelItem(tier, damage, speed, prepared), properties);
    }

    public static Supplier<Item> axe(String name, ToolTier tier, float damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new AxeItem(tier, damage, speed, prepared), properties);
    }

    public static Supplier<Item> hoe(String name, ToolTier tier, int damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new HoeItem(tier, damage, speed, prepared), properties);
    }
    //?}

    //? if neoforge && <26.1 {
    /*public static Supplier<Item> pickaxe(String name, ToolTier tier, int damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new PickaxeItem(tier, prepared.attributes(DiggerItem.createAttributes(tier, damage, speed))), properties);
    }

    public static Supplier<Item> shovel(String name, ToolTier tier, float damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new ShovelItem(tier, prepared.attributes(DiggerItem.createAttributes(tier, damage, speed))), properties);
    }

    public static Supplier<Item> axe(String name, ToolTier tier, float damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new AxeItem(tier, prepared.attributes(DiggerItem.createAttributes(tier, damage, speed))), properties);
    }

    public static Supplier<Item> hoe(String name, ToolTier tier, int damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new HoeItem(tier, prepared.attributes(DiggerItem.createAttributes(tier, damage, speed))), properties);
    }
    *///?}

    //? if >=26.1 {
    /*public static Supplier<Item> pickaxe(String name, ToolTier tier, int damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new Item(tier.repairable(prepared.pickaxe(tier.material(), damage, speed))), properties);
    }
    *///?}

    //? if >=26.1 && <26.4 {
    /*public static Supplier<Item> shovel(String name, ToolTier tier, float damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> tier.repairable(name, new ShovelItem(tier.material(), damage, speed, prepared)), properties);
    }

    public static Supplier<Item> axe(String name, ToolTier tier, float damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> tier.repairable(name, new AxeItem(tier.material(), damage, speed, prepared)), properties);
    }

    public static Supplier<Item> hoe(String name, ToolTier tier, int damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> tier.repairable(name, new HoeItem(tier.material(), damage, speed, prepared)), properties);
    }
    *///?}

    //? if >=26.4 {
    /*public static Supplier<Item> shovel(String name, ToolTier tier, float damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new Item(tier.repairable(prepared.shovel(tier.material(), damage, speed))), properties);
    }

    public static Supplier<Item> axe(String name, ToolTier tier, float damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new Item(tier.repairable(prepared.axe(tier.material(), damage, speed))), properties);
    }

    public static Supplier<Item> hoe(String name, ToolTier tier, int damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> new Item(tier.repairable(prepared.hoe(tier.material(), damage, speed))), properties);
    }
    *///?}
}
