package com.tonywww.dustandash.content.reactor.simulator;

import com.tonywww.dustandash.content.reactor.rules.ReactorRates;
import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;

/** Opens the simulator that the player holds, with its design and the numbers of the server's configuration. */
public record OpenSimulatorPacket(InteractionHand hand, ReactorDesign design, ReactorRates rates) {
    public static final PlatformNetwork.Message<OpenSimulatorPacket> MESSAGE = PlatformNetwork.toClient(
        "simulator", OpenSimulatorPacket.class, OpenSimulatorPacket::write, OpenSimulatorPacket::read);

    /** Declares the message. The order in which the modules do this is part of the network format. */
    public static void bootstrap() {
    }

    private static OpenSimulatorPacket read(FriendlyByteBuf buffer) {
        return new OpenSimulatorPacket(buffer.readEnum(InteractionHand.class), ReactorDesign.read(buffer),
            new ReactorRates(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(hand);
        design.write(buffer);
        buffer.writeDouble(rates.neutrons());
        buffer.writeDouble(rates.energy());
        buffer.writeDouble(rates.minimumEfficiency());
    }
}
