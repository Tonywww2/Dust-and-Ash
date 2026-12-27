package com.tonywww.dustandash.platform;

import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.item.PlatformBlockItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
//? if forge {
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
*///?}

/**
 * Deferred registration without loader types. Business classes declare entries in static fields and keep the returned
 * {@link Supplier}; the module entries touch those classes while the mod is constructed.
 * <p>
 * Entries are registered in the order of their declaration, except for names passed to {@link #reserve} first: those keep
 * the reserved order whichever module declares them, so moving code between modules never changes numeric ids.
 */
public final class PlatformRegistry {
    private static final Map<ResourceKey<?>, Map<String, Entry<?>>> REGISTRIES = new LinkedHashMap<>();
    private static final List<Attributes> ATTRIBUTES = new ArrayList<>();
    private static boolean bound;

    private PlatformRegistry() {
    }

    private record Attributes(Supplier<? extends EntityType<? extends LivingEntity>> type, Supplier<AttributeSupplier.Builder> attributes) {
    }

    private static final class Entry<T> implements Supplier<T> {
        private final String name;
        private Supplier<? extends T> factory;
        private Supplier<? extends T> registered;

        private Entry(String name) {
            this.name = name;
        }

        @Override
        public T get() {
            if (registered == null) {
                throw new IllegalStateException(ModInfo.MOD_ID + ":" + name + " is not registered yet");
            }
            return registered.get();
        }
    }

    /**
     * Fixes the order of {@code names} in {@code registry}, after the entries that are declared already. Every reserved name
     * must be declared before {@link #bind}.
     */
    public static void reserve(ResourceKey<? extends Registry<?>> registry, List<String> names) {
        Map<String, Entry<?>> entries = entries(registry);
        for (String name : names) {
            if (entries.putIfAbsent(name, new Entry<>(name)) != null) {
                throw new IllegalStateException(registry + " entry " + name + " is declared or reserved already");
            }
        }
    }

    /** The name an entry of this class was declared with. */
    public static String name(Supplier<?> entry) {
        return ((Entry<?>) entry).name;
    }

