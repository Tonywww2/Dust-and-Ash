package com.tonywww.dustandash.content.machine.ionizer;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.core.recipe.RecipeIo;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformOutput;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Turns the block below the ionizer into another one and drops up to four items.
 *
 * @param ingredients    what the slots 1 to 5 need: material, container, dust and the two electrodes
 * @param powerCost      electrons taken from slot 0
 * @param tick           steps of progress it takes
 * @param costElectrodes whether the electrodes are used up
 */
public record IonizerRecipe(List<PlatformIngredient> ingredients, Block inputBlock, List<PlatformOutput> outputs, int powerCost, int tick,
                            boolean costElectrodes, Block outputBlock) implements MachineRecipe {
    public static final int MAX_SLOTS = 5;
    public static final int OUTPUT_SLOTS = 4;
    public static final PlatformRecipes.Kind<IonizerRecipe> KIND = PlatformRecipes.register("ionizer", IonizerRecipe::fromJson, IonizerRecipe::fromNetwork);

    public static void bootstrap() {
    }

    @Override
    public boolean matches(Container slots) {
        if (slots.getItem(0).getCount() < powerCost) {
            return false;
        }
        for (int index = 0; index < MAX_SLOTS; index++) {
            if (!RecipeIo.accepts(ingredients.get(index), slots.getItem(index + 1))) {
                return false;
            }
        }
        return true;
    }

    /** What the ionizer drops; some may be empty. */
    public List<ItemStack> results() {
        return outputs.stream().map(PlatformOutput::stack).toList();
    }

    private static IonizerRecipe fromJson(JsonObject json) {
        int powerCost = GsonHelper.getAsInt(json, "cost");
        int tick = GsonHelper.getAsInt(json, "tick");
        boolean costElectrodes = GsonHelper.getAsBoolean(json, "costElectrodes");
        Block inputBlock = block(GsonHelper.getAsString(json, "inputBlock"));
        Block outputBlock = block(GsonHelper.getAsString(json, "outputBlock"));
        return new IonizerRecipe(RecipeIo.readIngredients(json, "ingredients", MAX_SLOTS, true), inputBlock,
            RecipeIo.readOutputs(json, "outputs", OUTPUT_SLOTS, true), powerCost, tick, costElectrodes, outputBlock);
    }

    private static Block block(String id) {
        Block block = PlatformBlocks.byId(id);
        if (block == null) {
            throw new JsonSyntaxException("Unknown block " + id);
        }
        return block;
    }

    private static IonizerRecipe fromNetwork(FriendlyByteBuf buffer) {
        List<PlatformIngredient> ingredients = RecipeIo.readIngredients(buffer, "ingredients", MAX_SLOTS);
        Block inputBlock = block(buffer.readUtf());
        List<PlatformOutput> outputs = RecipeIo.readOutputs(buffer, "outputs", OUTPUT_SLOTS);
        int tick = buffer.readVarInt();
        int powerCost = buffer.readVarInt();
        boolean costElectrodes = buffer.readBoolean();
        return new IonizerRecipe(ingredients, inputBlock, outputs, powerCost, tick, costElectrodes, block(buffer.readUtf()));
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        RecipeIo.writeIngredients(buffer, ingredients);
        buffer.writeUtf(PlatformBlocks.id(inputBlock));
        RecipeIo.writeOutputs(buffer, outputs);
        buffer.writeVarInt(tick);
        buffer.writeVarInt(powerCost);
        buffer.writeBoolean(costElectrodes);
        buffer.writeUtf(PlatformBlocks.id(outputBlock));
    }
}
