package com.tonywww.dustandash.platform.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Files of the data packs. */
public final class PlatformData {
    private static final String JSON = ".json";

    private PlatformData() {
    }

    /** Something else each time the data packs are loaded. */
    public static Object version(MinecraftServer server) {
        return server.getResourceManager();
    }

    /** {@code data/dustandash/<path>} of every data pack that has it, beginning with the one that counts. Broken files are left out and logged. */
    public static List<JsonElement> read(MinecraftServer server, String path) {
        List<JsonElement> files = new ArrayList<>();
        for (Resource file : server.getResourceManager().getResourceStack(PlatformIdentifier.id(path))) {
            read(path, file, files);
        }
        return files;
    }

    /**
     * Every file {@code data/<namespace>/<folder>/<path>.json} of the data packs, by {@code namespace:path}. Each has the one that counts
     * first and then those of the packs below, as {@link #read}.
     */
    public static Map<String, List<JsonElement>> readAll(MinecraftServer server, String folder) {
        Map<String, List<JsonElement>> all = new TreeMap<>();
        server.getResourceManager().listResourceStacks(folder, file -> file.getPath().endsWith(JSON)).forEach((file, versions) -> {
            String path = file.getPath();
            List<JsonElement> files = all.computeIfAbsent(file.getNamespace() + ":" + path.substring(folder.length() + 1, path.length() - JSON.length()),
                id -> new ArrayList<>());
            versions.forEach(version -> read(file.toString(), version, files));
        });
        return all;
    }

    private static void read(String name, Resource file, List<JsonElement> files) {
        try (Reader reader = file.openAsReader()) {
            files.add(0, JsonParser.parseReader(reader));
        } catch (IOException | JsonParseException exception) {
            ModInfo.LOGGER.error("Could not read {} from {}", name, file.sourcePackId(), exception);
        }
    }
}
