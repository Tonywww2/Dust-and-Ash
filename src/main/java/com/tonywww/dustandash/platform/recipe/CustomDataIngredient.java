package com.tonywww.dustandash.platform.recipe;

//? if neoforge {
/*import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
*///?}
//? if neoforge && <26.1 {
/*import java.util.Arrays;
*///?}
//? if >=26.1 {
/*import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.SlotDisplay;
*///?}

/**
 * {@code dustandash:custom_data}, the ingredient that asks for part of an item's data. It stands in for
 * {@code forge:partial_nbt}, which reads the same data from the item's tag on Forge, so Forge has no such class; the
 * resource conversion of the build renames one to the other.
 */
//? if neoforge {
/*public final class CustomDataIngredient implements ICustomIngredient {
    private static final MapCodec<CustomDataIngredient> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
        Ingredient.CODEC.fieldOf("base").forGetter(value -> value.base),
        Codec.STRING.fieldOf("nbt").forGetter(value -> value.snbt)
    ).apply(builder, CustomDataIngredient::new));
    private static final DeferredRegister<IngredientType<?>> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, ModInfo.MOD_ID);
    private static final Supplier<IngredientType<CustomDataIngredient>> TYPE = TYPES.register("custom_data", () -> new IngredientType<>(CODEC));

    private final Ingredient base;
    private final String snbt;
    private final CompoundTag pattern;

    private CustomDataIngredient(Ingredient base, String snbt) {
        this.base = base;
        this.snbt = snbt;
        try {
            this.pattern = parse(snbt);
        } catch (CommandSyntaxException exception) {
            throw new IllegalArgumentException("Invalid ingredient data " + snbt, exception);
        }
    }

    /^* Called by the loader entrypoint. ^/
    public static void bind(IEventBus modBus) {
        TYPES.register(modBus);
    }

    @Override
    public boolean test(ItemStack stack) {
        return base.test(stack) && NbtUtils.compareNbt(pattern, PlatformItemData.read(stack), true);
    }

    /^* The base items with the data the ingredient asks for. ^/
    public List<ItemStack> stacks() {
        return baseStacks().peek(stack -> PlatformItemData.write(stack, pattern.copy())).toList();
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return TYPE.get();
    }

    //? if >=26.1 {
    /^private static CompoundTag parse(String snbt) throws CommandSyntaxException {
        return TagParser.parseCompoundFully(snbt);
    }

    private Stream<ItemStack> baseStacks() {
        return base.items().map(ItemStack::new);
    }

    @Override
    public Stream<Holder<Item>> items() {
        return base.items();
    }

    @Override
    public SlotDisplay display() {
        return new SlotDisplay.Composite(stacks().stream()
            .<SlotDisplay>map(stack -> new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(stack))).toList());
    }
    ^///?} else {
    private static CompoundTag parse(String snbt) throws CommandSyntaxException {
        return TagParser.parseTag(snbt);
    }

    private Stream<ItemStack> baseStacks() {
        return Arrays.stream(base.getItems()).map(ItemStack::copy);
    }

    @Override
    public Stream<ItemStack> getItems() {
        return stacks().stream();
    }
    //?}
}
*///?}
