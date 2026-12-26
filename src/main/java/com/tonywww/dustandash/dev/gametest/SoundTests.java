package com.tonywww.dustandash.dev.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.core.sound.ModSounds;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import net.minecraft.core.registries.BuiltInRegistries;

/** The sounds that are declared in code and those in {@code sounds.json}, which only the client reads. */
final class SoundTests {
    private SoundTests() {
    }

    static void register() {
        PlatformGameTests.register("sound/declared", 20, SoundTests::declared);
        PlatformGameTests.register("sound/legacy", 20, SoundTests::legacy);
    }

    /** Every sound has an entry, and every entry belongs to a sound. */
    private static void declared(GameTestContext context) {
        JsonObject entries = context.asset("sounds.json");
        for (var id : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (id.getNamespace().equals(ModInfo.MOD_ID)) {
                context.check(entries.has(id.getPath()), "sounds.json does not have " + id);
            }
        }
        for (String name : entries.keySet()) {
            context.check(name.startsWith(ModSounds.LEGACY) || BuiltInRegistries.SOUND_EVENT.containsKey(PlatformIdentifier.id(name)), "Nothing declares " + name);
        }
    }

    /** This version of the game still has the vanilla sounds the mod's have replaced. */
    private static void legacy(GameTestContext context) {
        JsonObject entries = context.asset("sounds.json");
        for (String name : entries.keySet()) {
            if (name.startsWith(ModSounds.LEGACY)) {
                for (JsonElement sound : entries.getAsJsonObject(name).getAsJsonArray("sounds")) {
                    String vanilla = sound.getAsJsonObject().get("name").getAsString();
                    context.check(BuiltInRegistries.SOUND_EVENT.containsKey(PlatformIdentifier.tryParse(vanilla)), "This version has no sound " + vanilla);
                }
            }
        }
    }
}
