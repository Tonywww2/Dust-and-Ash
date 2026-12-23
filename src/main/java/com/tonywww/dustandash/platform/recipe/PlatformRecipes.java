package com.tonywww.dustandash.platform.recipe;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.PlatformRegistry;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
//? if forge {
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
//?} else {
/*import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.crafting.RecipeInput;
import org.jetbrains.annotations.Nullable;
import java.util.stream.Stream;
*///?}
//? if neoforge && <26.1 {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;
*///?}
//? if >=26.1 {
/*import com.tonywww.dustandash.platform.Platform;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeMap;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
*///?}

/**
 * The mod's recipe types. A machine describes its recipe as a {@link MachineRecipe} with a reader for JSON and one for the
 * network; here the recipe manager holds it inside a vanilla recipe, whose interface differs between the nodes.
 */
public final class PlatformRecipes {
    private static final List<Kind<?>> KINDS = new ArrayList<>();

    private PlatformRecipes() {
    }

    /** A loaded recipe with its id, {@code namespace:path}. There is one recipe for each id, so the id decides about equality. */
    public record Loaded<R>(String id, R recipe) {
        @Override
        public boolean equals(Object other) {
            return other instanceof Loaded<?> loaded && loaded.id.equals(id);
        }

        @Override
        public int hashCode() {
            return id.hashCode();
        }
    }

    /** Finds the recipe that a machine's slots fulfil and tries the last one first. Every machine has its own. */
    @FunctionalInterface
    public interface Finder<R> {
        Optional<Loaded<R>> find(Container slots, Level level);
    }

    /** Registers the recipe type and serializer {@code dustandash:<name>}. Call while the mod is constructed. */
    public static <R extends MachineRecipe> Kind<R> register(String name, Function<JsonObject, R> json, Function<FriendlyByteBuf, R> network) {
        Kind<R> kind = new Kind<>(name, json, network);
        KINDS.add(kind);
        kind.type = PlatformRegistry.register(Registries.RECIPE_TYPE, name, () -> RecipeType.simple(PlatformIdentifier.id(name)));
        kind.serializer = PlatformRegistry.register(Registries.RECIPE_SERIALIZER, name, () -> createSerializer(kind));
        return kind;
    }

    /** A registered recipe type. */
    public static final class Kind<R extends MachineRecipe> {
        private final String name;
        private final Function<JsonObject, R> json;
        private final Function<FriendlyByteBuf, R> network;
        private Supplier<RecipeType<SlotRecipe<R>>> type;
        private Supplier<RecipeSerializer<SlotRecipe<R>>> serializer;

        private Kind(String name, Function<JsonObject, R> json, Function<FriendlyByteBuf, R> network) {
            this.name = name;
            this.json = json;
            this.network = network;
        }

        /** The type is registered as {@code dustandash:<name>}. */
        public String name() {
            return name;
        }

        //? if forge {
        public Finder<R> finder() {
            RecipeManager.CachedCheck<Container, SlotRecipe<R>> check = RecipeManager.createCheck(type.get());
            return (slots, level) -> check.getRecipeFor(slots, level).map(SlotRecipe::loaded);
        }

        /** Every loaded recipe of the type, on both sides. */
        public List<Loaded<R>> all(Level level) {
            return level.getRecipeManager().getAllRecipesFor(type.get()).stream().map(SlotRecipe::loaded).toList();
        }
        //?}

        //? if neoforge && <26.1 {
        /*public Finder<R> finder() {
            RecipeManager.CachedCheck<Slots, SlotRecipe<R>> check = RecipeManager.createCheck(type.get());
            return (slots, level) -> check.getRecipeFor(new Slots(slots), level)
                .map(holder -> new Loaded<>(holder.id().toString(), holder.value().data()));
        }

        public List<Loaded<R>> all(Level level) {
            return level.getRecipeManager().getAllRecipesFor(type.get()).stream()
                .map(holder -> new Loaded<>(holder.id().toString(), holder.value().data())).toList();
        }
        *///?}

