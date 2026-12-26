package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossEntities;
import com.tonywww.dustandash.content.boss.BossEntity;
import com.tonywww.dustandash.content.boss.BossMovePacket;
import com.tonywww.dustandash.content.boss.rules.BossFooting;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.platform.client.PlatformClient;
import com.tonywww.dustandash.platform.client.PlatformView;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The client half of the module: what the boss, its arena and the sky above it look like, and what is heard of them. */
public final class BossClient {
    private static final Map<BossEntity, Seen> SEEN = new HashMap<>();
    /** From farther away than this nothing of the fight is shown but the boss itself. */
    private static final double SIGHT = 80;

    private BossClient() {
    }

    /** What the client keeps of a boss from tick to tick. */
    private static final class Seen {
        private final BossEffects effects = new BossEffects();
        private final BossSky sky = new BossSky();
        private final BossVoice voice = new BossVoice();
        private final BossFooting footing = new BossFooting();
        private Plan plan;
        private int beat;
    }

    /**
     * What there is to see at a moment. All places count from the middle of the arena, on its ground.
     *
     * @param middle this middle, seen from where the entity is drawn
     * @param eye    where the camera is
     * @param viewer where the feet of the player are
     */
    record Frame(BossEntity boss, Plan plan, double beat, double time, Vec3 middle, Vec3 eye, Vec3 viewer) {
        private static Frame of(BossEntity boss, float partialTick) {
            Player player = Minecraft.getInstance().player;
            Vec3 eye = PlatformView.eye().subtract(boss.middle());
            return new Frame(boss, boss.plan(), boss.beat(partialTick), boss.tickCount + partialTick, boss.middleFromHere(partialTick), eye,
                player == null ? eye : player.getPosition(partialTick).subtract(boss.middle()));
        }

        /** Whether the player is in the air, where what happens on the ground says little. */
        boolean isUp() {
            return viewer.y() >= BossMoves.AIR;
        }

        /** How far the camera is from the middle, to the side. */
        double distance() {
            return Math.hypot(eye.x(), eye.z());
        }

        Boxes boxes(WorldShape.Vertices vertices) {
            return new Boxes(vertices, middle, eye);
        }
    }

    public static void bootstrap() {
        BossMovePacket.MESSAGE.handleOnClient(BossClient::follow);
        PlatformClient.shapes(BossEntities.AVATAR_OF_AZATHOTH, BossClient::shapes);
        PlatformClient.overlayAboveAll("boss_name", (canvas, width, height) -> {
            BossEntity boss = nearest();
            if (boss != null) {
                BossBar.draw(canvas, width, boss);
            }
        });
        PlatformView.fog(() -> {
            BossEntity boss = nearest();
            return boss == null ? null : SEEN.get(boss).sky.fog(Frame.of(boss, 0));
        });
        PlatformView.tilt(() -> {
            BossEntity boss = nearest();
            return boss == null ? null : SEEN.get(boss).sky.tilt();
        });
        PlatformClient.onLogout(SEEN::clear);
    }

    private static void follow(BossMovePacket message) {
        Level level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(message.boss()) instanceof BossEntity boss) {
            boss.follow(message);
        }
    }

    /** The boss whose arena the player is in or close to. */
    @Nullable
    static BossEntity nearest() {
        Level level = Minecraft.getInstance().level;
        Vec3 eye = PlatformView.eye();
        return SEEN.keySet().stream().filter(boss -> !boss.isRemoved() && boss.level() == level && boss.middle().distanceTo(eye) < SIGHT)
            .min(Comparator.comparingDouble(boss -> boss.middle().distanceToSqr(eye))).orElse(null);
    }

    /** Once for each tick of a boss, after it has gone on. */
    public static void tick(BossEntity boss) {
        if (boss.plan() == null) {
            return;
        }
        SEEN.keySet().removeIf(other -> other.isRemoved() || other.level() != boss.level());
        Seen seen = SEEN.computeIfAbsent(boss, key -> new Seen());
        Frame frame = Frame.of(boss, 0);
        int beat = (int) frame.beat();
        boolean starts = (seen.plan != frame.plan() || seen.beat != beat) && beat < frame.plan().move().beats();
        seen.plan = frame.plan();
        seen.beat = beat;
        support(boss, seen.footing);
        seen.effects.tick(frame, starts);
        seen.sky.tick(frame, starts);
        seen.voice.tick(frame, starts);
    }

    /** Its body is firm for the player, and takes them along when they stand on it. */
    private static void support(BossEntity boss, BossFooting footing) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        Vec3 middle = boss.middle();
        boolean stands = player.onGround() && !player.isPassenger() && !player.isSpectator();
        double[] way = footing.follow(boss.plan(), boss.body(), box(player, middle), stands);
        // Being moved must not stop their fall: with nothing to press them down they would not stand on it in the next tick.
        Vec3 speed = player.getDeltaMovement();
        if (way != null) {
            player.move(MoverType.SHULKER_BOX, new Vec3(way[0], way[1], way[2]));
        }
        double lift = stands ? footing.lift(box(player, middle)) : 0;
        if (lift > 0) {
            player.move(MoverType.SHULKER_BOX, new Vec3(0, lift, 0));
        }
        player.setDeltaMovement(speed);
        player.setOnGround(player.onGround() || way != null || lift > 0);
        boss.support(footing.firm(box(player.getRootVehicle(), middle), BossEntity.FIRM).stream()
            .map(box -> new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).move(middle)).toList());
    }

    private static BossFooting.Box box(Entity entity, Vec3 middle) {
        AABB box = entity.getBoundingBox().move(middle.reverse());
        return new BossFooting.Box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    private static List<WorldShape> shapes(BossEntity boss, float partialTick) {
        Seen seen = SEEN.get(boss);
        if (seen == null || boss.plan() == null) {
            return List.of();
        }
        Frame frame = Frame.of(boss, partialTick);
        BossGroundShape ground = new BossGroundShape(frame, seen.effects.deepGround(), seen.effects.deepness(partialTick), WorldShape.Mode.BLOCKS);
        BossBodyShape body = BossBodyShape.of(frame);
        // Those of one kind stay together. With a shader pack holes may not hide what comes after them, so the sky comes before them.
        return List.of(ground, new BossEffectsShape(frame, seen.effects, partialTick, WorldShape.Mode.BLOCKS), body, seen.sky.pieces(frame, partialTick),
            body.as(WorldShape.Mode.MODELS), seen.sky.horizon(frame, partialTick),
            ground.holes(), new BossEffectsShape(frame, seen.effects, partialTick, WorldShape.Mode.HOLES), body.as(WorldShape.Mode.HOLES),
            new BossAirShape(frame), new BossEffectsShape(frame, seen.effects, partialTick, WorldShape.Mode.FLAT));
    }
}
