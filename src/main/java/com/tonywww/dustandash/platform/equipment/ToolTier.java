package com.tonywww.dustandash.platform.equipment;

import net.minecraft.world.item.Item;

import java.util.function.Supplier;
//? if <26.1 {
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
//?}
//? if neoforge {
/*import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
*///?}
//? if >=26.1 {
/*import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.enchantment.Repairable;
*///?}

/**
 * What a tool is made of. The mining level is 0 for wood and 4 for netherite; NeoForge only knows tags of blocks a tool
 * cannot harvest, so there every level above 0 counts as netherite.
 */
//? if <26.1 {
public final class ToolTier implements Tier {
//?} else {
/*public final class ToolTier {
*///?}
    private final int level;
    private final int uses;
    private final float speed;
    private final float attackDamageBonus;
    private final int enchantmentValue;
    private final Supplier<? extends Item> repairMaterial;

    /** {@code repairMaterial} is an item of the mod, declared in {@code PlatformRegistry}. */
    public ToolTier(int level, int uses, float speed, float attackDamageBonus, int enchantmentValue, Supplier<? extends Item> repairMaterial) {
        this.level = level;
        this.uses = uses;
        this.speed = speed;
        this.attackDamageBonus = attackDamageBonus;
        this.enchantmentValue = enchantmentValue;
        this.repairMaterial = repairMaterial;
    }

    /** What the material adds to the damage of a tool. */
    public float getAttackDamageBonus() {
        return attackDamageBonus;
    }

    //? if <26.1 {
    private Ingredient repairIngredient;

    @Override
    public int getUses() {
        return uses;
    }

    @Override
    public float getSpeed() {
        return speed;
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public Ingredient getRepairIngredient() {
        if (repairIngredient == null) {
            repairIngredient = Ingredient.of(repairMaterial.get());
        }
        return repairIngredient;
    }
    //?}

    //? if forge {
    @Override
    public int getLevel() {
        return level;
    }
    //?}

    //? if neoforge {
    /*//? if <26.1 {
    @Override
    public TagKey<Block> getIncorrectBlocksForDrops() {
        return incorrectBlocks();
    }
    //?}

    private TagKey<Block> incorrectBlocks() {
        return level == 0 ? BlockTags.INCORRECT_FOR_WOODEN_TOOL : BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
    }
    *///?}

    //? if >=26.1 {
    /*/^* The vanilla form. It repairs with a tag of iron, which {@link #repairable} replaces with the mod's single item. ^/
    ToolMaterial material() {
        return new ToolMaterial(incorrectBlocks(), uses, speed, attackDamageBonus, enchantmentValue, ItemTags.IRON_TOOL_MATERIALS);
    }

    /^* Replaces the repair tag that {@link #material} put into the properties. ^/
    Item.Properties repairable(Item.Properties properties) {
        return repairable(properties, repairMaterial);
    }

    static Item.Properties repairable(Item.Properties properties, Supplier<? extends Item> material) {
        return properties.delayedComponent(DataComponents.REPAIRABLE, repairedWith(material));
    }

    /^*
     * The same for an item whose constructor sets the tag itself. The initializers of an item run in the order they were
     * added, so this one comes after the constructor's.
     ^/
    Item repairable(String name, Item tool) {
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(PlatformIdentifier.key(Registries.ITEM, name),
            repairedWith(repairMaterial).asInitializer(DataComponents.REPAIRABLE));
        return tool;
    }

    /^* Looks the repair item up when the data packs are loaded, because it may be registered after the tool. ^/
    private static DataComponentInitializers.SingleComponentInitializer<Repairable> repairedWith(Supplier<? extends Item> material) {
        var key = PlatformIdentifier.key(Registries.ITEM, PlatformRegistry.name(material));
        return registries -> new Repairable(HolderSet.direct(registries.getOrThrow(key)));
    }
    *///?}
}
