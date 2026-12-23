package com.tonywww.dustandash.content.machine.integrated;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.core.recipe.RecipeIo;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformOutput;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Eight slots with one item each give one result; {@code level} is the frame the block needs. */
public record IntegratedBlockRecipe(List<PlatformIngredient> ingredients, PlatformOutput output, int level) implements MachineRecipe {
    public static final int MAX_SLOTS = 8;
    public static final PlatformRecipes.Kind<IntegratedBlockRecipe> KIND = PlatformRecipes.register(
        "integrate", IntegratedBlockRecipe::fromJson, IntegratedBlockRecipe::fromNetwork);

    public static void bootstrap() {
    }

    @Override
    public boolean matches(Container slots) {
        for (int slot = 0; slot < MAX_SLOTS; slot++) {
            if (!RecipeIo.accepts(ingredients.get(slot), slots.getItem(slot))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack result() {
        return output.stack();
    }

    private static IntegratedBlockRecipe fromJson(JsonObject json) {
        PlatformOutput output = PlatformOutput.readStack(GsonHelper.getAsJsonObject(json, "output"));
        return new IntegratedBlockRecipe(RecipeIo.readIngredients(json, "ingredients", MAX_SLOTS, false), output,
            GsonHelper.getAsInt(json, "level"));
    }

    private static IntegratedBlockRecipe fromNetwork(FriendlyByteBuf buffer) {
        int level = buffer.readInt();
        List<PlatformIngredient> ingredients = RecipeIo.readIngredients(buffer, "ingredients", MAX_SLOTS);
        return new IntegratedBlockRecipe(ingredients, PlatformOutput.read(buffer), level);
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeInt(level);
        RecipeIo.writeIngredients(buffer, ingredients);
        output.write(buffer);
    }
}
