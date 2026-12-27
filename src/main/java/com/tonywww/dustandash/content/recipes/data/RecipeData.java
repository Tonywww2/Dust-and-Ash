package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.platform.datagen.PlatformDatagen;

/** Writes all recipes of the mod, which name the items of every module. */
public final class RecipeData {
    private RecipeData() {
    }

    public static void write(PlatformDatagen.Output out) {
        VanillaCrafting.write(out);
        MaterialCrafting.write(out);
        MachineCrafting.write(out);
        EquipmentCrafting.write(out);
        WorkstationRecipes.write(out);
        IntegrateRecipes.write(out);
        MillingRecipes.write(out);
        CentrifugeRecipes.write(out);
        IonizerRecipes.write(out);
        BombardmentRecipes.write(out);
        IllumiarmRecipes.write(out);
        CompatRecipes.write(out);
    }
}
