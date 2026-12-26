package com.tonywww.dustandash.platform.level;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
//? if forge {
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
//?} else {
/*import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
*///?}

/** What happens to the worlds of the server, without loader event types. Register handlers while the mod is constructed. */
public final class PlatformLevelEvents {
    private static final List<Consumer<ServerLevel>> TICK_END = new ArrayList<>();
    private static final List<Consumer<ServerLevel>> SAVE = new ArrayList<>();
    private static final List<Consumer<ServerLevel>> UNLOAD = new ArrayList<>();

    private PlatformLevelEvents() {
    }

    /** After each tick of a world. */
    public static void onTickEnd(Consumer<ServerLevel> handler) {
        TICK_END.add(handler);
    }

    /** A world is being saved as a whole. What has changed before the last save but one is on the disk by now. */
    public static void onSave(Consumer<ServerLevel> handler) {
        SAVE.add(handler);
    }

    /** The world is gone, mostly because the server stops. */
    public static void onUnload(Consumer<ServerLevel> handler) {
        UNLOAD.add(handler);
    }

    /** Called once by the loader entrypoint. */
    public static void bind() {
        //? if forge {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.LevelTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                run(TICK_END, event.level);
            }
        });
        //?} else {
        /*var bus = NeoForge.EVENT_BUS;
        bus.addListener((LevelTickEvent.Post event) -> run(TICK_END, event.getLevel()));
        *///?}
        bus.addListener((LevelEvent.Save event) -> run(SAVE, event.getLevel()));
        bus.addListener((LevelEvent.Unload event) -> run(UNLOAD, event.getLevel()));
    }

    private static void run(List<Consumer<ServerLevel>> handlers, LevelAccessor level) {
        if (level instanceof ServerLevel serverLevel) {
            handlers.forEach(handler -> handler.accept(serverLevel));
        }
    }
}
