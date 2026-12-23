package com.tonywww.dustandash.platform.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
//? if forge {
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
//?} else {
/*import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
*///?}

/** What happens to players on the server, without loader event types. Register handlers while the mod is constructed. */
public final class PlatformPlayerEvents {
    private static final List<Consumer<ServerPlayer>> TICK_END = new ArrayList<>();
    private static final List<Consumer<ServerPlayer>> LOGIN = new ArrayList<>();
    private static final List<Consumer<ServerPlayer>> LOGOUT = new ArrayList<>();
    private static final List<Consumer<ServerPlayer>> DIMENSION_CHANGED = new ArrayList<>();
    private static final List<Consumer<ServerPlayer>> RESPAWN = new ArrayList<>();
    private static final List<BiConsumer<Player, Player>> COPIED = new ArrayList<>();
    private static final List<BiPredicate<ServerPlayer, GameType>> GAME_MODE = new ArrayList<>();

    private PlatformPlayerEvents() {
    }

    /** After each tick of a player. */
    public static void onTickEnd(Consumer<ServerPlayer> handler) {
        TICK_END.add(handler);
    }

    public static void onLogin(Consumer<ServerPlayer> handler) {
        LOGIN.add(handler);
    }

    public static void onLogout(Consumer<ServerPlayer> handler) {
        LOGOUT.add(handler);
    }

    public static void onDimensionChanged(Consumer<ServerPlayer> handler) {
        DIMENSION_CHANGED.add(handler);
    }

    public static void onRespawn(Consumer<ServerPlayer> handler) {
        RESPAWN.add(handler);
    }

    /** The game replaces a player object, after death or on the way back from the End: (old, new). */
    public static void onCopied(BiConsumer<Player, Player> handler) {
        COPIED.add(handler);
    }

    /** Decides whether a player may change to a game mode; one {@code false} keeps the current mode. */
    public static void onGameModeChange(BiPredicate<ServerPlayer, GameType> allowed) {
        GAME_MODE.add(allowed);
    }

    /** Called once by the loader entrypoint. */
    public static void bind() {
        //? if forge {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.PlayerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                run(TICK_END, event.player);
            }
        });
        //?} else {
        /*var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerTickEvent.Post event) -> run(TICK_END, event.getEntity()));
        *///?}
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> run(LOGIN, event.getEntity()));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> run(LOGOUT, event.getEntity()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> run(DIMENSION_CHANGED, event.getEntity()));
        bus.addListener((PlayerEvent.PlayerRespawnEvent event) -> run(RESPAWN, event.getEntity()));
        bus.addListener((PlayerEvent.Clone event) -> COPIED.forEach(handler -> handler.accept(event.getOriginal(), event.getEntity())));
        bus.addListener((PlayerEvent.PlayerChangeGameModeEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player
                    && GAME_MODE.stream().anyMatch(allowed -> !allowed.test(player, event.getNewGameMode()))) {
                event.setCanceled(true);
            }
        });
    }

    private static void run(List<Consumer<ServerPlayer>> handlers, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            handlers.forEach(handler -> handler.accept(serverPlayer));
        }
    }
}
