package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Setting;
import com.tonywww.dustandash.content.boss.rules.BossBody.Drift;
import com.tonywww.dustandash.content.boss.rules.BossBody.Shape;
import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossForms.Look;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Footprint;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Mound;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Pose;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Start;
import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * What a boss is doing: not where its blocks are, but all it takes to work that out.
 *
 * @param boss   the number of the entity
 * @param middle the middle of the arena, on its ground
 * @param goal   how high the player is by now at whom it aims, see {@link Plan#goal}
 * @param tick   how far the move is
 */
public record BossMovePacket(int boss, Vec3 middle, Start start, long seed, double goal, List<Mound> mounds, int tick) {
    public static final PlatformNetwork.Message<BossMovePacket> MESSAGE = PlatformNetwork.toClient(
        "boss_move", BossMovePacket.class, BossMovePacket::write, BossMovePacket::read);
    private static final int LONGEST_LIST = 256;

    public BossMovePacket {
        mounds = List.copyOf(mounds);
    }

    static BossMovePacket of(BossEntity boss, Vec3 middle, Plan plan, int tick) {
        Start start = plan.start();
        // Only this move goes where the player went.
        List<Footprint> trail = start.move() == Move.ECHO ? start.trail() : List.of();
        Start needed = new Start(start.move(), start.phase(), start.setting(), start.shape(), start.next(), start.from(), start.height(), start.player(),
            start.goal(), trail, start.work());
        return new BossMovePacket(boss.getId(), middle, needed, plan.seed(), plan.goal(), plan.mounds(), tick);
    }

    /** Declares the message. The order in which the modules do this is part of the network format. */
    static void bootstrap() {
    }

    public static BossMovePacket read(FriendlyByteBuf buffer) {
        int boss = buffer.readVarInt();
        Vec3 middle = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        Start start = new Start(buffer.readEnum(Move.class), buffer.readVarInt(), new Setting(buffer.readVarInt(), buffer.readEnum(Drift.class)),
            readShape(buffer), readShape(buffer), readPose(buffer), buffer.readDouble(), new Spot(buffer.readDouble(), buffer.readDouble()),
            buffer.readDouble(), readList(buffer, from -> new Footprint(from.readDouble(), from.readDouble(), from.readDouble())),
            readList(buffer, BossMovePacket::readCell));
        long seed = buffer.readLong();
        double goal = buffer.readDouble();
        List<Mound> mounds = readList(buffer, from -> new Mound(from.readVarInt(), from.readDouble(), from.readDouble(), from.readDouble()));
        return new BossMovePacket(boss, middle, start, seed, goal, mounds, buffer.readVarInt());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(boss);
        write(buffer, middle.x(), middle.y(), middle.z());
        buffer.writeEnum(start.move());
        buffer.writeVarInt(start.phase());
        buffer.writeVarInt(start.setting().tempo());
        buffer.writeEnum(start.setting().drift());
        writeShape(start.shape(), buffer);
        writeShape(start.next(), buffer);
        writePose(start.from(), buffer);
        write(buffer, start.height(), start.player().x(), start.player().z(), start.goal());
        writeList(start.trail(), (step, to) -> write(to, step.x(), step.y(), step.z()), buffer);
        writeList(start.work(), BossMovePacket::writeCell, buffer);
        buffer.writeLong(seed);
        buffer.writeDouble(goal);
        writeList(mounds, (mound, to) -> {
            to.writeVarInt(mound.beat());
            write(to, mound.x(), mound.y(), mound.z());
        }, buffer);
        buffer.writeVarInt(tick);
    }

    private static Shape readShape(FriendlyByteBuf buffer) {
        return new Shape(buffer.readEnum(Drift.class), buffer.readVarInt(), readList(buffer, FriendlyByteBuf::readInt));
    }

    private static void writeShape(Shape shape, FriendlyByteBuf buffer) {
        buffer.writeEnum(shape.drift());
        buffer.writeVarInt(shape.paint());
        writeList(shape.strands(), (strand, to) -> to.writeInt(strand), buffer);
    }

    private static Pose readPose(FriendlyByteBuf buffer) {
        return new Pose(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
            buffer.readDouble(), buffer.readDouble());
    }

    private static void writePose(Pose pose, FriendlyByteBuf buffer) {
        write(buffer, pose.x(), pose.z(), pose.yaw(), pose.tilt(), pose.roll(), pose.lift(), pose.spread(), pose.depth());
    }

    private static Cell readCell(FriendlyByteBuf buffer) {
        return new Cell(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
            buffer.readEnum(Look.class), buffer.readVarInt());
    }

    private static void writeCell(Cell cell, FriendlyByteBuf buffer) {
        write(buffer, cell.u(), cell.y(), cell.n(), cell.angle(), cell.size(), cell.delay());
        buffer.writeEnum(cell.look());
        buffer.writeVarInt(cell.kind());
    }

    private static void write(FriendlyByteBuf buffer, double... values) {
        for (double value : values) {
            buffer.writeDouble(value);
        }
    }

    private static <T> List<T> readList(FriendlyByteBuf buffer, Function<FriendlyByteBuf, T> reader) {
        int size = buffer.readVarInt();
        if (size < 0 || size > LONGEST_LIST) {
            throw new IllegalArgumentException("Invalid length in the move of a boss: " + size);
        }
        List<T> list = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            list.add(reader.apply(buffer));
        }
        return list;
    }

    private static <T> void writeList(List<T> list, BiConsumer<T, FriendlyByteBuf> writer, FriendlyByteBuf buffer) {
        buffer.writeVarInt(list.size());
        list.forEach(element -> writer.accept(element, buffer));
    }
}
