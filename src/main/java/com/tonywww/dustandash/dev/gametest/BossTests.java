package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.boss.BossConfig;
import com.tonywww.dustandash.content.boss.BossEntities;
import com.tonywww.dustandash.content.boss.BossEntity;
import com.tonywww.dustandash.content.boss.BossMovePacket;
import com.tonywww.dustandash.content.boss.Chapter;
import com.tonywww.dustandash.content.boss.rules.BossFight;
import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossForms.Look;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Footprint;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Mound;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Start;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/** The final boss in the world. How it fights is tested without the game, by {@code BossRulesTest}. */
final class BossTests {
    /** More than it takes to go through a phase when it is struck all the time. */
    private static final int LONGEST = 3000;

    private BossTests() {
    }

    static void register() {
        PlatformGameTests.register("boss/body", 20, context -> fight(context, BossTests::body));
        PlatformGameTests.register("boss/phases", 20, context -> fight(context, BossTests::phases));
        PlatformGameTests.register("boss/reload", 20, context -> fight(context, BossTests::reload));
        PlatformGameTests.register("boss/message", 20, context -> fight(context, BossTests::message));
        PlatformGameTests.register("boss/opponents", 20, context -> fight(context, BossTests::opponents));
        PlatformGameTests.register("boss/footing", 20, context -> duel(context, BossTests::footing));
        PlatformGameTests.register("boss/alone", 20, BossTests::alone);
        PlatformGameTests.register("boss/dimensions", 20, BossTests::dimensions);
        PlatformGameTests.register("boss/damage", 20, context -> duel(context, BossTests::damage));
        PlatformGameTests.register("boss/ends", 20, context -> duel(context, BossTests::ends));
        PlatformGameTests.register("boss/shield", 20, context -> duel(context, BossTests::shield));
        PlatformGameTests.register("boss/fall", 20, context -> duel(context, BossTests::fall));
        PlatformGameTests.register("boss/deep_ground", 20, context -> duel(context, BossTests::deepGround));
        PlatformGameTests.register("boss/passage", 20, context -> duel(context, BossTests::passage));
    }

    /** What happens between a boss and a player who can be hurt. */
    private interface Duel {
        void run(GameTestContext context, BossEntity boss, ServerPlayer player);
    }

    /** A boss and a player next to it. Time only passes for the boss, and only when the test wants it. */
    private static void fight(GameTestContext context, BiConsumer<GameTestContext, BossEntity> test) {
        ServerPlayer player = context.playerAt(context.pos(1, 4, 1));
        BossEntity boss = context.add(new BossEntity(BossEntities.AVATAR_OF_AZATHOTH.get(), context.level()));
        try {
            test.accept(context, boss);
        } finally {
            boss.discard();
            context.removePlayer(player);
        }
    }

    private static void duel(GameTestContext context, Duel test) {
        BossEntity boss = context.add(new BossEntity(BossEntities.AVATAR_OF_AZATHOTH.get(), context.level()));
        ServerPlayer player = context.opponentAt(boss.blockPosition().offset(6, 0, 0));
        try {
            test.run(context, boss, player);
        } finally {
            boss.discard();
            context.removePlayer(player);
        }
    }

    /** It goes on until {@code what} has happened. */
    private static void until(GameTestContext context, BossEntity boss, String what, BooleanSupplier happened) {
        for (int tick = 0; tick < LONGEST; tick++) {
            if (happened.getAsBoolean()) {
                return;
            }
            boss.tick();
        }
        context.check(false, "It never happens that " + what);
    }

    /** It goes on to the start of a phase as fast as it can. */
    private static void skipTo(GameTestContext context, BossEntity boss, int phase) {
        await(context, boss, Move.STEP);
        while (boss.phase() < phase) {
            strike(context, boss, 10000F);
            await(context, boss, Move.SHIFT);
            await(context, boss, Move.COUNT_IN);
        }
    }

    /** Whether a blow of someone takes any of its health. */
    private static boolean strike(GameTestContext context, BossEntity boss, float amount) {
        return hurts(boss, boss, context.level().damageSources().playerAttack(context.fakePlayer()), amount);
    }

