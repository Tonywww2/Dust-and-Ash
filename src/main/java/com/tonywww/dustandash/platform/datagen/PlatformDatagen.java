package com.tonywww.dustandash.platform.datagen;

import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Writes the data files. They exist once, in the format of Forge 1.20.1, so only that version has a data run; the build
 * converts them for the other versions (docs/MULTIVERSION.md).
 */
public final class PlatformDatagen {
    private static final List<Generator> GENERATORS = new ArrayList<>();

    private record Generator(String name, Consumer<Output> body) {
    }

    /** The kinds of data files and their folders. */
    public enum Kind {
        RECIPE("recipes"),
        LOOT_TABLE("loot_tables"),
        ADVANCEMENT("advancements"),
        ITEM_TAG("tags/items"),
        BLOCK_TAG("tags/blocks");

        private final String folder;

        Kind(String folder) {
            this.folder = folder;
        }
    }

    /** Receives the generated files. */
    @FunctionalInterface
    public interface Output {
        /**
         * @param id {@code namespace:path}; a second file of the same kind and id fails the data run
         */
        void write(Kind kind, String id, JsonElement json);
    }

    private PlatformDatagen() {
    }

    /** Runs {@code body} once in every data run. If it throws, the run fails. */
    public static void register(String name, Consumer<Output> body) {
        GENERATORS.add(new Generator(name, body));
    }

    /** Called by the loader entrypoint. */
    public static void bind(IEventBus modBus) {
        modBus.addListener((GatherDataEvent event) -> {
            Set<Path> written = new HashSet<>();
            for (Generator generator : GENERATORS) {
                event.getGenerator().addProvider(event.includeServer(), provider(event.getGenerator().getPackOutput(), generator, written));
            }
        });
    }

    private static DataProvider provider(PackOutput output, Generator generator, Set<Path> written) {
        Path data = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        return new DataProvider() {
            @Override
            public CompletableFuture<?> run(CachedOutput cache) {
                List<CompletableFuture<?>> writes = new ArrayList<>();
                generator.body().accept((kind, id, json) -> {
                    String[] parts = id.split(":", 2);
                    Path file = data.resolve(parts[0]).resolve(kind.folder).resolve(parts[1] + ".json");
                    if (!written.add(file)) {
                        throw new IllegalStateException("Generated twice: " + file);
                    }
                    writes.add(DataProvider.saveStable(cache, json, file));
                });
                return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
            }

            @Override
            public String getName() {
                return "Dust and Ash: " + generator.name();
            }
        };
    }
}
