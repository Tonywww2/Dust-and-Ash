package com.tonywww.dustandash.platform;

import com.tonywww.dustandash.core.ModInfo;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
//? if forge {
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
*///?}

/**
 * The mod's two config files, {@code dustandash-common.toml} and {@code dustandash-client.toml}. Each module declares its own
 * options in a {@link Section} while the mod is constructed; the entrypoint builds and registers the files afterwards.
 * Paths and names are what players' files hold, so they must not change when code moves.
 */
public final class PlatformConfig {
    private static final Section COMMON = new Section(null, null);
    private static final Section CLIENT = new Section(null, null);
    private static final List<Consumer<MinecraftServer>> COMMON_RELOAD = new ArrayList<>();
    private static boolean built;

    private PlatformConfig() {
    }

    /** The top level of the common file. */
    public static Section common() {
        return COMMON;
    }

    /** The top level of the file only the client reads. */
    public static Section client() {
        return CLIENT;
    }

    /** A table of a config file. Declaring a section again returns the one that exists, so modules can share it. */
    public static final class Section {
        private final String name;
        private final String description;
        private final List<Object> elements = new ArrayList<>();
        private String comment;

        private Section(String name, String description) {
            this.name = name;
            this.description = description;
        }

        /** The nested table {@code name}; the comment of the first declaration is kept. */
        public Section section(String name, String comment) {
            for (Object element : elements) {
                if (element instanceof Section section && section.name.equals(name)) {
                    return section;
                }
            }
            return add(new Section(name, comment));
        }

        /** Comment of the next option. */
        public Section comment(String text) {
            this.comment = text;
            return this;
        }

        public BooleanValue define(String name, boolean value) {
            String text = takeComment();
            return add(new BooleanValue(name, text, value));
        }

        public IntValue defineInRange(String name, int value, int min, int max) {
            String text = takeComment();
            return add(new IntValue(name, text, value, min, max));
        }

        public DoubleValue defineInRange(String name, double value, double min, double max) {
            String text = takeComment();
            return add(new DoubleValue(name, text, value, min, max));
        }

        /** A text; one that is not {@code valid} is replaced by {@code value}. */
        public TextValue define(String name, String value, Predicate<String> valid) {
            String text = takeComment();
            return add(new TextValue(name, text, value, valid));
        }

        /** Any number of texts, also none; those that are not {@code valid} are left out. */
        public ListValue defineList(String name, List<String> value, Predicate<String> valid) {
            String text = takeComment();
            return add(new ListValue(name, text, value, valid));
        }

        private String takeComment() {
            String text = comment;
            comment = null;
            return text;
        }

        private <E> E add(E element) {
            if (built) {
                throw new IllegalStateException("Config element declared after the files were built: " + element);
            }
            elements.add(element);
            return element;
        }
    }

    /** An option; {@link #get()} reads the loaded file. */
    private abstract static class Value<T> implements Supplier<T> {
        final String name;
        final String comment;
        Supplier<T> reader;

        private Value(String name, String comment) {
            this.name = name;
            this.comment = comment;
        }

        @Override
        public T get() {
            if (reader == null) {
                throw new IllegalStateException("Config option " + name + " read before the config was built");
            }
            return reader.get();
        }

        /** For tests: {@code task} finds {@code value} here, whatever the file holds. */
        public void during(T value, Runnable task) {
            Supplier<T> file = reader;
            reader = () -> value;
            try {
                task.run();
            } finally {
                reader = file;
            }
        }
    }

    public static final class BooleanValue extends Value<Boolean> {
        private final boolean initial;

        private BooleanValue(String name, String comment, boolean initial) {
            super(name, comment);
            this.initial = initial;
        }
    }

    public static final class IntValue extends Value<Integer> {
        private final int initial;
        private final int min;
        private final int max;

        private IntValue(String name, String comment, int initial, int min, int max) {
            super(name, comment);
            this.initial = initial;
            this.min = min;
            this.max = max;
        }
    }

