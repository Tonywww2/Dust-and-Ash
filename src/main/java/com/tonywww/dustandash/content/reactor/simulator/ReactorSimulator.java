package com.tonywww.dustandash.content.reactor.simulator;

import com.tonywww.dustandash.content.reactor.FissionReactorControllerEntity;
import com.tonywww.dustandash.content.reactor.ReactorConfig;
import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Plans a reactor without building it: the screen lets the player fill a core and shows at once how it would run. Used on the
 * controller of a finished reactor, it takes over what stands there. The design stays in the item.
 */
public class ReactorSimulator extends PlatformItem {
    public ReactorSimulator(Properties properties) {
        super(properties);
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            open(serverPlayer, hand);
        }
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof FissionReactorControllerEntity controller)) {
            return super.onItemUseFirst(stack, context);
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            ReactorDesign design = controller.design(ReactorDesign.read(stack));
            if (design == null) {
                PlatformPlayers.showOverlayMessage(player, Component.translatable("message.dustandash.reactor_simulator.no_reactor"));
            } else {
                design.write(stack);
                open(player, context.getHand());
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** The server opens the screen, because only it knows its configuration. */
    private static void open(ServerPlayer player, InteractionHand hand) {
        OpenSimulatorPacket.MESSAGE.sendToPlayer(player, new OpenSimulatorPacket(hand, ReactorDesign.read(player.getItemInHand(hand)),
            ReactorConfig.REACTOR.rates()));
    }
}
