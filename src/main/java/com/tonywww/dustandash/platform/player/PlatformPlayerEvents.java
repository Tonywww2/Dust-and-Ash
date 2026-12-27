package com.tonywww.dustandash.platform.player;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
//? if forge {
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
//?} else {
/*import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
*///?}
//? if >=26.4 {
/*import net.minecraft.world.item.component.SwingAnimation;
*///?}

/** What happens to players on the server, without loader event types. Register handlers while the mod is constructed. */
public final class PlatformPlayerEvents {
    private static final List<Consumer<ServerPlayer>> TICK_END = new ArrayList<>();
    private static final List<Consumer<ServerPlayer>> LOGIN = new ArrayList<>();
    private static final List<Consumer<ServerPlayer>> DATA_SENT = new ArrayList<>();
    private static final List<Consumer<ServerPlayer>> LOGOUT = new ArrayList<>();
    private static final List<Consumer<ServerPlayer>> DIMENSION_CHANGED = new ArrayList<>();
    private static final List<Consumer<ServerPlayer>> RESPAWN = new ArrayList<>();
    private static final List<BiConsumer<Player, Player>> COPIED = new ArrayList<>();
    private static final List<BiPredicate<ServerPlayer, GameType>> GAME_MODE = new ArrayList<>();
    private static final List<BiConsumer<ServerPlayer, String>> ADVANCEMENT = new ArrayList<>();
    private static final List<BiConsumer<ServerPlayer, BlockPos>> PLACED = new ArrayList<>();
    private static final List<UseOnBlock> USE_ON_BLOCK = new ArrayList<>();

    private PlatformPlayerEvents() {
    }

    /** After each tick of a player. */
    public static void onTickEnd(Consumer<ServerPlayer> handler) {
        TICK_END.add(handler);
    }

    public static void onLogin(Consumer<ServerPlayer> handler) {
        LOGIN.add(handler);
    }

    /** A player is told what is in the data packs: when they join, and after the data packs were loaded again. */
    public static void onDataSent(Consumer<ServerPlayer> handler) {
        DATA_SENT.add(handler);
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

    /** A player has just earned an advancement: (player, its full name). */
    public static void onAdvancement(BiConsumer<ServerPlayer, String> handler) {
        ADVANCEMENT.add(handler);
    }

    /** A player has put a block into the world, and nobody objects. */
    public static void onBlockPlaced(BiConsumer<ServerPlayer, BlockPos> handler) {
        PLACED.add(handler);
    }

    /** What a right click on a block does instead of what it usually does. */
    @FunctionalInterface
    public interface UseOnBlock {
        /** @return whether it did something; then neither the block nor the item does anything more */
        boolean use(ServerPlayer player, InteractionHand hand, BlockHitResult hit);
    }

    public static void onUseOnBlock(UseOnBlock handler) {
        USE_ON_BLOCK.add(handler);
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
        bus.addListener((AdvancementEvent.AdvancementEarnEvent event) -> earn(event.getEntity(), event.getAdvancement().getId().toString()));
        //?} else {
        /*var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerTickEvent.Post event) -> run(TICK_END, event.getEntity()));
        bus.addListener((AdvancementEvent.AdvancementEarnEvent event) -> earn(event.getEntity(), event.getAdvancement().id().toString()));
        *///?}
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> run(LOGIN, event.getEntity()));
        bus.addListener((OnDatapackSyncEvent event) -> (event.getPlayer() != null ? List.of(event.getPlayer()) : event.getPlayerList().getPlayers())
            .forEach(player -> run(DATA_SENT, player)));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> run(LOGOUT, event.getEntity()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> run(DIMENSION_CHANGED, event.getEntity()));
        bus.addListener((PlayerEvent.PlayerRespawnEvent event) -> run(RESPAWN, event.getEntity()));
        bus.addListener((PlayerEvent.Clone event) -> COPIED.forEach(handler -> handler.accept(event.getOriginal(), event.getEntity())));
        bus.addListener(EventPriority.LOWEST, (BlockEvent.EntityPlaceEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                PLACED.forEach(handler -> handler.accept(player, event.getPos()));
            }
        });
        bus.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getEntity() instanceof ServerPlayer player
                    && USE_ON_BLOCK.stream().anyMatch(handler -> handler.use(player, event.getHand(), event.getHitVec()))) {
                // The client does not know of it, so everybody has to be told that the hand moves.
                //? if >=26.4 {
                /*player.swing(event.getHand(), SwingAnimation.DEFAULT, true);
                *///?} else {
                player.swing(event.getHand(), true);
                //?}
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        });
        bus.addListener((PlayerEvent.PlayerChangeGameModeEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player
                    && GAME_MODE.stream().anyMatch(allowed -> !allowed.test(player, event.getNewGameMode()))) {
                event.setCanceled(true);
            }
        });
    }

    private static void earn(Player player, String advancement) {
        if (player instanceof ServerPlayer serverPlayer) {
            ADVANCEMENT.forEach(handler -> handler.accept(serverPlayer, advancement));
        }
    }

    private static void run(List<Consumer<ServerPlayer>> handlers, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            handlers.forEach(handler -> handler.accept(serverPlayer));
        }
    }
}
