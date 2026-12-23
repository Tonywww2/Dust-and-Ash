package com.tonywww.dustandash.platform.equipment;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.item.Item;

import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
//? if forge {
import com.tonywww.dustandash.core.ModInfo;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
//?}
//? if neoforge {
/*import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import com.tonywww.dustandash.platform.PlatformIdentifier;
*///?}
//? if neoforge && <26.1 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.EnumMap;
import java.util.List;
*///?}
//? if >=26.1 {
/*import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.EnumMap;
*///?}

/**
 * What a set of armor is made of. Its look on the wearer comes from the textures
 * {@code textures/models/armor/<name>_layer_1.png} and {@code …_layer_2.png}; the build moves them for 26.1 and later.
 */
public final class ArmorSet {
    /** The four pieces ({@code ArmorItem.Type}, from 26.1 on {@code ArmorType}). */
    public enum Piece {
        HELMET(11), CHESTPLATE(16), LEGGINGS(15), BOOTS(13);

        private final int baseDurability;

        Piece(int baseDurability) {
            this.baseDurability = baseDurability;
        }
    }

    /** The vanilla sound of putting a piece on. */
    public enum EquipSound {
        IRON, NETHERITE
    }

    private final String name;
    private final int durability;
    private final Map<Piece, Integer> defense;
    private final int enchantmentValue;
    private final EquipSound sound;
    private final float toughness;
    private final float knockbackResistance;
    private final Supplier<? extends Item> repairMaterial;

    /**
     * Declares a set. Call while the mod is constructed, before its pieces.
     *
     * @param durability     multiplied by 11, 16, 15 and 13 for helmet, chestplate, leggings and boots
     * @param repairMaterial an item of the mod
     */
    public ArmorSet(String name, int durability, Map<Piece, Integer> defense, int enchantmentValue, EquipSound sound,
                    float toughness, float knockbackResistance, Supplier<? extends Item> repairMaterial) {
        this.name = name;
        this.durability = durability;
        this.defense = Map.copyOf(defense);
        this.enchantmentValue = enchantmentValue;
        this.sound = sound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repairMaterial = repairMaterial;
        //? if neoforge && <26.1 {
        /*PlatformRegistry.register(Registries.ARMOR_MATERIAL, name, this::createMaterial);
        this.material = DeferredHolder.create(PlatformIdentifier.key(Registries.ARMOR_MATERIAL, name));
        *///?}
    }

    //? if forge {
    private final ArmorMaterial material = new Material();

    /** Registers a piece of the set. */
    public Supplier<Item> register(String name, Piece piece) {
        return PlatformRegistry.item(name, properties -> new ArmorItem(material, type(piece), properties), UnaryOperator.identity());
    }

    private final class Material implements ArmorMaterial {
        private Ingredient repairIngredient;

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return piece(type).baseDurability * durability;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return defense.getOrDefault(piece(type), 0);
        }

        @Override
        public int getEnchantmentValue() {
            return enchantmentValue;
        }

        @Override
        public SoundEvent getEquipSound() {
            return sound == EquipSound.IRON ? SoundEvents.ARMOR_EQUIP_IRON : SoundEvents.ARMOR_EQUIP_NETHERITE;
        }

        @Override
        public Ingredient getRepairIngredient() {
            if (repairIngredient == null) {
                repairIngredient = Ingredient.of(repairMaterial.get());
            }
            return repairIngredient;
        }

        @Override
        public String getName() {
            return ModInfo.MOD_ID + ":" + name;
        }

        @Override
        public float getToughness() {
            return toughness;
        }

        @Override
        public float getKnockbackResistance() {
            return knockbackResistance;
        }
    }
    //?}

    //? if <26.1 {
    private static ArmorItem.Type type(Piece piece) {
        return switch (piece) {
            case HELMET -> ArmorItem.Type.HELMET;
            case CHESTPLATE -> ArmorItem.Type.CHESTPLATE;
            case LEGGINGS -> ArmorItem.Type.LEGGINGS;
            case BOOTS -> ArmorItem.Type.BOOTS;
        };
    }
    //?}

    //? if forge {
    private static Piece piece(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> Piece.HELMET;
            case CHESTPLATE -> Piece.CHESTPLATE;
            case LEGGINGS -> Piece.LEGGINGS;
            case BOOTS -> Piece.BOOTS;
        };
    }
    //?}

    //? if neoforge {
    /*private Holder<SoundEvent> equipSound() {
        return sound == EquipSound.IRON ? SoundEvents.ARMOR_EQUIP_IRON : SoundEvents.ARMOR_EQUIP_NETHERITE;
    }
    *///?}

    //? if neoforge && <26.1 {
    /*/^* Bound later: the game registers armor materials after items. ^/
    private final Holder<ArmorMaterial> material;

    /^* Registers a piece of the set. ^/
    public Supplier<Item> register(String name, Piece piece) {
        return PlatformRegistry.item(name, properties -> new ArmorItem(material, type(piece), properties),
            properties -> properties.durability(piece.baseDurability * durability));
    }

    private ArmorMaterial createMaterial() {
        var byType = new EnumMap<ArmorItem.Type, Integer>(ArmorItem.Type.class);
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            byType.put(type, 0);
        }
        defense.forEach((piece, value) -> byType.put(type(piece), value));
        return new ArmorMaterial(byType, enchantmentValue, equipSound(), () -> Ingredient.of(repairMaterial.get()),
            List.of(new ArmorMaterial.Layer(PlatformIdentifier.id(name))), toughness, knockbackResistance);
    }
    *///?}

    //? if >=26.1 {
    /*/^* Registers a piece of the set. ^/
    public Supplier<Item> register(String name, Piece piece) {
        return PlatformRegistry.item(name, Item::new, properties -> ToolTier.repairable(properties.humanoidArmor(material(), type(piece)), repairMaterial));
    }

    private static ArmorType type(Piece piece) {
        return switch (piece) {
            case HELMET -> ArmorType.HELMET;
            case CHESTPLATE -> ArmorType.CHESTPLATE;
            case LEGGINGS -> ArmorType.LEGGINGS;
            case BOOTS -> ArmorType.BOOTS;
        };
    }

    private ArmorMaterial material() {
        var byType = new EnumMap<ArmorType, Integer>(ArmorType.class);
        defense.forEach((piece, value) -> byType.put(type(piece), value));
        return new ArmorMaterial(durability, byType, enchantmentValue, equipSound(), toughness, knockbackResistance,
            ItemTags.REPAIRS_IRON_ARMOR, PlatformIdentifier.key(EquipmentAssets.ROOT_ID, name));
    }
    *///?}
}
