package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * How far a ritual is, and some of the blocks it shows.
 *
 * @param rite    the number of its entity
 * @param numbers see {@link com.tonywww.dustandash.content.boss.rules.RiteState#numbers}
 * @param from    how many of the blocks the client keeps that it knows already; {@code shown} follows them
 */
public record RitePacket(int rite, int[] numbers, int from, List<Shown> shown) {
    public static final PlatformNetwork.Message<RitePacket> MESSAGE = PlatformNetwork.toClient("rite", RitePacket.class, RitePacket::write, RitePacket::read);
    static final int LONGEST_LIST = 512;

    /** What a block is to the ritual. */
    public enum Part {
        /** It stood on the ground that was cleared. */
        GROUND,
        /** Someone has built with it. */
        WORK,
        /** The altar, what is above it and what holds that. */
        ALTAR
    }

    /**
     * A block that is no longer in the world but still to be seen.
     *
     * @param x    where it was, from the altar
     * @param kind the number the game has for it
     */
    public record Shown(int x, int y, int z, int kind, Part part) {
    }

    public RitePacket {
        shown = List.copyOf(shown);
    }

    /** Declares the message. The order in which the modules do this is part of the network format. */
    static void bootstrap() {
    }

    public static RitePacket read(FriendlyByteBuf buffer) {
        int rite = buffer.readVarInt();
        int[] numbers = buffer.readVarIntArray(LONGEST_LIST);
        int from = buffer.readVarInt();
        int size = buffer.readVarInt();
        if (size < 0 || size > LONGEST_LIST) {
            throw new IllegalArgumentException("Invalid number of blocks in a ritual: " + size);
        }
        List<Shown> shown = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            shown.add(new Shown(buffer.readByte(), buffer.readByte(), buffer.readByte(), buffer.readVarInt(), buffer.readEnum(Part.class)));
        }
        return new RitePacket(rite, numbers, from, shown);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(rite);
        buffer.writeVarIntArray(numbers);
        buffer.writeVarInt(from);
        buffer.writeVarInt(shown.size());
        for (Shown block : shown) {
            buffer.writeByte(block.x());
            buffer.writeByte(block.y());
            buffer.writeByte(block.z());
            buffer.writeVarInt(block.kind());
            buffer.writeEnum(block.part());
        }
    }
}
