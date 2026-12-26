package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Objects;

/**
 * Which blocks an {@link Imprint} consists of.
 *
 * @param imprint the number of its entity
 */
public record ImprintPacket(int imprint, CompoundTag shape) {
    public static final PlatformNetwork.Message<ImprintPacket> MESSAGE = PlatformNetwork.toClient(
        "imprint", ImprintPacket.class, ImprintPacket::write, ImprintPacket::read);

    /** Declares the message. The order in which the modules do this is part of the network format. */
    static void bootstrap() {
    }

    private static ImprintPacket read(FriendlyByteBuf buffer) {
        return new ImprintPacket(buffer.readVarInt(), Objects.requireNonNull(buffer.readNbt()));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(imprint);
        buffer.writeNbt(shape);
    }
}
