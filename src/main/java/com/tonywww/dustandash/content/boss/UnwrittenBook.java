package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.content.boss.client.ChapterClient;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.item.PlatformItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The guide book after pure darkness has eaten holes into it. */
final class UnwrittenBook extends PlatformItem {
    UnwrittenBook(Properties properties) {
        super(properties);
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            if (Platform.isPhysicalClient()) {
                ChapterClient.open();
            }
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable Level level, List<Component> lines) {
        lines.add(Component.translatable("tooltip.dustandash.unwritten_book"));
    }
}