    /** Registers {@code dustandash:<name>} in any registry. */
    @SuppressWarnings("unchecked")
    public static <T, I extends T> Supplier<I> register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends I> factory) {
        if (bound) {
            throw new IllegalStateException(name + " declared after registration was bound");
        }
        Entry<I> entry = (Entry<I>) entries(registry).computeIfAbsent(name, Entry::new);
        if (entry.factory != null) {
            throw new IllegalStateException("Duplicate " + registry + " entry " + name);
        }
        entry.factory = factory;
        return entry;
    }

    private static Map<String, Entry<?>> entries(ResourceKey<?> registry) {
        return REGISTRIES.computeIfAbsent(registry, key -> new LinkedHashMap<>());
    }

    /** Registers an item; {@code factory} receives properties prepared for the running version. */
    public static Supplier<Item> item(String name, Function<Item.Properties, ? extends Item> factory, UnaryOperator<Item.Properties> properties) {
        return register(Registries.ITEM, name, () -> factory.apply(properties.apply(itemProperties(name))));
    }

    /** Registers an item without behaviour. */
    public static Supplier<Item> item(String name, int stackSize) {
        return item(name, Item::new, properties -> properties.stacksTo(stackSize));
    }

    /** Registers a block and its item; {@code properties} is asked when the block registry is filled. */
    public static Supplier<Block> block(String name, Function<BlockBehaviour.Properties, ? extends Block> factory, Supplier<BlockBehaviour.Properties> properties) {
        Supplier<Block> block = blockWithoutItem(name, factory, properties);
        register(Registries.ITEM, name, () -> new PlatformBlockItem(block.get(), blockItemProperties(name)));
        return block;
    }

    /** Registers a block that nobody can carry. */
    public static Supplier<Block> blockWithoutItem(String name, Function<BlockBehaviour.Properties, ? extends Block> factory,
                                                   Supplier<BlockBehaviour.Properties> properties) {
        return register(Registries.BLOCK, name, () -> factory.apply(blockProperties(name, properties.get())));
    }

    /** Creates block entities for {@link #blockEntity}. */
    @FunctionalInterface
    public interface BlockEntityFactory<T extends BlockEntity> {
        T create(BlockPos pos, BlockState state);
    }

    /** Registers a block entity type valid for these blocks. */
    @SafeVarargs
    public static <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(String name, BlockEntityFactory<T> factory, Supplier<? extends Block>... blocks) {
        return register(Registries.BLOCK_ENTITY_TYPE, name, () -> {
            Block[] valid = Arrays.stream(blocks).map(Supplier::get).toArray(Block[]::new);
            //? if >=26.1 {
            /*return new BlockEntityType<>(factory::create, valid);
            *///?} else {
            return BlockEntityType.Builder.of(factory::create, valid).build(null);
            //?}
        });
    }

    /** Registers an entity type; {@code settings} sets its size and tracking. */
    public static <T extends Entity> Supplier<EntityType<T>> entity(String name, EntityType.EntityFactory<T> factory, MobCategory category,
                                                                  UnaryOperator<EntityType.Builder<T>> settings) {
        return register(Registries.ENTITY_TYPE, name, () -> {
            EntityType.Builder<T> builder = settings.apply(EntityType.Builder.of(factory, category));
            //? if >=26.1 {
            /*return builder.build(PlatformIdentifier.key(Registries.ENTITY_TYPE, name));
            *///?} else {
            return builder.build(name);
            //?}
        });
    }

    /** Registers the type of a living entity; {@code attributes} are what it has by nature. */
    public static <T extends LivingEntity> Supplier<EntityType<T>> livingEntity(String name, EntityType.EntityFactory<T> factory, MobCategory category,
                                                                              UnaryOperator<EntityType.Builder<T>> settings,
                                                                              Supplier<AttributeSupplier.Builder> attributes) {
        Supplier<EntityType<T>> type = entity(name, factory, category, settings);
        ATTRIBUTES.add(new Attributes(type, attributes));
        return type;
    }

    /** Registers a particle without parameters that respects the particle setting. */
    public static Supplier<SimpleParticleType> particle(String name) {
        return register(Registries.PARTICLE_TYPE, name, () -> new SimpleParticleType(false));
    }

    /** Registers a creative tab with a translated title; icon and entries are resolved when the tab is built. */
    public static Supplier<CreativeModeTab> creativeTab(String name, String titleKey, Supplier<? extends ItemLike> icon, List<? extends Supplier<? extends ItemLike>> entries) {
        return register(Registries.CREATIVE_MODE_TAB, name, () -> CreativeModeTab.builder()
            .icon(() -> new ItemStack(icon.get()))
            .title(Component.translatable(titleKey))
            .displayItems((parameters, output) -> entries.forEach(entry -> output.accept(entry.get())))
            .build());
    }

    private static Item.Properties itemProperties(String name) {
        //? if >=26.1 {
        /*return new Item.Properties().setId(PlatformIdentifier.key(Registries.ITEM, name));
        *///?} else {
        return new Item.Properties();
        //?}
    }

    private static Item.Properties blockItemProperties(String name) {
        //? if >=26.1 {
        /*return itemProperties(name).useBlockDescriptionPrefix();
        *///?} else {
        return itemProperties(name);
        //?}
    }

    private static BlockBehaviour.Properties blockProperties(String name, BlockBehaviour.Properties properties) {
        //? if >=26.1 {
        /*return properties.setId(PlatformIdentifier.key(Registries.BLOCK, name));
        *///?} else {
        return properties;
        //?}
    }

    /** Hands every entry to the loader. Called once by {@link ModEntrypoint} after all modules have declared theirs. */
    static void bind(IEventBus modBus) {
        bound = true;
        REGISTRIES.forEach((registry, entries) -> bind(modBus, registry, entries));
        modBus.addListener((EntityAttributeCreationEvent event) ->
            ATTRIBUTES.forEach(entry -> event.put(entry.type().get(), entry.attributes().get().build())));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void bind(IEventBus modBus, ResourceKey<?> registry, Map<String, Entry<?>> entries) {
        DeferredRegister register = DeferredRegister.create((ResourceKey) registry, ModInfo.MOD_ID);
        for (Entry<?> entry : entries.values()) {
            if (entry.factory == null) {
                throw new IllegalStateException("Reserved " + registry + " entry was never declared: " + entry.name);
            }
            ((Entry) entry).registered = register.register(entry.name, (Supplier) entry.factory);
        }
        register.register(modBus);
    }
}