    public static final class DoubleValue extends Value<Double> {
        private final double initial;
        private final double min;
        private final double max;

        private DoubleValue(String name, String comment, double initial, double min, double max) {
            super(name, comment);
            this.initial = initial;
            this.min = min;
            this.max = max;
        }
    }

    public static final class TextValue extends Value<String> {
        private final String initial;
        private final Predicate<String> valid;

        private TextValue(String name, String comment, String initial, Predicate<String> valid) {
            super(name, comment);
            this.initial = initial;
            this.valid = valid;
        }
    }

    public static final class ListValue extends Value<List<String>> {
        private final List<String> initial;
        private final Predicate<String> valid;

        private ListValue(String name, String comment, List<String> initial, Predicate<String> valid) {
            super(name, comment);
            this.initial = initial;
            this.valid = valid;
        }
    }

    //? if forge {
    private static ForgeConfigSpec commonSpec;

    /** Builds both files and gives them to the loader. Called once by {@link ModEntrypoint}. */
    static void register(IEventBus modBus) {
        built = true;
        commonSpec = build(COMMON);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, commonSpec);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, build(CLIENT));
        modBus.addListener(PlatformConfig::reloading);
    }

    private static ForgeConfigSpec build(Section root) {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        write(builder, root);
        return builder.build();
    }
    //?} else {
    /*private static ModConfigSpec commonSpec;

    static void register(IEventBus modBus, ModContainer container) {
        built = true;
        commonSpec = build(COMMON);
        //? if >=26.4 {
        /^// The loader's own name for this file would be dustandash-local.toml here.
        container.registerConfig(ModConfig.Type.LOCAL, commonSpec, ModInfo.MOD_ID + "-common.toml");
        ^///?} else {
        container.registerConfig(ModConfig.Type.COMMON, commonSpec);
        //?}
        container.registerConfig(ModConfig.Type.CLIENT, build(CLIENT));
        modBus.addListener(PlatformConfig::reloading);
    }

    private static ModConfigSpec build(Section root) {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        write(builder, root);
        return builder.build();
    }
    *///?}

    /** Runs {@code task} on the server thread after the common file changed while a server is running. */
    public static void onCommonReload(Consumer<MinecraftServer> task) {
        COMMON_RELOAD.add(task);
    }

    private static void reloading(ModConfigEvent.Reloading event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (event.getConfig().getSpec() == commonSpec && server != null) {
            server.execute(() -> COMMON_RELOAD.forEach(task -> task.accept(server)));
        }
    }

    //? if forge {
    private static void write(ForgeConfigSpec.Builder builder, Section section) {
    //?} else {
    /*private static void write(ModConfigSpec.Builder builder, Section section) {
    *///?}
        for (Object element : section.elements) {
            if (element instanceof Section nested) {
                builder.comment(nested.description).push(nested.name);
                write(builder, nested);
                builder.pop();
            } else if (element instanceof BooleanValue option) {
                option.reader = builder.comment(option.comment).define(option.name, option.initial)::get;
            } else if (element instanceof IntValue option) {
                option.reader = builder.comment(option.comment).defineInRange(option.name, option.initial, option.min, option.max)::get;
            } else if (element instanceof DoubleValue option) {
                option.reader = builder.comment(option.comment).defineInRange(option.name, option.initial, option.min, option.max)::get;
            } else if (element instanceof TextValue option) {
                option.reader = builder.comment(option.comment).define(option.name, option.initial,
                    value -> value instanceof String text && option.valid.test(text))::get;
            } else if (element instanceof ListValue option) {
                Supplier<List<? extends String>> texts = builder.comment(option.comment).defineListAllowEmpty(option.name, option.initial,
                    value -> value instanceof String text && option.valid.test(text))::get;
                option.reader = () -> List.copyOf(texts.get());
            }
        }
    }
}