    private static boolean hurts(BossEntity boss, Entity target, DamageSource source, float amount) {
        PlatformEntities.allowNextHit(boss);
        float before = boss.getHealth();
        target.hurt(source, amount);
        return boss.getHealth() < before;
    }

    private static void await(GameTestContext context, BossEntity boss, Move move) {
        for (int tick = 0; tick < LONGEST; tick++) {
            boss.tick();
            if (boss.plan().move() == move) {
                return;
            }
        }
        context.check(false, "It never comes to " + move);
    }

    /** It is hit where its blocks are and nowhere else, and only by somebody. */
    private static void body(GameTestContext context, BossEntity boss) {
        context.check(!strike(context, boss, 10F), "It can be hurt before the fight begins");
        for (int tick = 0; tick < 30; tick++) {
            boss.tick();
            Vec3 middle = boss.position().add(boss.middleFromHere(1F));
            List<AABB> boxes = context.level().getEntities((Entity) null, boss.getBoundingBox().inflate(1), part ->
                part.isPickable() && PlatformEntities.parent(part) == boss).stream().map(Entity::getBoundingBox).toList();
            BossMoves.blocks(boss.plan(), boss.beat(0), true).stream().filter(block -> block.y() > 0).forEach(block ->
                context.check(boxes.stream().anyMatch(box -> box.contains(middle.add(block.x(), block.y(), block.z()))), "Nothing to hit at " + block));
            // Each box is around a few blocks that are close to each other. All of a body is always wider than that.
            context.check(boxes.stream().allMatch(box -> Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize())) < 7.5),
                "It is hit where it is not");
        }
        DamageSources sources = context.level().damageSources();
        context.check(hurts(boss, boss.getParts()[0], sources.playerAttack(context.fakePlayer()), 10F), "A blow at a part of it does nothing");
        context.checkEqual(290F, boss.getHealth(), "Health after a blow of 10");
        context.check(!hurts(boss, boss, sources.fall(), 10F), "It is hurt by a fall");
        context.check(!hurts(boss, boss, sources.inWall(), 10F), "It is hurt by a wall");
        hurts(boss, boss, sources.fellOutOfWorld(), Float.MAX_VALUE);
        context.check(boss.isDeadOrDying(), "It cannot be killed by a command");
    }

    /** One blow never takes more than a phase, and after the last one it is over. */
    private static void phases(GameTestContext context, BossEntity boss) {
        await(context, boss, Move.STEP);
        for (int phase = 1; phase <= BossFight.LAST_PHASE; phase++) {
            context.checkEqual(phase, boss.phase(), "Phase");
            strike(context, boss, 10000F);
            context.checkEqual(phase == BossFight.LAST_PHASE ? 1F : 300F - 75F * phase, boss.getHealth(), "Health at the end of phase " + phase);
            if (phase == BossFight.LAST_PHASE) {
                break;
            }
            if (phase == BossFight.LAST_PHASE - 1) {
                await(context, boss, Move.NULLIFY);
                context.check(!strike(context, boss, 10F), "It is hurt while there is nothing");
            }
            await(context, boss, Move.SHIFT);
            context.check(!strike(context, boss, 10F), "It is hurt while it changes");
            await(context, boss, Move.COUNT_IN);
        }
        await(context, boss, Move.SCATTER);
        for (int tick = 0; tick < 400 && !boss.isDeadOrDying(); tick++) {
            boss.tick();
        }
        context.check(boss.isDeadOrDying(), "It does not die");
    }

    /** After the world was loaded it goes on where it was. */
    private static void reload(GameTestContext context, BossEntity boss) {
        await(context, boss, Move.STEP);
        strike(context, boss, 10000F);
        await(context, boss, Move.SHIFT);
        await(context, boss, Move.STEP);
        strike(context, boss, 5F);
        BossEntity restored = context.reload(boss, new BossEntity(BossEntities.AVATAR_OF_AZATHOTH.get(), context.level()));
        context.checkEqual(2, restored.phase(), "Phase");
        context.checkEqual(220F, restored.getHealth(), "Health");
        context.checkEqual(boss.setting(), restored.setting(), "What it has learned");
        Vec3 middle = boss.position().add(boss.middleFromHere(1F));
        restored.tick();
        context.checkEqual(Move.COUNT_IN, restored.plan().move(), "First move");
        context.check(middle.distanceTo(restored.position().add(restored.middleFromHere(1F))) < 1e-6, "The arena is somewhere else");
        strike(context, restored, 10000F);
        context.checkEqual(150F, restored.getHealth(), "Health at the end of the phase");
    }

    /** Every player after the first adds 55% of its health, whenever they come. It keeps what it has lost, and more than the game allows counts, too. */
    private static void opponents(GameTestContext context, BossEntity boss) {
        await(context, boss, Move.STEP);
        context.checkEqual(300F, boss.getMaxHealth(), "Health for one");
        strike(context, boss, 30F);
        List<ServerPlayer> others = new ArrayList<>();
        try {
            for (int count = 2; count <= 6; count++) {
                others.add(context.playerAt(context.pos(1, 4, 1)));
                boss.tick();
                float most = Math.min(1024F, 300F * (1 + 0.55F * (count - 1)));
                context.check(Math.abs(most - boss.getMaxHealth()) < 0.01F, "It has " + boss.getMaxHealth() + " health for " + count);
                context.check(Math.abs(0.9F * most - boss.getHealth()) < 0.01F, "It has " + boss.getHealth() + " health left for " + count);
            }
            float before = boss.getHealth();
            strike(context, boss, 100F);
            context.check(Math.abs(before - boss.getHealth() - 100 * 1024 / 1125F) < 0.01F, "A blow of 100 takes " + (before - boss.getHealth()));
        } finally {
            others.forEach(context::removePlayer);
        }
        boss.tick();
        context.checkEqual(1024F, boss.getMaxHealth(), "Health once they are gone");
        BossEntity restored = context.reload(boss, new BossEntity(BossEntities.AVATAR_OF_AZATHOTH.get(), context.level()));
        float left = restored.getHealth();
        restored.tick();
        context.checkEqual(1024F, restored.getMaxHealth(), "Health after the world was loaded");
        context.checkEqual(left, restored.getHealth(), "Health left after the world was loaded");
    }

    /** What the client says is firm is. The server does not throw out who stands on it, does not go up to them, and throws them off with its blows. */
    private static void footing(GameTestContext context, BossEntity boss, ServerPlayer player) {
        // Above all hills: the arena is larger than the area of the test, and nobody may stand on anything else.
        boss.setPos(boss.position().add(0, 260, 0));
        player.setPos(player.position().add(0, 260, 0));
        // Newer versions of the game show it only to a client that has said it got the chunk.
        boss.startSeenByPlayer(player);
        AABB feet = player.getBoundingBox();
        boss.support(List.of(feet.move(0, -feet.getYsize() - 0.01, 0)));
        context.check(!context.level().noCollision(player, feet.move(0, -0.1, 0)), "Its body is not firm");
        context.check(context.level().noCollision(player, feet), "Something else is in the way");
        boss.support(List.of());
        context.check(context.level().noCollision(player, feet.move(0, 3, 0)), "It is firm where it is not any more");

        await(context, boss, Move.STEP);
        for (int tick = 0; tick < LONGEST; tick++) {
            AABB highest = Arrays.stream(boss.getParts()).filter(Entity::isPickable).map(Entity::getBoundingBox).max(Comparator.comparingDouble(box -> box.maxY)).orElseThrow();
            player.setPos(highest.getCenter().x(), highest.maxY, highest.getCenter().z());
            player.setOnGround(true);
            player.verticalCollisionBelow = false;
            player.setDeltaMovement(Vec3.ZERO);
            boolean high = player.getY() - boss.middle().y() > BossMoves.AIR + 0.1;
            boss.tick();
            context.check(player.verticalCollisionBelow || !high, "The server does not know that they stand on something");
            context.checkEqual(0D, boss.plan().goal(), "How high it aims");
            if (player.getDeltaMovement().y() > 0.6) {
                context.check(boss.plan().move().isAttack(), "It throws them off with " + boss.plan().move());
                return;
            }
        }
        context.check(false, "It never throws them off");
    }

    /** The tests run in the overworld. */
    private static void dimensions(GameTestContext context) {
        BossConfig.Fight config = BossConfig.FIGHT;
        List<String> nether = List.of("minecraft:the_nether");
        context.check(!config.limitDimensions.get(), "The dimensions are limited by default");
        context.checkEqual(List.of("minecraft:overworld"), config.dimensions.get(), "Default dimensions");
        BossEntity there = context.add(new BossEntity(BossEntities.AVATAR_OF_AZATHOTH.get(), context.level()));
        config.dimensions.during(nether, there::tick);
        context.check(!there.isRemoved(), "It goes although no dimension is ruled out");
        config.limitDimensions.during(true, () -> {
            context.check(canCome(context), "It goes from a dimension that is in the list");
            config.dimensions.during(nether, () -> {
                context.check(!canCome(context), "It stays in a dimension that is not in the list");
                there.tick();
                context.check(!there.isRemoved(), "One that was there before has to go");
            });
            config.dimensions.during(List.of(), () -> context.check(!canCome(context), "It stays although there is no dimension for it"));
        });
        there.discard();
    }

    /** Whether a new one is still there after its first tick. */
    private static boolean canCome(GameTestContext context) {
        BossEntity boss = context.add(new BossEntity(BossEntities.AVATAR_OF_AZATHOTH.get(), context.level()));
        boss.tick();
        boolean stays = !boss.isRemoved();
        boss.discard();
        return stays;
    }

    /** What the client gets is enough to work out the same move. */
    private static void message(GameTestContext context, BossEntity boss) {
        await(context, boss, Move.STEP);
        Plan step = boss.plan();
        Start echo = new Start(Move.ECHO, 3, step.setting(), step.shape(), step.next(), step.from(), 7.5, step.start().player(), 8.5,
            List.of(new Footprint(1, 0, 2), new Footprint(1.5, 8, 2)), List.of(new Cell(1, 0.5, -1, 0, 1, 0, Look.MAGMA)));
        for (Start start : List.of(step.start(), echo)) {
            BossMovePacket sent = new BossMovePacket(boss.getId(), boss.position(), start, 1234567890123L, 9.5, List.of(new Mound(1, 2.5, 8, -3.5)), 17);
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            sent.write(buffer);
            context.checkEqual(sent, BossMovePacket.read(buffer), "Message");
            context.check(!buffer.isReadable(), "The message was not read completely");
            buffer.release();
        }
    }

    /** Without anybody near by nothing happens, and it does not go away. */
    private static void alone(GameTestContext context) {
        BossEntity boss = context.add(new BossEntity(BossEntities.AVATAR_OF_AZATHOTH.get(), context.level()));
        context.later(10, () -> {
            context.check(boss.isAlive(), "It is gone");
            context.check(boss.plan() == null, "It fights nobody");
            boss.discard();
        });
    }

    /** Whoever stands still is struck, and as hard as the configuration says, before armor. */
    private static void damage(GameTestContext context, BossEntity boss, ServerPlayer player) {
        for (int blow = 0; blow < 5; blow++) {
            float before = player.getHealth();
            until(context, boss, "it strikes", () -> player.getHealth() < before);
            Move move = boss.plan().move();
            float expected = (float) BossConfig.FIGHT.damages().get(move).amount(BossConfig.FIGHT.attackDamage.get());
            context.check(Math.abs(before - player.getHealth() - expected) < 0.01F, move + " does " + (before - player.getHealth()) + " instead of " + expected);
            context.check(player.getDeltaMovement().horizontalDistance() > 0.1, "It does not push");
            // They have to stay in the arena.
            player.setDeltaMovement(Vec3.ZERO);
        }
        context.checkEqual(24F, (float) BossConfig.FIGHT.damages().get(Move.LOOP).amount(20), "4 and all of 20");
    }

    /** Whoever dies becomes a part of what it is at that moment. Whoever is there when it is over has won. */
    private static void ends(GameTestContext context, BossEntity boss, ServerPlayer player) {
        for (int phase = 1; phase <= BossFight.LAST_PHASE; phase++) {
            skipTo(context, boss, phase);
            float before = player.getHealth();
            until(context, boss, "it strikes", () -> player.getHealth() < before);
            context.checkEqual(Component.translatable("death.attack.avatar_of_azathoth." + phase, player.getDisplayName()),
                player.getCombatTracker().getDeathMessage(), "Death in phase " + phase);
        }
        context.checkEqual(0, Chapter.known(player), "Won before the end");
        strike(context, boss, 10000F);
        until(context, boss, "it dies", boss::isDeadOrDying);
        context.checkEqual(Chapter.SLAIN, Chapter.known(player), "Won");
    }

    /** A shield keeps a blow off that comes from where it is held. */
    private static void shield(GameTestContext context, BossEntity boss, ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        player.startUsingItem(InteractionHand.MAIN_HAND);
        for (int tick = 0; tick < 10; tick++) {
            player.doTick();
        }
        context.check(player.isBlocking(), "The shield is not up");
        ResourceKey<DamageType> type = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "avatar_of_azathoth");
        // A little to the side: 26.x cannot tell the angle of a blow from exactly behind, and may then block it.
        Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize().yRot(0.2F);
        for (boolean front : new boolean[] {true, false}) {
            Vec3 from = player.position().add(look.scale(front ? 3 : -3)).add(0, 1, 0);
            float before = player.getHealth();
            PlatformEntities.allowNextHit(player);
            PlatformEntities.hurt(player, PlatformEntities.damage(context.level(), type, boss, from, ""), 10F);
            context.checkEqual(front, player.getHealth() == before, "Kept off a blow from " + (front ? "the front" : "behind"));
        }
    }

    /** Whoever flies is struck, too. They fall for a moment and may then fly on. */
    private static void fall(GameTestContext context, BossEntity boss, ServerPlayer player) {
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.setOnGround(false);
        player.setPos(player.getX(), player.getY() + 12, player.getZ());
        until(context, boss, "it strikes down who flies", () -> !player.getAbilities().flying);
        context.check(player.getHealth() < player.getMaxHealth(), "They are not hurt");
        context.check(boss.plan().isHigh(), "It does not aim up");
        context.check(player.getDeltaMovement().y() < -0.5, "They do not fall");
        until(context, boss, "they fly on", () -> player.getAbilities().flying);
        // Whoever is gone when it ends must not lose it for ever.
        until(context, boss, "it strikes again", () -> !player.getAbilities().flying);
        boss.discard();
        context.check(player.getAbilities().flying, "They cannot fly any more after it has gone");
    }

    /** Deep ground slows whoever stands on it, but not in the air, and nobody any longer once the boss is gone. */
    private static void deepGround(GameTestContext context, BossEntity boss, ServerPlayer player) {
        double usual = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        skipTo(context, boss, 3);
        await(context, boss, Move.BEND);
        Vec3 deep = boss.middle().add(BossMoves.deepGround(boss.plan()).x(), 0, BossMoves.deepGround(boss.plan()).z());
        player.setPos(deep);
        until(context, boss, "the ground gets deep", () -> player.getAttributeValue(Attributes.MOVEMENT_SPEED) < usual * 0.6);
        player.setPos(deep.add(0, 5, 0));
        boss.tick();
        context.checkEqual(usual, player.getAttributeValue(Attributes.MOVEMENT_SPEED), "Speed in the air");
        player.setPos(deep);
        boss.tick();
        context.check(player.getAttributeValue(Attributes.MOVEMENT_SPEED) < usual * 0.6, "It is not deep any more");
        boss.discard();
        context.checkEqual(usual, player.getAttributeValue(Attributes.MOVEMENT_SPEED), "Speed once it is gone");
    }

    /** While the edges of the arena are one, whoever walks out on one side comes in on the other. */
    private static void passage(GameTestContext context, BossEntity boss, ServerPlayer player) {
        skipTo(context, boss, 4);
        await(context, boss, Move.WRAP);
        until(context, boss, "the arena is open", () -> boss.beat(0) > 1.5);
        BossMoves.Spot open = BossMoves.opening(boss.plan());
        Vec3 out = new Vec3(open.x(), 0, open.z()).scale(BossMoves.ARENA - 0.2);
        player.setPos(boss.middle().add(out));
        boss.tick();
        Vec3 now = player.position().subtract(boss.middle());
        context.check(now.dot(out) < 0 && now.horizontalDistance() < BossMoves.ARENA && now.y() == 0, "They come out at " + now);
    }
}
