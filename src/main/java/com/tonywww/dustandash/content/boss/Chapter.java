package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.network.PlatformNetwork;
import com.tonywww.dustandash.platform.player.PlatformPlayerEvents;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;
import java.util.stream.IntStream;

/**
 * The chapter of the guide book that nobody wrote. It has one leaf for each step of the ritual; how much of it a player has read is kept in
 * their advancements, and the client is told.
 */
public final class Chapter {
    /** All leaves but the last one, which is only there for whoever has signed. Each is a criterion of {@link #ALL_READ}, from 1 on. */
    public static final int LEAVES = 6;
    /** What a client asks for besides a leaf that was read: how far the player is. */
    public static final int LOOK = 0;
    /** The other thing: to sign with blood. */
    public static final int SIGN = LEAVES + 1;

    /** Bits of {@link State#known}. Below them there is one for each leaf. */
    public static final int SIGNED = 1 << LEAVES;
    public static final int SLAIN = 1 << LEAVES + 1;

    /** The advancements, which are written by {@code content.data.AdvancementData}. */
    public static final String ALL_READ = "six_leaves";
    public static final String NAME_WRITTEN = "name_written";
    public static final String AVATAR_SLAIN = "avatar_slain";
    /** The criterion of those that have only one. */
    public static final String REQUIREMENT = "requirement";

    public static final Supplier<Item> BOOK = PlatformRegistry.item("unwritten_book", UnwrittenBook::new, properties -> properties.stacksTo(1));
    private static final float CUT = 2F;
    /** What they cut themselves with. */
    private static Supplier<Item> blade;

    /** What a client wants: {@link #LOOK}, a leaf or {@link #SIGN}. */
    public record Wish(int what) {
    }

    /**
     * @param drums whether something has just happened for which there are four beats
     * @param rules those of the ritual, as their file has them; empty if there is none
     */
    public record State(int known, boolean drums, String rules) {
        private static final int LONGEST = 1 << 18;

        private void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(known);
            buffer.writeBoolean(drums);
            buffer.writeUtf(rules, LONGEST);
        }

        private static State read(FriendlyByteBuf buffer) {
            return new State(buffer.readVarInt(), buffer.readBoolean(), buffer.readUtf(LONGEST));
        }
    }

    // The order of the messages is part of the network format.
    public static final PlatformNetwork.Message<Wish> WISH = PlatformNetwork.toServer("chapter_wish", Wish.class,
        (wish, buffer) -> buffer.writeVarInt(wish.what()), buffer -> new Wish(buffer.readVarInt()), (wish, player) -> grant(player, wish.what()));
    public static final PlatformNetwork.Message<State> STATE = PlatformNetwork.toClient("chapter", State.class, State::write, State::read);

    private Chapter() {
    }

    static void bootstrap(Supplier<Item> blade) {
        Chapter.blade = blade;
        String found = ModInfo.MOD_ID + ":" + PlatformRegistry.name(BOOK);
        PlatformPlayerEvents.onAdvancement((player, advancement) -> {
            if (advancement.equals(found)) {
                tell(player, true);
            }
        });
    }

    public static Item blade() {
        return blade.get();
    }

    /** Does what a client asks for as far as the player may. */
    public static void grant(ServerPlayer player, int what) {
        if (!PlatformPlayers.hasMet(player, PlatformRegistry.name(BOOK), REQUIREMENT)) {
            return;
        }
        if (what > LOOK && what <= LEAVES) {
            PlatformPlayers.award(player, ALL_READ, String.valueOf(what));
        }
        tell(player, what == SIGN && sign(player));
    }

    /** Someone who fought it has won. */
    static void slay(ServerPlayer player) {
        PlatformPlayers.award(player, AVATAR_SLAIN, REQUIREMENT);
        tell(player, false);
    }

    private static void tell(ServerPlayer player, boolean drums) {
        RiteRules rules = RiteRules.of(((ServerLevel) player.level()).getServer());
        STATE.sendToPlayer(player, new State(known(player), drums, rules == null ? "" : rules.json().toString()));
    }

    public static int known(ServerPlayer player) {
        return IntStream.rangeClosed(1, LEAVES).filter(leaf -> PlatformPlayers.hasMet(player, ALL_READ, String.valueOf(leaf))).map(leaf -> 1 << leaf - 1).sum()
            | (PlatformPlayers.hasMet(player, NAME_WRITTEN, REQUIREMENT) ? SIGNED : 0)
            | (PlatformPlayers.hasMet(player, AVATAR_SLAIN, REQUIREMENT) ? SLAIN : 0);
    }

    /** It takes a blade, which is bloody afterwards. */
    private static boolean sign(ServerPlayer player) {
        ItemStack stack = findBlade(player.getInventory());
        if (stack.isEmpty() || (known(player) & (SIGNED | SIGNED - 1)) != SIGNED - 1) {
            return false;
        }
        stack.shrink(1);
        PlatformEntities.hurt(player, player.damageSources().magic(), CUT);
        player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(),
            MaterialItems.BLOODY_FLINT.get().getDefaultInstance()));
        PlatformPlayers.award(player, NAME_WRITTEN, REQUIREMENT);
        return true;
    }

    /** The first one that the player carries, or an empty stack. */
    public static ItemStack findBlade(Inventory inventory) {
        return IntStream.range(0, inventory.getContainerSize()).mapToObj(inventory::getItem).filter(stack -> stack.is(blade())).findFirst()
            .orElse(ItemStack.EMPTY);
    }
}
