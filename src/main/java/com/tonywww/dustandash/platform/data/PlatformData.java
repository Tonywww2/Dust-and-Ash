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

/** Files of the data packs. */
public final class PlatformData {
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
            try (Reader reader = file.openAsReader()) {
                files.add(0, JsonParser.parseReader(reader));
            } catch (IOException | JsonParseException exception) {
                ModInfo.LOGGER.error("Could not read {} from {}", path, file.sourcePackId(), exception);
            }
        }
        return files;
    }
}
