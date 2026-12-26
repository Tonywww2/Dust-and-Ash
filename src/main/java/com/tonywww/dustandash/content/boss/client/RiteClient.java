package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossEntities;
import com.tonywww.dustandash.content.boss.RiteEntity;
import com.tonywww.dustandash.content.boss.RitePacket;
import com.tonywww.dustandash.content.boss.RitePacket.Part;
import com.tonywww.dustandash.content.boss.RitePacket.Shown;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.content.boss.rules.RiteState.Stage;
import com.tonywww.dustandash.platform.client.PlatformClient;
import com.tonywww.dustandash.platform.client.PlatformSounds;
import com.tonywww.dustandash.platform.client.PlatformView;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What a ritual looks and sounds like, and what is not heard any more around it: with each gem the world loses one kind of sound. */
public final class RiteClient {
    /** Whoever is this close belongs to it. */
    private static final double SIGHT = 48;
    private static final Map<RiteEntity, Seen> SEEN = new HashMap<>();
    /** The ground is looked at every so many ticks as long as it is not cleared. */
    private static final int LOOK_EVERY = 10;
    /** How far below and above the altar the white line follows the ground. */
    private static final int LINE_DOWN = 8;

    private RiteClient() {
    }

    /** What the client keeps of a ritual from tick to tick. */
    static final class Seen {
        /** How high the ground is below each part of the white line. */
        final int[] ground = new int[RiteLine.PARTS];
        /** Containers and machines, which stay where they are. */
        List<Vec3> machines = List.of();
        /** Where the player looked when the first of the four signs appeared. */
        double yaw;
        /** The places of the blocks in the ring that closes. */
        RiteShape.Ring ring = RiteShape.Ring.of(List.of());
        @Nullable
        private RiteState before;
        private List<Shown> blocks = List.of();
    }

    public static void bootstrap() {
        RitePacket.MESSAGE.handleOnClient(message -> {
            Level level = Minecraft.getInstance().level;
            if (level != null && level.getEntity(message.rite()) instanceof RiteEntity rite) {
                rite.follow(message);
            }
        });
        PlatformClient.shapes(BossEntities.RITE, RiteClient::shapes);
        PlatformView.still(() -> state() != null);
        PlatformSounds.silence(RiteClient::isSilent);
        PlatformClient.onLogout(SEEN::clear);
    }

    /** The ritual the player is in or close to; null if there is none or it is over. */
    @Nullable
    private static RiteState state() {
        Level level = Minecraft.getInstance().level;
        Vec3 eye = PlatformView.eye();
        return SEEN.keySet().stream().filter(rite -> !rite.isRemoved() && rite.level() == level && rite.state() != null)
            .filter(rite -> rite.state().stage() != Stage.RETURNING && rite.position().distanceTo(eye) < SIGHT)
            .min(Comparator.comparingDouble(rite -> rite.position().distanceToSqr(eye))).map(RiteEntity::state).orElse(null);
    }

    /** The elements in the order in which the player has put down their gems; fewer than five if there is no song. */
    static List<Integer> song() {
        RiteState state = state();
        return state == null ? List.of() : state.song();
    }

    private static boolean isSilent(SoundSource source) {
        RiteState state = state();
        if (state == null) {
            return false;
        }
        double beats = (double) state.stageAge() / RiteState.BEAT;
        if (source == SoundSource.MUSIC || state.stage() == Stage.NAMED && beats < RiteState.TAKEN_BEATS) {
            return true;
        }
        int element = switch (source) {
            case NEUTRAL -> 1;
            case BLOCKS -> 2;
            case WEATHER -> 3;
            case PLAYERS -> 4;
            case HOSTILE, AMBIENT -> 5;
            default -> 0;
        };
        // Whoever fights has to hear what they do.
        boolean needed = source == SoundSource.BLOCKS || source == SoundSource.PLAYERS || source == SoundSource.HOSTILE;
        return element > 0 && state.circleOf(element) >= 0 && !(needed && state.stage() != Stage.PREPARING);
    }

    /** Once for each tick of a ritual, after it has gone on. */
    public static void tick(RiteEntity rite) {
        RiteState state = rite.state();
        LocalPlayer player = Minecraft.getInstance().player;
        if (state == null || player == null) {
            return;
        }
        SEEN.keySet().removeIf(other -> other.isRemoved() || other.level() != rite.level());
        Seen seen = SEEN.computeIfAbsent(rite, key -> new Seen());
        if (seen.before == null) {
            Minecraft.getInstance().getMusicManager().stopPlaying();
        }
        if (seen.blocks != rite.shown()) {
            seen.blocks = rite.shown();
            seen.ring = RiteShape.Ring.of(seen.blocks);
        }
        if (state.stage() == Stage.PREPARING && !state.isCleared() && (seen.before == null || state.age() % LOOK_EVERY == 0)) {
            look(rite, seen);
        }
        if (state.stage() == Stage.NAMED && state.stageAge() <= RiteState.TAKEN_BEATS * RiteState.BEAT) {
            seen.yaw = Math.toRadians(-player.getYRot());
        }
        RiteVoice.tick(rite, state, seen.before == null ? state : seen.before);
        seen.before = new RiteState(state.numbers());
    }

    private static void look(RiteEntity rite, Seen seen) {
        Level level = rite.level();
        BlockPos altar = rite.blockPosition();
        for (int i = 0; i < seen.ground.length; i++) {
            double angle = RiteLine.angle(i);
            BlockPos column = altar.offset((int) Math.round(Math.sin(angle) * BossMoves.ARENA), 0, (int) Math.round(Math.cos(angle) * BossMoves.ARENA));
            int y = 0;
            while (y < RiteState.CEILING && !isFree(level, column.above(y))) {
                y++;
            }
            while (y > -LINE_DOWN && isFree(level, column.above(y - 1))) {
                y--;
            }
            seen.ground[i] = y;
        }
        List<Vec3> machines = new ArrayList<>();
        int reach = (int) RiteState.CLEARED;
        for (int x = SectionPos.blockToSectionCoord(altar.getX() - reach); x <= SectionPos.blockToSectionCoord(altar.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(altar.getZ() - reach); z <= SectionPos.blockToSectionCoord(altar.getZ() + reach); z++) {
                for (BlockPos pos : level.getChunk(x, z).getBlockEntitiesPos()) {
                    BlockPos from = pos.subtract(altar);
                    boolean isAbove = from.getX() == 0 && from.getZ() == 0;
                    if (!isAbove && Math.hypot(from.getX(), from.getZ()) <= RiteState.CLEARED && from.getY() >= 0 && from.getY() < RiteState.CEILING) {
                        machines.add(new Vec3(from.getX(), from.getY() + 0.5, from.getZ()));
                    }
                }
            }
        }
        seen.machines = machines;
    }

    private static boolean isFree(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static List<WorldShape> shapes(RiteEntity rite, float partialTick) {
        Seen seen = SEEN.get(rite);
        if (seen == null || rite.state() == null) {
            return List.of();
        }
        RiteShape shape = RiteShape.of(rite, seen, partialTick);
        // What is see-through comes last.
        return List.of(shape, shape.as(WorldShape.Mode.MODELS), shape.as(WorldShape.Mode.HOLES), shape.as(WorldShape.Mode.FLAT));
    }

    /** The parts of the blocks that are in the air, but not those of the altar. */
    static boolean isInTheAir(Shown block) {
        return block.part() != Part.ALTAR;
    }
}