        //? if >=26.1 {
        /*public Finder<R> finder() {
            RecipeManager.CachedCheck<Slots, SlotRecipe<R>> check = RecipeManager.createCheck(type.get());
            return (slots, level) -> level instanceof ServerLevel serverLevel ? check.getRecipeFor(new Slots(slots), serverLevel)
                .map(holder -> new Loaded<>(holder.id().identifier().toString(), holder.value().data())) : Optional.empty();
        }

        /^* Every loaded recipe of the type; a client has what the server sent with the last data pack sync. ^/
        public List<Loaded<R>> all(Level level) {
            RecipeMap recipes = level instanceof ServerLevel serverLevel ? serverLevel.recipeAccess().recipeMap() : clientRecipes;
            return recipes.byType(type.get()).stream()
                .map(holder -> new Loaded<>(holder.id().identifier().toString(), holder.value().data())).toList();
        }
        *///?}

        /** Sends a recipe through the network format and back, as the sync to clients does. For checks. */
        public R networkRoundTrip(Level level, R recipe) {
            //? if forge {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            //?} else {
            /*RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            *///?}
            try {
                recipe.write(buffer);
                R read = network.apply(buffer);
                if (buffer.isReadable()) {
                    throw new IllegalStateException(buffer.readableBytes() + " bytes left after reading a recipe");
                }
                return read;
            } finally {
                buffer.release();
            }
        }
    }

    //? if forge {
    /** Nothing to do: every recipe is synced. Called by the loader entrypoint. */
    public static void bindSync() {
    }

    private record SlotRecipe<R extends MachineRecipe>(ResourceLocation id, Kind<R> kind, R data) implements Recipe<Container> {
        private Loaded<R> loaded() {
            return new Loaded<>(id.toString(), data);
        }

        @Override
        public boolean matches(Container slots, Level level) {
            return data.matches(slots);
        }

        @Override
        public ItemStack assemble(Container slots, RegistryAccess registries) {
            return data.result().copy();
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return true;
        }

        @Override
        public ItemStack getResultItem(RegistryAccess registries) {
            return data.result();
        }

        @Override
        public NonNullList<Ingredient> getIngredients() {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            data.ingredients().forEach(ingredient -> ingredients.add(ingredient.nativeIngredient()));
            return ingredients;
        }

        @Override
        public boolean isSpecial() {
            return true;
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return kind.serializer.get();
        }

        @Override
        public RecipeType<?> getType() {
            return kind.type.get();
        }
    }

