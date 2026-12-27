package com.tonywww.dustandash.content.reactor.chamber;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformOutput;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * What neutrons make of an item. One recipe may have several steps: the longer the material stays in the beam, the further it gets.
 *
 * @param material  what the neutrons hit
 * @param additions what is added when they have done their work; the chamber may hold nothing else besides
 * @param steps     what comes out, in the order of the doses
 */
public record BombardmentRecipe(Part material, List<Part> additions, List<Step> steps) implements MachineRecipe {
    public static final int MAX_ADDITIONS = 9;
    public static final PlatformRecipes.Kind<BombardmentRecipe> KIND = PlatformRecipes.register(
        "bombardment", BombardmentRecipe::fromJson, BombardmentRecipe::fromNetwork);

    /** Some items of a kind. */
    public record Part(PlatformIngredient ingredient, int count) {
    }

    /**
     * @param dose    the neutrons for each item of the material
     * @param outputs what becomes of {@link #material} and {@link #additions}
     */
    public record Step(int dose, List<PlatformOutput> outputs) {
        public List<ItemStack> results() {
            return outputs.stream().map(PlatformOutput::stack).toList();
        }
    }

    public static void bootstrap() {
    }

    /** Whether the recipe has a use for every one of {@code stacks}, which may be fewer than it needs. */
    public boolean allows(Collection<ItemStack> stacks) {
        return stacks.stream().allMatch(stack -> stack.isEmpty() || additionOf(stack) >= 0);
    }

    /** Which of the {@link #additions} {@code stack} belongs to, or -1. */
    public int additionOf(ItemStack stack) {
        for (int index = 0; index < additions.size(); index++) {
            if (additions.get(index).ingredient().test(stack)) {
                return index;
            }
        }
        return -1;
    }

    /** Whether {@code stacks} has some of everything that is added, and nothing else. */
    public boolean asksFor(Collection<ItemStack> stacks) {
        return allows(stacks) && additions.stream().allMatch(part -> stacks.stream().anyMatch(part.ingredient()::test));
    }

    /** The last step that is reached with {@code dose}, or -1. */
    public int stepAt(int dose) {
        int reached = -1;
        while (reached + 1 < steps.size() && steps.get(reached + 1).dose() <= dose) {
            reached++;
        }
        return reached;
    }

    @Override
    public boolean matches(Container slots) {
        List<ItemStack> added = new ArrayList<>();
        for (int slot = 1; slot < slots.getContainerSize(); slot++) {
            added.add(slots.getItem(slot));
        }
        return material.ingredient().test(slots.getItem(0)) && asksFor(added);
    }

    @Override
    public List<PlatformIngredient> ingredients() {
        return Stream.concat(Stream.of(material), additions.stream()).map(Part::ingredient).toList();
    }

    @Override
    public ItemStack result() {
        return steps.get(steps.size() - 1).results().get(0);
    }

    private static BombardmentRecipe fromJson(JsonObject json) {
        JsonArray added = GsonHelper.getAsJsonArray(json, "additions", new JsonArray());
        if (added.size() > MAX_ADDITIONS) {
            throw new JsonSyntaxException("At most " + MAX_ADDITIONS + " additions allowed, found " + added.size());
        }
        List<Part> additions = new ArrayList<>();
        added.forEach(element -> additions.add(readPart(GsonHelper.convertToJsonObject(element, "addition"))));
        List<Step> steps = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "steps")) {
            JsonObject step = GsonHelper.convertToJsonObject(element, "step");
            List<PlatformOutput> outputs = new ArrayList<>();
            GsonHelper.getAsJsonArray(step, "outputs").forEach(output -> outputs.add(PlatformOutput.readStack(GsonHelper.convertToJsonObject(output, "output"))));
            int dose = GsonHelper.getAsInt(step, "dose");
            if (dose < 1 || outputs.isEmpty()) {
                throw new JsonSyntaxException("A step needs a dose and an output");
            }
            steps.add(new Step(dose, List.copyOf(outputs)));
        }
        if (steps.isEmpty()) {
            throw new JsonSyntaxException("No steps");
        }
        steps.sort(Comparator.comparingInt(Step::dose));
        return new BombardmentRecipe(readPart(GsonHelper.getAsJsonObject(json, "material")), List.copyOf(additions), List.copyOf(steps));
    }

    private static Part readPart(JsonObject json) {
        int count = GsonHelper.getAsInt(json, "count", 1);
        if (count < 1) {
            throw new JsonSyntaxException("Invalid count " + count);
        }
        return new Part(PlatformIngredient.read(json.get("ingredient")), count);
    }

    private static BombardmentRecipe fromNetwork(FriendlyByteBuf buffer) {
        Part material = readPart(buffer);
        List<Part> additions = new ArrayList<>();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            additions.add(readPart(buffer));
        }
        List<Step> steps = new ArrayList<>();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            int dose = buffer.readVarInt();
            List<PlatformOutput> outputs = new ArrayList<>();
            for (int more = buffer.readVarInt(); more > 0; more--) {
                outputs.add(PlatformOutput.read(buffer));
            }
            steps.add(new Step(dose, List.copyOf(outputs)));
        }
        return new BombardmentRecipe(material, List.copyOf(additions), List.copyOf(steps));
    }

    private static Part readPart(FriendlyByteBuf buffer) {
        return new Part(PlatformIngredient.read(buffer), buffer.readVarInt());
    }

    private static void writePart(FriendlyByteBuf buffer, Part part) {
        part.ingredient().write(buffer);
        buffer.writeVarInt(part.count());
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        writePart(buffer, material);
        buffer.writeVarInt(additions.size());
        additions.forEach(part -> writePart(buffer, part));
        buffer.writeVarInt(steps.size());
        for (Step step : steps) {
            buffer.writeVarInt(step.dose());
            buffer.writeVarInt(step.outputs().size());
            step.outputs().forEach(output -> output.write(buffer));
        }
    }
}
