package com.tonywww.dustandash.platform.player;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** Player operations that differ between the nodes. */
public final class PlatformPlayers {
    private PlatformPlayers() {
    }

    /** Whether the player has to wait before using {@code item} again. */
    public static boolean isOnCooldown(Player player, Item item) {
        //? if >=26.1 {
        /*return player.getCooldowns().isOnCooldown(item.getDefaultInstance());
        *///?} else {
        return player.getCooldowns().isOnCooldown(item);
        //?}
    }

    /** Every stack of {@code item} is blocked for {@code ticks}. */
    public static void startCooldown(Player player, Item item, int ticks) {
        //? if >=26.1 {
        /*player.getCooldowns().addCooldown(item.getDefaultInstance(), ticks);
        *///?} else {
        player.getCooldowns().addCooldown(item, ticks);
        //?}
    }

    /** Shows {@code message} above the hotbar. */
    public static void showOverlayMessage(Player player, Component message) {
        //? if >=26.1 {
        /*player.sendOverlayMessage(message);
        *///?} else {
        player.displayClientMessage(message, true);
        //?}
    }
}
