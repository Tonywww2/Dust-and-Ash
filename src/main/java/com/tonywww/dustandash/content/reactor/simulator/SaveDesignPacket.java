package com.tonywww.dustandash.content.reactor.simulator;

import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** The player closed the simulator after changing the design. */
public record SaveDesignPacket(InteractionHand hand, ReactorDesign design) {
    public static final PlatformNetwork.Message<SaveDesignPacket> MESSAGE = PlatformNetwork.toServer(
        "design", SaveDesignPacket.class, SaveDesignPacket::write, SaveDesignPacket::read, SaveDesignPacket::apply);

    /** Declares the message. The order in which the modules do this is part of the network format. */
    public static void bootstrap() {
    }

    private static SaveDesignPacket read(FriendlyByteBuf buffer) {
        return new SaveDesignPacket(buffer.readEnum(InteractionHand.class), ReactorDesign.read(buffer));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(hand);
        design.write(buffer);
    }

    /** Only a simulator that the player still holds takes it. */
    public void apply(ServerPlayer player) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof ReactorSimulator) {
            design.write(stack);
        }
    }
}
