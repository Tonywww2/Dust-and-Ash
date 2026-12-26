package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.boss.Chapter;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The chapter that nobody wrote: what the server believes of a client that says that its player has read something. */
final class ChapterTests {
    private static final int ALL_LEAVES = Chapter.SIGNED - 1;

    private ChapterTests() {
    }

    static void register() {
        PlatformGameTests.register("chapter/leaves", 20, ChapterTests::leaves);
        PlatformGameTests.register("chapter/signature", 20, ChapterTests::signature);
    }

    private static void leaves(GameTestContext context) {
        ServerPlayer player = context.opponentAt(context.center());
        Chapter.grant(player, 1);
        context.checkEqual(0, Chapter.known(player), "Read without the book");
        find(player);
        context.checkEqual(0, Chapter.known(player), "Read as soon as the book is there");
        for (int nothing : new int[] {-1, Chapter.LOOK, Chapter.SIGN, Chapter.SIGN + 1, Integer.MAX_VALUE}) {
            Chapter.grant(player, nothing);
            context.checkEqual(0, Chapter.known(player), "Read after a wish for " + nothing);
        }
        Chapter.grant(player, 3);
        Chapter.grant(player, 6);
        Chapter.grant(player, 6);
        context.checkEqual(0b100100, Chapter.known(player), "Read after the third and the last leaf");
        context.removePlayer(player);
    }

    /** Only whoever has read everything can sign, once, and it takes a blade and blood. */
    private static void signature(GameTestContext context) {
        ServerPlayer player = context.opponentAt(context.center());
        find(player);
        ItemStack blades = new ItemStack(Chapter.blade(), 2);
        player.getInventory().setItem(20, blades);
        for (int leaf = 1; leaf <= Chapter.LEAVES; leaf++) {
            Chapter.grant(player, Chapter.SIGN);
            context.checkEqual(0, Chapter.known(player) & Chapter.SIGNED, "Signed before leaf " + leaf);
            Chapter.grant(player, leaf);
        }
        context.checkEqual(ALL_LEAVES, Chapter.known(player), "Read");
        context.checkEqual(2, blades.getCount(), "Blades before");

        player.getInventory().setItem(20, ItemStack.EMPTY);
        Chapter.grant(player, Chapter.SIGN);
        context.checkEqual(ALL_LEAVES, Chapter.known(player), "Without a blade");

        player.getInventory().setItem(20, blades);
        float health = player.getHealth();
        for (int time = 0; time < 2; time++) {
            PlatformPlayers.award(player, Chapter.ALL_READ, "1");
            Chapter.grant(player, Chapter.SIGN);
            context.checkEqual(ALL_LEAVES | Chapter.SIGNED, Chapter.known(player), "Signed");
            context.checkEqual(1, blades.getCount(), "Blades after");
        }
        context.checkEqual(health - 2, player.getHealth(), "Health");
        List<ItemEntity> flints = context.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2),
            item -> item.getItem().is(MaterialItems.BLOODY_FLINT.get()));
        context.checkEqual(1, flints.size(), "Bloody flints");
        flints.forEach(ItemEntity::discard);
        context.removePlayer(player);
    }

    /** As if they had made the book. */
    private static void find(ServerPlayer player) {
        PlatformPlayers.award(player, PlatformRegistry.name(Chapter.BOOK), Chapter.REQUIREMENT);
    }
}
