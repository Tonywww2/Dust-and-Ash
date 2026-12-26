package com.tonywww.dustandash.platform.player;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.advancements.CriterionProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
//? if forge {
import net.minecraft.advancements.Advancement;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
//?} else {
/*import net.minecraft.advancements.AdvancementHolder;
import net.neoforged.neoforge.common.NeoForge;
*///?}
//? if neoforge && <26.1 {
/*import net.neoforged.neoforge.event.level.BlockEvent;
*///?}
//? if >=26.1 {
/*import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
*///?} else {
import net.minecraft.world.entity.RelativeMovement;
//?}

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

    /** Whether the player meets {@code criterion} of an advancement of the mod; an advancement that a pack has taken away is never met. */
    public static boolean hasMet(ServerPlayer player, String advancement, String criterion) {
        var found = advancement(player, advancement);
        if (found == null) {
            return false;
        }
        CriterionProgress progress = player.getAdvancements().getOrStartProgress(found).getCriterion(criterion);
        return progress != null && progress.isDone();
    }

    /** From now on the player meets {@code criterion} of an advancement of the mod. */
    public static void award(ServerPlayer player, String advancement, String criterion) {
        var found = advancement(player, advancement);
        if (found != null) {
            player.getAdvancements().award(found, criterion);
        }
    }

    //? if forge {
    @Nullable
    private static Advancement advancement(ServerPlayer player, String name) {
        return player.server.getAdvancements().getAdvancement(PlatformIdentifier.id(name));
    }
    //?} else {
    /*@Nullable
    private static AdvancementHolder advancement(ServerPlayer player, String name) {
        return player.level().getServer().getAdvancements().get(PlatformIdentifier.id(name));
    }
    *///?}

    /**
     * Whether the world and the mods that protect land let the player break blocks at a place. They are asked about air, so that nobody
     * takes it for a tree that is being cut down.
     */
    public static boolean mayBreakAt(ServerPlayer player, BlockPos pos) {
        var level = player.level();
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        //? if forge {
        return !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, Blocks.AIR.defaultBlockState(), player));
        //?}
        //? if neoforge && <26.1 {
        /*return !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, Blocks.AIR.defaultBlockState(), player)).isCanceled();
        *///?}
        //? if >=26.1 {
        /*return !NeoForge.EVENT_BUS.post(new BreakBlockEvent(level, pos, Blocks.AIR.defaultBlockState(), player)).isCanceled();
        *///?}
    }

    /** Puts the player elsewhere in the same world; they go on looking the way they do. */
    public static void move(ServerPlayer player, Vec3 to) {
        //? if >=26.1 {
        /*player.connection.teleport(new PositionMoveRotation(to, Vec3.ZERO, 0F, 0F), Relative.ROTATION);
        *///?} else {
        player.connection.teleport(to.x(), to.y(), to.z(), player.getYRot(), player.getXRot(), RelativeMovement.ROTATION);
        //?}
    }
}
