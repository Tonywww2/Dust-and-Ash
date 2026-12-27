package com.tonywww.dustandash.platform.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What an item of the mod does on use, with one signature on every node. {@link PlatformItem} and the sword base call
 * these from the game's own methods, which differ between the versions. {@code onItemUseFirst}, {@code onLeftClickEntity},
 * {@code finishUsingItem} and {@code onUseTick} are the same everywhere: items override those directly.
 */
public interface ItemHooks {
    /** A player uses the item; runs on both sides. The click still counts as unhandled, as for an item without a use. */
    default void onUse(Level level, Player player, InteractionHand hand) {
    }

    /** The user lets go before the use has finished. */
    default void onReleaseUsing(ItemStack stack, Level level, LivingEntity user, int ticksLeft) {
    }

    /** How the arm moves while the item is in use. */
    default UseStyle useStyle() {
        return UseStyle.NONE;
    }

    /** Whether a click is over as soon as it has started a use. Otherwise it is the turn of the other hand as well. */
    default boolean endsClick() {
        return false;
    }

    /** How long a use takes, in ticks. */
    default int useTicks(ItemStack stack) {
        return 0;
    }

    /** Adds tooltip lines below the name. {@code level} is the client level, or {@code null} without a world. */
    default void appendTooltip(ItemStack stack, @Nullable Level level, List<Component> lines) {
    }
}
