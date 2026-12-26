package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.curio.OutsideGround.Cell;
import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Collection;
import java.util.List;
import java.util.stream.LongStream;

/**
 * What has changed on the ground around the target of a Rift to the Outside.
 *
 * @param rift the number of its entity
 */
public record OutsidePacket(int rift, List<Cell> added, List<Cell> dropped) {
    public static final PlatformNetwork.Message<OutsidePacket> MESSAGE = PlatformNetwork.toClient(
        "outside", OutsidePacket.class, OutsidePacket::write, OutsidePacket::read);

    /** Declares the message. The order in which the modules do this is part of the network format. */
    public static void bootstrap() {
    }

    private static OutsidePacket read(FriendlyByteBuf buffer) {
        return new OutsidePacket(buffer.readVarInt(), unpacked(buffer.readLongArray()), unpacked(buffer.readLongArray()));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(rift);
        buffer.writeLongArray(packed(added));
        buffer.writeLongArray(packed(dropped));
    }

    static long[] packed(Collection<Cell> cells) {
        return cells.stream().mapToLong(cell -> BlockPos.asLong(cell.x(), cell.y(), cell.z())).toArray();
    }

    static List<Cell> unpacked(long[] cells) {
        return LongStream.of(cells).mapToObj(cell -> new Cell(BlockPos.getX(cell), BlockPos.getY(cell), BlockPos.getZ(cell))).toList();
    }
}
