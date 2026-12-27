package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.reactor.data.BombardmentFile;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

import static com.tonywww.dustandash.content.reactor.data.BombardmentFile.bombard;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;

/** What the bombardment chamber makes. */
final class BombardmentRecipes {
    private static final int USUAL_DOSE = 1280;
    /** Neutrons for every unit of mass by which a metal gets heavier. */
    private static final int DOSE_PER_MASS = 160;

    /** A metal and the mass of its atoms. */
    private record Metal(String name, int mass, Supplier<Item> ingot) {
    }

    /** The lightest first. */
    private static final List<Metal> METALS = List.of(
        new Metal("aluminum", 27, MaterialItems.ALUMINUM_INGOT),
        new Metal("titanium", 48, MaterialItems.TITANIUM_INGOT),
        new Metal("iron", 56, () -> Items.IRON_INGOT),
        new Metal("nickel", 59, MaterialItems.NICKEL_INGOT),
        new Metal("copper", 64, () -> Items.COPPER_INGOT),
        new Metal("silver", 108, MaterialItems.SILVER_INGOT),
        new Metal("tin", 119, MaterialItems.TIN_INGOT),
        new Metal("tungsten", 184, MaterialItems.TUNGSTEN_INGOT),
        new Metal("osmium", 190, MaterialItems.OSMIUM_INGOT),
        new Metal("gold", 197, () -> Items.GOLD_INGOT),
        new Metal("lead", 207, MaterialItems.LEAD_INGOT),
        new Metal("uranium", 238, MaterialItems.URANIUM_INGOT));

    private BombardmentRecipes() {
    }

    static void write(PlatformDatagen.Output out) {
        bombard(Items.COAL_BLOCK).with(MaterialItems.ELECTRON, 1)
            .at(USUAL_DOSE).gives(Items.DIAMOND_BLOCK)
            .save(out, "bombardment/diamond_block");
        bombard(Items.STONE).with(MaterialItems.ELECTRON, 1)
            .at(USUAL_DOSE).gives(Items.GOLD_BLOCK)
            .save(out, "bombardment/gold_block");
        bombard(MaterialItems.URANIUM_INGOT).with(MaterialItems.ELECTRON, 1)
            .at(USUAL_DOSE).gives(MaterialItems.ELECTRON, 42)
            .save(out, "bombardment/electron");
        bombard(EquipmentItems.ROCK_SOLID).with(MaterialItems.ELECTRON, 1)
            .at(USUAL_DOSE).gives(EquipmentItems.INDESTRUCTIBLE)
            .save(out, "bombardment/indestructible");
        bombard(ElementItems.APOTHEOSIS_CRYSTAL).with(MaterialItems.SOUL_OF_LIGHT, 6).with(MaterialItems.ELECTRON, 2)
            .at(USUAL_DOSE).gives(ElementItems.ETERNAL_LIGHT_CRYSTAL)
            .save(out, "bombardment/eternal_light_crystal");
        bombard(ElementItems.DEPRAVITY_CRYSTAL).with(MaterialItems.PURE_DARKNESS, 6).with(MaterialItems.ELECTRON, 2)
            .at(USUAL_DOSE).gives(ElementItems.FOREVER_DARK_CRYSTAL)
            .save(out, "bombardment/forever_dark_crystal");
        bombard(Items.IRON_INGOT, 5).with(MaterialItems.ELECTRON, 3)
            .at(USUAL_DOSE).gives(MaterialItems.TITANIUM_INGOT, 6)
            .save(out, "bombardment/titanium");
        bombard(Items.IRON_INGOT).with(Items.NETHERITE_INGOT, 1).with(MaterialItems.ELECTRON, 2)
            .at(USUAL_DOSE).gives(MaterialItems.TUNGSTEN_INGOT, 4)
            .save(out, "bombardment/tungsten");
        bombard(ElementItems.ETERNAL_LIGHT_CRYSTAL).with(ElementItems.FOREVER_DARK_CRYSTAL, 1).with(MaterialItems.PURE_ENERGY, 1)
            .with(MaterialItems.ELECTRON, 4)
            .at(USUAL_DOSE).gives(ElementItems.VOID_CRYSTAL)
            .save(out, "bombardment/void_crystal");
        METALS.subList(0, METALS.size() - 1).forEach(metal -> captureNeutrons(out, metal));
    }

    /** An atom that captures neutrons gets heavier, and when one of them decays, it lets an electron go. */
    private static void captureNeutrons(PlatformDatagen.Output out, Metal metal) {
        BombardmentFile recipe = bombard(commonTag("ingots/" + metal.name()));
        for (Metal heavier : METALS) {
            if (heavier.mass() > metal.mass()) {
                recipe.at((heavier.mass() - metal.mass()) * DOSE_PER_MASS).gives(heavier.ingot()).gives(MaterialItems.ELECTRON);
            }
        }
        recipe.save(out, "bombardment/capture/" + metal.name());
    }
}
