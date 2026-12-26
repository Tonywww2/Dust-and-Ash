package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.content.boss.client.BossClient;
import com.tonywww.dustandash.content.boss.client.ChapterClient;
import com.tonywww.dustandash.content.boss.client.ImprintShape;
import com.tonywww.dustandash.content.boss.client.RiteClient;
import com.tonywww.dustandash.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** The final boss. Its fight is worked out in {@code rules}, which know nothing of the game. */
public final class Boss {
    private Boss() {
    }

    /** @param blade what the readers of the {@link Chapter} cut themselves with */
    public static void bootstrap(Supplier<Item> blade) {
        BossConfig.bootstrap();
        BossEntities.bootstrap();
        BossSounds.bootstrap();
        BossMovePacket.bootstrap();
        Chapter.bootstrap(blade);
        Rites.bootstrap();
        RitePacket.bootstrap();
        Imprint.bootstrap();
        ImprintPacket.bootstrap();
        if (Platform.isPhysicalClient()) {
            BossClient.bootstrap();
            ChapterClient.bootstrap();
            RiteClient.bootstrap();
            ImprintShape.bootstrap();
        }
    }

    /** A player has cut themselves. */
    public static void bleed(ServerPlayer player) {
        Rites.of(player).bleed(player);
    }
}
