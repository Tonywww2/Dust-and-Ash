package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.content.equipment.curio.DarkForgedHalo;
import com.tonywww.dustandash.content.equipment.curio.LightForgedHalo;
import com.tonywww.dustandash.content.equipment.curio.OutsideRift;
import com.tonywww.dustandash.content.equipment.utility.Indestructible;
import com.tonywww.dustandash.content.equipment.utility.NanoMachine;
import com.tonywww.dustandash.content.equipment.utility.RockSolid;
import com.tonywww.dustandash.content.equipment.utility.SharpenFlint;
import com.tonywww.dustandash.content.equipment.weapon.GaleOtaijutsu;
import com.tonywww.dustandash.content.equipment.weapon.LordOfBlood;
import com.tonywww.dustandash.content.equipment.weapon.RottenBlade;
import com.tonywww.dustandash.content.equipment.weapon.SunburnMegaSword;
import com.tonywww.dustandash.content.equipment.weapon.TitaniumAlloyGreatSword;
import com.tonywww.dustandash.content.equipment.weapon.TitaniumAlloySword;
import com.tonywww.dustandash.content.equipment.weapon.WhiteLightning;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.equipment.ArmorSet;
import com.tonywww.dustandash.platform.equipment.PlatformCurio;
import com.tonywww.dustandash.platform.equipment.PlatformEquipment;
import com.tonywww.dustandash.platform.equipment.PlatformSword;
import com.tonywww.dustandash.platform.equipment.ToolTier;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/** Tools, armor, weapons, curios and what repairs or improves them. */
public final class EquipmentItems {
    public static final Supplier<Item> SHARPEN_FLINT = PlatformRegistry.item("sharpen_flint", SharpenFlint::new, properties -> properties.stacksTo(64));
    public static final Supplier<Item> FLINT_PICKAXE = PlatformEquipment.pickaxe("flint_pickaxe", ToolTiers.FLINT, 4, -2.4F, UnaryOperator.identity());
    public static final Supplier<Item> ASH_STEEL_BOOTS = ArmorSets.ASH_STEEL.register("ash_steel_boots", ArmorSet.Piece.BOOTS);
    public static final Supplier<Item> ASH_STEEL_CHESTPLATE = ArmorSets.ASH_STEEL.register("ash_steel_chestplate", ArmorSet.Piece.CHESTPLATE);
    public static final Supplier<Item> ASH_STEEL_LEGGING = ArmorSets.ASH_STEEL.register("ash_steel_leggings", ArmorSet.Piece.LEGGINGS);
    public static final Supplier<Item> ASH_STEEL_HELMET = ArmorSets.ASH_STEEL.register("ash_steel_helmet", ArmorSet.Piece.HELMET);
    public static final Supplier<Item> ASH_STEEL_SWORD = sword("ash_steel_sword", PlatformSword::new, ToolTiers.ASH_STEEL, 3, -2.3F, UnaryOperator.identity());
    public static final Supplier<Item> ASH_STEEL_SHOVEL = PlatformEquipment.shovel("ash_steel_shovel", ToolTiers.ASH_STEEL, 1.5F, -2.9F, UnaryOperator.identity());
    public static final Supplier<Item> ASH_STEEL_PICKAXE = PlatformEquipment.pickaxe("ash_steel_pickaxe", ToolTiers.ASH_STEEL, 1, -2.7F, UnaryOperator.identity());
    public static final Supplier<Item> ASH_STEEL_AXE = PlatformEquipment.axe("ash_steel_axe", ToolTiers.ASH_STEEL, 5.5F, -3.05F, UnaryOperator.identity());
    public static final Supplier<Item> ASH_STEEL_HOE = PlatformEquipment.hoe("ash_steel_hoe", ToolTiers.ASH_STEEL, -2, -0.9F, UnaryOperator.identity());
    public static final Supplier<Item> TITANIUM_ALLOY_SWORD = sword("titanium_alloy_sword", TitaniumAlloySword::new, ToolTiers.TITANIUM_ALLOY, 2, -2.0F, Item.Properties::fireResistant);
    public static final Supplier<Item> TITANIUM_ALLOY_GREAT_SWORD = sword("titanium_alloy_great_sword", TitaniumAlloyGreatSword::new, ToolTiers.TITANIUM_ALLOY, 7, -2.9F, Item.Properties::fireResistant);
    public static final Supplier<Item> TITANIUM_ALLOY_PICKAXE = PlatformEquipment.pickaxe("titanium_alloy_pickaxe", ToolTiers.TITANIUM_ALLOY, 1, -2.7F, Item.Properties::fireResistant);
    public static final Supplier<Item> GALE_OTAIJUTSU = sword("gale_otaijutsu", GaleOtaijutsu::new, ToolTiers.TITANIUM_ALLOY, 2, -1.2F, Item.Properties::fireResistant);
    public static final Supplier<Item> SUNBURN_MEGA_SWORD = sword("sunburn_mega_sword", SunburnMegaSword::new, ToolTiers.TITANIUM_ALLOY, 10, -3.1F, Item.Properties::fireResistant);
    public static final Supplier<Item> WHITE_LIGHTNING = sword("white_lightning", WhiteLightning::new, ToolTiers.TITANIUM_ALLOY, 3, -2.0F, Item.Properties::fireResistant);
    public static final Supplier<Item> LORD_OF_BLOOD = sword("lord_of_blood", LordOfBlood::new, ToolTiers.TITANIUM_ALLOY, 4, -2.6F, Item.Properties::fireResistant);
    public static final Supplier<Item> ROTTEN_BLADE = sword("rotten_blade", RottenBlade::new, ToolTiers.TITANIUM_ALLOY, 5, -2.0F, Item.Properties::fireResistant);
    public static final Supplier<Item> JUDGEMENT = PlatformRegistry.item("judgement", properties -> new PlatformCurio(properties, "necklace"), properties -> properties.stacksTo(1).fireResistant());
    public static final Supplier<Item> LIGHT_FORGED_HALO = PlatformRegistry.item("light_forged_halo", LightForgedHalo::new, properties -> properties.stacksTo(1).fireResistant());
    public static final Supplier<Item> DARK_FORGED_HALO = PlatformRegistry.item("dark_forged_halo", DarkForgedHalo::new, properties -> properties.stacksTo(1).fireResistant());
    public static final Supplier<Item> VOID_RING = PlatformRegistry.item("void_ring", properties -> new PlatformCurio(properties, "ring"), properties -> properties.stacksTo(1).fireResistant());
    public static final Supplier<Item> OUTSIDE_RIFT = PlatformRegistry.item("outside_rift", OutsideRift::new, properties -> properties.stacksTo(1).fireResistant());
    public static final Supplier<Item> NANO_MACHINE = PlatformRegistry.item("nano_machine", NanoMachine::new, properties -> properties.stacksTo(3));
    public static final Supplier<Item> ROCK_SOLID = PlatformRegistry.item("rock_solid", RockSolid::new, properties -> properties.stacksTo(1));
    public static final Supplier<Item> INDESTRUCTIBLE = PlatformRegistry.item("indestructible", Indestructible::new, properties -> properties.stacksTo(1));

    private EquipmentItems() {
    }

    /** Creates a sword with behaviour of its own. */
    @FunctionalInterface
    private interface SwordFactory {
        Item create(ToolTier tier, int damage, float speed, Item.Properties properties);
    }

    private static Supplier<Item> sword(String name, SwordFactory factory, ToolTier tier, int damage, float speed, UnaryOperator<Item.Properties> properties) {
        return PlatformRegistry.item(name, prepared -> factory.create(tier, damage, speed, prepared), properties);
    }

    static void bootstrap() {
    }
}