    private static <R extends MachineRecipe> RecipeSerializer<SlotRecipe<R>> createSerializer(Kind<R> kind) {
        return new RecipeSerializer<>() {
            @Override
            public SlotRecipe<R> fromJson(ResourceLocation id, JsonObject json) {
                return new SlotRecipe<>(id, kind, kind.json.apply(json));
            }

            @Override
            public SlotRecipe<R> fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
                return new SlotRecipe<>(id, kind, kind.network.apply(buffer));
            }

            @Override
            public void toNetwork(FriendlyByteBuf buffer, SlotRecipe<R> recipe) {
                recipe.data().write(buffer);
            }
        };
    }
    //?} else {
    /*/^* The machine's slots as vanilla's recipe input. ^/
    private record Slots(Container container) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return container.getItem(index);
        }

        @Override
        public int size() {
            return container.getContainerSize();
        }
    }

    /^* Reads the recipe from the JSON of the data pack and keeps that JSON, which is also what gets written back. ^/
    private static final class JsonCodec<R extends MachineRecipe> extends MapCodec<SlotRecipe<R>> {
        private final Kind<R> kind;

        private JsonCodec(Kind<R> kind) {
            this.kind = kind;
        }

        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.empty();
        }

        @Override
        public <T> DataResult<SlotRecipe<R>> decode(DynamicOps<T> ops, MapLike<T> input) {
            try {
                JsonObject json = new JsonObject();
                input.entries().forEach(entry -> json.add(ops.getStringValue(entry.getFirst()).getOrThrow(),
                    ops.convertTo(JsonOps.INSTANCE, entry.getSecond())));
                DynamicOps<JsonElement> jsonOps = ops instanceof RegistryOps<?> registryOps
                    ? registryOps.withParent(JsonOps.INSTANCE) : JsonOps.INSTANCE;
                R data = PlatformIngredient.withOps(jsonOps, () -> kind.json.apply(json));
                return DataResult.success(new SlotRecipe<>(kind, data, json));
            } catch (RuntimeException exception) {
                return DataResult.error(() -> exception.getMessage() == null ? exception.toString() : exception.getMessage());
            }
        }

        @Override
        public <T> RecordBuilder<T> encode(SlotRecipe<R> recipe, DynamicOps<T> ops, RecordBuilder<T> builder) {
            if (recipe.source() == null) {
                return builder.withErrorsFrom(DataResult.error(() -> "The recipe came from the network and has no JSON"));
            }
            recipe.source().entrySet().forEach(entry -> builder.add(entry.getKey(), JsonOps.INSTANCE.convertTo(ops, entry.getValue())));
            return builder;
        }
    }

    private static <R extends MachineRecipe> StreamCodec<RegistryFriendlyByteBuf, SlotRecipe<R>> networkCodec(Kind<R> kind) {
        return StreamCodec.of((buffer, recipe) -> recipe.data().write(buffer),
            buffer -> new SlotRecipe<>(kind, kind.network.apply(buffer), null));
    }
    *///?}

    //? if neoforge && <26.1 {
    /*public static void bindSync() {
    }

    private record SlotRecipe<R extends MachineRecipe>(Kind<R> kind, R data, @Nullable JsonObject source) implements Recipe<Slots> {
        @Override
        public boolean matches(Slots slots, Level level) {
            return data.matches(slots.container());
        }

        @Override
        public ItemStack assemble(Slots slots, HolderLookup.Provider registries) {
            return data.result().copy();
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return true;
        }

        @Override
        public ItemStack getResultItem(HolderLookup.Provider registries) {
            return data.result();
        }

        @Override
        public NonNullList<Ingredient> getIngredients() {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            data.ingredients().forEach(ingredient -> ingredients.add(ingredient.nativeIngredient()));
            return ingredients;
        }

        @Override
        public boolean isSpecial() {
            return true;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return kind.serializer.get();
        }

        @Override
        public RecipeType<?> getType() {
            return kind.type.get();
        }
    }

    private static <R extends MachineRecipe> RecipeSerializer<SlotRecipe<R>> createSerializer(Kind<R> kind) {
        MapCodec<SlotRecipe<R>> codec = new JsonCodec<>(kind);
        StreamCodec<RegistryFriendlyByteBuf, SlotRecipe<R>> networkCodec = networkCodec(kind);
        return new RecipeSerializer<>() {
            @Override
            public MapCodec<SlotRecipe<R>> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, SlotRecipe<R>> streamCodec() {
                return networkCodec;
            }
        };
    }
    *///?}

    //? if >=26.1 {
    /*/^* What the server sent this client with the last data pack sync. ^/
    private static volatile RecipeMap clientRecipes = RecipeMap.EMPTY;

    /^* Servers only send the recipe types a mod asks for; recipe viewers need the mod's. Called by the loader entrypoint. ^/
    public static void bindSync() {
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> KINDS.forEach(kind -> event.sendRecipes(kind.type.get())));
        if (Platform.isPhysicalClient()) {
            NeoForge.EVENT_BUS.addListener((RecipesReceivedEvent event) -> clientRecipes = event.getRecipeMap());
            NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> clientRecipes = RecipeMap.EMPTY);
        }
    }

    private record SlotRecipe<R extends MachineRecipe>(Kind<R> kind, R data, @Nullable JsonObject source) implements Recipe<Slots> {
        @Override
        public boolean matches(Slots slots, Level level) {
            return data.matches(slots.container());
        }

        @Override
        public ItemStack assemble(Slots slots) {
            return data.result().copy();
        }

        @Override
        public boolean isSpecial() {
            return true;
        }

        @Override
        public boolean showNotification() {
            return false;
        }

        @Override
        public String group() {
            return "";
        }

        @Override
        public RecipeSerializer<? extends Recipe<Slots>> getSerializer() {
            return kind.serializer.get();
        }

        @Override
        public RecipeType<? extends Recipe<Slots>> getType() {
            return kind.type.get();
        }

        @Override
        public PlacementInfo placementInfo() {
            return PlacementInfo.NOT_PLACEABLE;
        }

        @Override
        public RecipeBookCategory recipeBookCategory() {
            return RecipeBookCategories.CRAFTING_MISC;
        }
    }

    private static <R extends MachineRecipe> RecipeSerializer<SlotRecipe<R>> createSerializer(Kind<R> kind) {
        return new RecipeSerializer<>(new JsonCodec<>(kind), networkCodec(kind));
    }
    *///?}
}
