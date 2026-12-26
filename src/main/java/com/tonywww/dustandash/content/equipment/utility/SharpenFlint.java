package com.tonywww.dustandash.content.equipment.utility;

import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.item.PlatformItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Cuts the player who uses it and becomes a bloody flint. */
public class SharpenFlint extends PlatformItem {
    private static final float DAMAGE = 2.0F;
    private static Consumer<ServerPlayer> afterCut = player -> {
    };

    public SharpenFlint(Properties properties) {
        super(properties);
    }

    /** What else happens when a player has cut themselves. */
    public static void onCut(Consumer<ServerPlayer> handler) {
        afterCut = handler;
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.is(this) && !PlatformEntities.recentlyHurt(player)) {
            player.hurt(level.damageSources().magic(), DAMAGE);
            level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(), player.getZ(),
                MaterialItems.BLOODY_FLINT.get().getDefaultInstance()));
            stack.shrink(1);
            if (player instanceof ServerPlayer serverPlayer) {
                afterCut.accept(serverPlayer);
            }
        }
    }
}
