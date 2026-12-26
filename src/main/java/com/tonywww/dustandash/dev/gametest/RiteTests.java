package com.tonywww.dustandash.dev.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonywww.dustandash.api.RiteApi;
import com.tonywww.dustandash.content.boss.BossEntities;
import com.tonywww.dustandash.content.boss.BossEntity;
import com.tonywww.dustandash.content.boss.Imprint;
import com.tonywww.dustandash.content.boss.ImprintEntity;
import com.tonywww.dustandash.content.boss.Rite;
import com.tonywww.dustandash.content.boss.RiteRules;
import com.tonywww.dustandash.content.boss.Rites;
import com.tonywww.dustandash.content.boss.rules.BossForms;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.content.boss.rules.RiteState.Stage;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.world.WorldBlocks;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The ritual in the world, from the altar to the last block that comes back. All of it takes place on a platform high above the area
 * of the test, which is much smaller than the arena, and within one tick, so that no two of them meet.
 */
final class RiteTests {
    private static final List<Supplier<Item>> GEMS = List.of(ElementItems.FIRE_GEM, ElementItems.LIFE_GEM, ElementItems.EARTH_GEM, ElementItems.METAL_GEM,
        ElementItems.ORDER_GEM);
    private static final int REACH = 19;

    /** As a data pack might write it: no ground to clear, no blood, other blocks and items, something for the altar and the step of another mod. */
    private static final String OTHER_STEP = "dustandash_test:wait";
    private static final String OTHER = """
        {"altar": "minecraft:gold_block", "source": "minecraft:glowstone", "steps": [
          {"type": "build", "blocks": 2},
          {"type": "gems", "items": ["minecraft:apple", "#minecraft:planks"]},
          {"type": "offer", "item": "minecraft:diamond", "count": 5},
          {"type": "dustandash_test:wait", "ticks": 7},
          {"type": "name", "tool": "minecraft:stick"}]}""";
    /** What a mod that listens has heard of. */
    private static final List<String> HEARD = new ArrayList<>();

    private RiteTests() {
    }

    static void register() {
        RiteApi.register(OTHER_STEP, new RiteApi.Step() {
            @Override
            public void tick(RiteApi.Ritual ritual, JsonObject options) {
                int waited = PlatformNbt.getInt(ritual.data(), OTHER_STEP) + 1;
                ritual.data().putInt(OTHER_STEP, waited);
                if (waited == options.get("ticks").getAsInt()) {
                    ritual.complete(OTHER_STEP);
                }
            }
        });
        RiteApi.listen(new RiteApi.Listener() {
            @Override
            public void begun(RiteApi.Ritual ritual) {
                HEARD.clear();
            }

            @Override
            public void stepDone(RiteApi.Ritual ritual, String type) {
                HEARD.add(type);
            }

            @Override
            public void called(RiteApi.Ritual ritual, LivingEntity boss) {
                HEARD.add("called");
            }

            @Override
            public void ended(RiteApi.Ritual ritual, boolean won) {
                HEARD.add(won ? "won" : "given up");
            }
        });
        PlatformGameTests.register("rite/data_pack", 20, context -> hold(context, RiteTests::dataPack));
        PlatformGameTests.register("rite/wrong_files", 20, RiteTests::wrongFiles);
        PlatformGameTests.register("rite/older_blocks", 20, RiteTests::olderBlocks);
        PlatformGameTests.register("rite/altar", 20, RiteTests::altar);
        PlatformGameTests.register("rite/ground", 20, context -> hold(context, RiteTests::ground));
        PlatformGameTests.register("rite/stopped_game", 20, context -> hold(context, RiteTests::stoppedGame));
        PlatformGameTests.register("rite/forsaken", 20, context -> hold(context, RiteTests::forsaken));
        PlatformGameTests.register("rite/ring", 20, context -> hold(context, RiteTests::ring));
        PlatformGameTests.register("rite/won", 20, context -> hold(context, RiteTests::won));
        PlatformGameTests.register("rite/lost", 20, context -> hold(context, RiteTests::lost));
        PlatformGameTests.register("rite/one_at_a_time", 20, context -> hold(context, RiteTests::oneAtATime));
    }

    private interface Test {
        void run(Place place);
    }

    /** An altar on a platform, on which there are hills, a hole, a chest and some water, and someone who holds the ritual. */
    private static final class Place {
        private final GameTestContext context;
        private final ServerLevel level;
        private final BlockPos altar;
        private final ServerPlayer player;

        private Place(GameTestContext context) {
            this.context = context;
            this.level = context.level();
            this.altar = context.center().above(100);
            this.player = context.opponentAt(altar.offset(0, 0, 3));
        }

        private void set(int x, int y, int z, Block block) {
            set(x, y, z, block.defaultBlockState());
        }

        /** Neighbours are not told: otherwise the water would flow while it is built. */
        private void set(int x, int y, int z, BlockState block) {
            level.setBlock(altar.offset(x, y, z), block, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }

        private void build() {
            // The world of the tests may have hills of its own, or caves.
            clear();
            for (int x = -REACH; x <= REACH; x++) {
                for (int z = -REACH; z <= REACH; z++) {
                    set(x, -2, z, Blocks.STONE);
                    set(x, -1, z, Blocks.GRASS_BLOCK);
                }
            }
            for (int x = 4; x <= 6; x++) {
                for (int z = 8; z <= 10; z++) {
                    set(x, 0, z, Blocks.DIRT);
                }
            }
            set(5, 1, 9, Blocks.SAND);
            set(5, 2, 9, Blocks.TORCH);
            set(3, 0, 3, Blocks.DIRT);
            set(3, 1, 3, Blocks.DIRT);
            set(-5, 0, 9, Blocks.OAK_LOG);
            set(-5, 1, 9, Blocks.OAK_LOG);
            set(-5, 22, 9, Blocks.STONE);
            set(-5, 24, 9, Blocks.STONE);
            set(9, -1, -2, Blocks.AIR);
            set(-9, -1, -3, Blocks.WATER);
            set(-10, 0, 0, Blocks.CHEST);
            ((ChestBlockEntity) level.getBlockEntity(altar.offset(-10, 0, 0))).setItem(3, new ItemStack(Items.DIAMOND, 5));
            set(0, 0, 0, Blocks.CRYING_OBSIDIAN);
            set(0, 1, 0, Blocks.OAK_FENCE);
            set(0, 2, 0, WorldBlocks.DUST_SOURCE.get());
        }

        private Map<BlockPos, BlockState> blocks() {
            Map<BlockPos, BlockState> blocks = new HashMap<>();
            BlockPos.betweenClosed(altar.offset(-REACH, -2, -REACH), altar.offset(REACH, 25, REACH)).forEach(pos -> blocks.put(pos.immutable(), level.getBlockState(pos)));
            return blocks;
        }

        /** Everything has to be as it was, but for {@code others}. */
        private void compare(Map<BlockPos, BlockState> before, Map<BlockPos, BlockState> others) {
            Map<BlockPos, BlockState> wanted = new HashMap<>(before);
            wanted.putAll(others);
            blocks().forEach((pos, now) -> context.checkEqual(wanted.get(pos), now, "At " + pos.subtract(altar)));
            ItemStack kept = ((ChestBlockEntity) level.getBlockEntity(altar.offset(-10, 0, 0))).getItem(3);
            context.check(kept.is(Items.DIAMOND) && kept.getCount() == 5, "The chest has lost " + kept);
        }

        private Rite rite() {
            Rite rite = Rites.of(level).at(altar);
            context.check(rite != null, "There is no ritual");
            return rite;
        }

        private RiteState state() {
            return rite().state();
        }

        private Rite begin() {
            Rites.of(level).begin(altar.above(2), player);
            return rite();
        }

        private void stand(double x, double y, double z) {
            player.setPos(altar.getX() + 0.5 + x, altar.getY() + y, altar.getZ() + 0.5 + z);
        }

        /** Someone walks along the line. */
        private void walk() {
            for (double angle = 0; angle < Math.PI * 2; angle += 0.05) {
                stand(Math.sin(angle) * BossMoves.ARENA, 0, Math.cos(angle) * BossMoves.ARENA);
                rite().tick();
            }
            context.check(state().isCleared(), "The ground is not cleared");
            stand(0, 0, 3);
        }

        private void use(ItemStack stack, BlockPos pos, Direction side, Vec3 at) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, new BlockHitResult(at, side, pos, false));
        }

        private void put(Supplier<Item> item, Spot circle) {
            ItemStack stack = new ItemStack(item.get(), 2);
            BlockPos ground = altar.offset((int) circle.x(), -1, (int) circle.z());
            use(stack, ground, Direction.UP, Vec3.atBottomCenterOf(ground).add(0.4, 1, 0));
            context.checkEqual(1, stack.getCount(), "Left of " + stack);
        }

        /** Something for the altar, which leaves the rest. */
        private void offer(Item item, int count, int rest) {
            ItemStack stack = new ItemStack(item, count);
            use(stack, altar, Direction.EAST, Vec3.atCenterOf(altar).add(0.5, 0, 0));
            context.checkEqual(rest, stack.getCount(), "Left of " + count + " " + item);
        }

        private void bleed() {
            ItemStack flint = new ItemStack(EquipmentItems.SHARPEN_FLINT.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, flint);
            PlatformEntities.allowNextHit(player);
            flint.use(level, player, InteractionHand.MAIN_HAND);
            context.check(rite().isFighter(player), "The blood was not taken");
        }

        /** The steps between the ground and the name. */
        private void prepare() {
            walk();
            for (int x = -2; x <= 2; x++) {
                set(x, 0, -5, Blocks.BRICKS);
                set(x, 1, -5, x == 0 ? Blocks.GLASS : Blocks.BRICKS);
            }
            for (int i = 0; i < GEMS.size(); i++) {
                put(GEMS.get(i), RiteState.CIRCLES.get(i));
            }
            put(ElementItems.FOREVER_DARK_CRYSTAL, RiteState.SIDES.get(0));
            put(ElementItems.ETERNAL_LIGHT_CRYSTAL, RiteState.SIDES.get(1));
            bleed();
            for (int tick = 0; tick < 10; tick++) {
                rite().tick();
            }
            context.checkEqual(10, state().work(), "Blocks in the frame");
        }

        private void carve() {
            for (Direction side : new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
                context.checkEqual(Stage.PREPARING, state().stage(), "Stage before the name");
                use(new ItemStack(MaterialItems.BLOODY_FLINT.get()), altar, side, Vec3.atCenterOf(altar).relative(side, 0.5));
            }
            context.checkEqual(Stage.NAMED, state().stage(), "Stage with the name");
        }

        /** Until it is there; the player keeps out of the way of the ring. */
        private BossEntity call() {
            stand(0, 3, 6);
            for (int tick = 0; tick <= RiteState.COMES * RiteState.BEAT; tick++) {
                rite().tick();
            }
            context.checkEqual(Stage.FIGHTING, state().stage(), "Stage");
            List<BossEntity> bosses = level.getEntitiesOfClass(BossEntity.class, area());
            context.checkEqual(1, bosses.size(), "Number of bosses");
            stand(0, 0, 6);
            return bosses.get(0);
        }

        private AABB area() {
            return new AABB(altar).inflate(REACH, 30, REACH);
        }

        /** What lies there, but for the blade someone has cut themselves with. */
        private List<Item> items() {
            return level.getEntitiesOfClass(ItemEntity.class, area()).stream().map(item -> item.getItem().getItem())
                .filter(item -> item != MaterialItems.BLOODY_FLINT.get()).toList();
        }

        /** The imprint of what was built can be set up and taken away again, and keeps its shape. */
        private void imprint() {
            ItemStack stack = level.getEntitiesOfClass(ItemEntity.class, area()).stream().map(ItemEntity::getItem).filter(item -> item.is(Imprint.ITEM.get())).findFirst().orElseThrow();
            player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
            BlockPos ground = altar.offset(2, -1, 4);
            Imprint.ITEM.get().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(ground.above()), Direction.UP, ground, false)));
            context.check(player.getMainHandItem().isEmpty(), "It was not set up");
            ImprintEntity imprint = level.getEntitiesOfClass(ImprintEntity.class, area()).get(0);
            context.checkEqual(10, imprint.pieces().size(), "Blocks of the imprint");
            ImprintEntity restored = context.reload(imprint, new ImprintEntity(BossEntities.IMPRINT.get(), level));
            context.checkEqual(imprint.pieces(), restored.pieces(), "Blocks of the imprint after it was saved");
            context.check(imprint.skipAttackInteraction(player), "It was hurt");
            context.check(imprint.isRemoved(), "It was not taken away");
            context.checkEqual(2L, level.getEntitiesOfClass(ItemEntity.class, area()).stream().filter(item -> PlatformItems.sameStack(stack, item.getItem())).count(),
                "Imprints of the same shape");
        }

        /** What the altar leaves behind once the name was written. */
        private Map<BlockPos, BlockState> spent() {
            return Map.of(altar, Blocks.OBSIDIAN.defaultBlockState(), altar.above(2), Blocks.AIR.defaultBlockState());
        }

        /** Until everything is back. */
        private void returning() {
            Rite rite = rite();
            for (int tick = 0; tick < RiteState.ALL_BACK + 5 && !rite.isOver(); tick++) {
                rite.tick();
            }
            context.check(rite.isOver(), "It never ends");
            context.check(Rites.of(level).at(altar) == null, "It is over but still there");
        }

        private void remove() {
            Rite rite = Rites.of(level).at(altar);
            if (rite != null) {
                rite.end();
                for (int tick = 0; tick < RiteState.ALL_BACK + 5; tick++) {
                    rite.tick();
                }
            }
            clear();
            context.removePlayer(player);
        }

        private void clear() {
            BlockPos.betweenClosed(altar.offset(-REACH, -2, -REACH), altar.offset(REACH, 25, REACH)).forEach(pos ->
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
            // Only now: a chest of the world drops what was in it.
            level.getEntitiesOfClass(Entity.class, area(), entity -> entity != player).forEach(Entity::discard);
        }
    }

    private static void hold(GameTestContext context, Test test) {
        Place place = new Place(context);
        try {
            place.build();
            test.run(place);
        } finally {
            place.remove();
        }
    }

    /** Nothing but the two blocks of an altar begins a ritual, as soon as a player has put them there. They become one, until it is given up. */
    private static void altar(GameTestContext context) {
        ServerLevel level = context.level();
        BlockPos altar = context.pos(4, 1, 4);
        level.setBlockAndUpdate(altar.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(altar.above().east(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(altar.above(2).east(), Blocks.STONE.defaultBlockState());
        use(context, new ItemStack(Items.CRYING_OBSIDIAN), altar.below(), Direction.UP);
        context.later(2, () -> {
            context.check(level.getBlockState(altar).is(Blocks.CRYING_OBSIDIAN), "The altar was not put down");
            context.check(Rites.of(level).at(altar) == null, "It begins without a dust source");
            use(context, new ItemStack(WorldBlocks.DUST_SOURCE.get()), altar.above(2).east(), Direction.WEST);
            // Even if the game stops right after that.
            Rites.unload(level);
            context.later(2, () -> {
                Rite rite = Rites.of(level).at(altar);
                context.check(rite != null, "It does not begin");
                context.checkEqual(2, rite.state().source(), "Height of the dust source");
                for (int tick = 0; tick < RiteState.JOINS; tick++) {
                    rite.tick();
                }
                context.check(level.getBlockState(altar).is(Rites.ALTAR.get()) && level.getBlockState(altar.above(2)).isAir(), "The two blocks do not become one");
                level.setBlockAndUpdate(altar, Blocks.AIR.defaultBlockState());
                rite.tick();
                context.checkEqual(Stage.RETURNING, rite.state().stage(), "Stage without the altar");
                while (!rite.isOver()) {
                    rite.tick();
                }
                context.check(level.getBlockState(altar).is(Blocks.CRYING_OBSIDIAN) && level.getBlockState(altar.above(2)).is(WorldBlocks.DUST_SOURCE.get()),
                    "The two blocks are not back");
            });
        });
    }

    /** Someone comes, does it and is gone within the tick: other tests want to be alone. */
    private static void use(GameTestContext context, ItemStack stack, BlockPos pos, Direction side) {
        ServerPlayer player = context.opponentAt(context.pos(4, 1, 7));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, player.level(), stack, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false));
        context.removePlayer(player);
    }

    /** The ground is even once someone has walked around it, but for the chest and the altar, and in the end it is as it was. */
    private static void ground(Place place) {
        Map<BlockPos, BlockState> before = place.blocks();
        place.begin();
        place.walk();
        for (Map.Entry<BlockPos, BlockState> block : place.blocks().entrySet()) {
            BlockPos at = block.getKey().subtract(place.altar);
            boolean inside = Math.hypot(at.getX(), at.getZ()) <= BossMoves.ARENA;
            boolean stays = at.getX() == 0 && at.getZ() == 0 || at.equals(new BlockPos(-10, 0, 0));
            if (inside && at.getY() >= 0 && at.getY() < RiteState.CEILING && !stays) {
                place.context.check(block.getValue().isAir(), "There is still " + block.getValue() + " at " + at);
            } else if (inside && at.getY() == -1) {
                place.context.check(block.getValue().isFaceSturdy(place.level, block.getKey(), Direction.UP), "Nobody can walk on " + block.getValue() + " at " + at);
            }
        }
        // Whoever has built something there in the meantime gets it back. Farther away the game may not know yet what lies there.
        place.set(3, 1, 3, Blocks.GOLD_BLOCK);
        place.level.setBlock(place.altar, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        place.rite().tick();
        // Close to the middle, where the game knows who is there even if the world is new.
        place.stand(3, 0, 3);
        place.returning();
        place.compare(before, Map.of());
        place.context.checkEqual(List.of(Items.GOLD_BLOCK), place.items(), "Items on the ground");
        place.context.check(place.level.noCollision(place.player), "Someone is stuck in the hill at " + place.player.position().subtract(Vec3.atBottomCenterOf(place.altar)) + " in "
            + place.player.getBoundingBox());
    }

    /** The game stops at a bad moment, before the world is saved: every block is in the file. */
    private static void stoppedGame(Place place) {
        Map<BlockPos, BlockState> before = place.blocks();
        place.begin();
        place.prepare();
        Rites.unload(place.level);
        place.context.checkEqual(5, place.state().song().size(), "Gems after the game was loaded");
        place.context.check(place.rite().isFighter(place.player), "The blood is forgotten");
        place.rite().tick();
        Map<BlockPos, BlockState> work = new HashMap<>();
        place.blocks().forEach((pos, block) -> {
            if (block.is(Blocks.BRICKS) || block.is(Blocks.GLASS)) {
                work.put(pos, block);
            }
        });
        place.carve();
        Rites.unload(place.level);
        place.context.checkEqual(Stage.NAMED, place.state().stage(), "Stage after the game was loaded");
        place.rite().end();
        place.returning();
        work.putAll(place.spent());
        place.compare(before, work);
        // It was not on the disk yet, so all of it comes once more, but nothing that was given.
        int items = place.items().size();
        Rites.unload(place.level);
        place.level.setBlock(place.altar.offset(5, 0, 9), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (Rites.of(place.level).at(place.altar) != null) {
            place.returning();
            place.compare(before, work);
            place.context.checkEqual(items, place.items().size(), "Number of items");
        }
    }

    /** If everyone goes away before the name is written, nothing is lost. */
    private static void forsaken(Place place) {
        place.begin();
        place.prepare();
        place.stand(0, 0, 200);
        place.rite().tick();
        place.context.checkEqual(Stage.PREPARING, place.state().stage(), "Stage right after they went");
        place.rite().end();
        List<Item> wanted = new ArrayList<>(GEMS.stream().map(Supplier::get).toList());
        wanted.add(ElementItems.FOREVER_DARK_CRYSTAL.get());
        wanted.add(ElementItems.ETERNAL_LIGHT_CRYSTAL.get());
        List<Item> back = place.items();
        place.context.check(back.size() == wanted.size() && back.containsAll(wanted), "Not all is back: " + back);
    }

    /** Each step can be another one, or not be there, and what is left of the altar and of the gifts is up to the data pack, too. */
    private static void dataPack(Place place) {
        GameTestContext context = place.context;
        RiteRules rules = RiteRules.usable(JsonParser.parseString(OTHER));
        for (boolean named : new boolean[] {false, true}) {
            place.set(0, 0, 0, Blocks.GOLD_BLOCK);
            place.set(0, 1, 0, Blocks.AIR);
            place.set(0, 2, 0, Blocks.GLOWSTONE);
            Rites.of(place.level).begin(place.altar, 2, place.player, rules);
            place.stand(0, 0, 3);
            for (int tick = 0; tick < RiteState.JOINED + 5; tick++) {
                place.rite().tick();
            }
            context.check(place.level.getBlockState(place.altar.offset(5, 0, 9)).is(Blocks.DIRT), "The ground is cleared although nobody wants that");
            context.checkEqual(0, place.state().left(1) > 0 ? 0 : 1, "Whether the other step is done too early");
            place.put(() -> Items.BIRCH_PLANKS, RiteState.CIRCLES.get(0));
            place.offer(Items.DIAMOND, 3, 0);
            // What has been given and what other mods remember is in the file.
            Rites.unload(place.level);
            context.checkEqual(2, place.state().left(0), "Diamonds that are missing");
            place.put(() -> Items.APPLE, RiteState.CIRCLES.get(1));
            place.set(1, 0, -5, Blocks.BRICKS);
            place.set(2, 0, -5, Blocks.BRICKS);
            for (int tick = 0; tick < 5; tick++) {
                place.rite().tick();
            }
            place.offer(Items.DIAMOND, 4, 2);
            context.check(place.state().mayBeNamed(), "Something is missing: " + HEARD);
            context.check(Set.copyOf(HEARD).equals(Set.of(RiteRules.GEMS, RiteRules.BUILD, OTHER_STEP)), "Before the next tick others know of " + HEARD);
            if (!named) {
                place.rite().end();
                Map<Item, Integer> back = new HashMap<>();
                place.level.getEntitiesOfClass(ItemEntity.class, place.area()).forEach(item -> back.merge(item.getItem().getItem(), item.getItem().getCount(), Integer::sum));
                context.checkEqual(Map.of(Items.BIRCH_PLANKS, 1, Items.APPLE, 1, Items.DIAMOND, 5), back, "What comes back");
                place.returning();
                context.check(place.level.getBlockState(place.altar).is(Blocks.GOLD_BLOCK) && place.level.getBlockState(place.altar.above(2)).is(Blocks.GLOWSTONE),
                    "The altar is not back");
                context.checkEqual("given up", HEARD.get(HEARD.size() - 1), "What others hear in the end");
                place.level.getEntitiesOfClass(ItemEntity.class, place.area()).forEach(Entity::discard);
                place.set(1, 0, -5, Blocks.AIR);
                place.set(2, 0, -5, Blocks.AIR);
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            place.use(new ItemStack(Items.STICK), place.altar, side, Vec3.atCenterOf(place.altar).relative(side, 0.5));
        }
        context.checkEqual(Stage.NAMED, place.state().stage(), "Stage with the name");
        context.check(place.rite().isFighter(place.player), "Without blood whoever is there fights");
        place.call().discard();
        context.checkEqual(List.of(RiteRules.OFFER, RiteRules.NAME, "called"), HEARD.subList(HEARD.size() - 3, HEARD.size()), "What others hear");
        place.rite().end();
        place.returning();
        context.check(place.level.getBlockState(place.altar).is(Blocks.GOLD_BLOCK), "The altar should stay what it was");
    }

    /** Blocks that were taken before the game was updated are still known. */
    private static void olderBlocks(GameTestContext context) {
        CompoundTag stairs = new CompoundTag();
        CompoundTag properties = new CompoundTag();
        properties.putString("facing", "south");
        properties.putString("half", "top");
        stairs.putString("Name", "minecraft:oak_stairs");
        stairs.put("Properties", properties);
        context.checkEqual(Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.TOP),
            PlatformNbt.getBlockState(stairs, context.level()), "Stairs from an older world");
        BlockState now = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
        context.checkEqual(now, PlatformNbt.getBlockState(NbtUtils.writeBlockState(now), context.level()), "Stairs from this one");
    }

    /** The file of the mod is what everyone knows, and one that cannot work says why. */
    private static void wrongFiles(GameTestContext context) {
        RiteRules usual = RiteRules.of(context.level().getServer());
        context.checkEqual(RiteState.Needs.USUAL, usual.needs(), "Steps of the mod itself");
        Map<String, String> wrong = new HashMap<>();
        wrong.put(OTHER.replace("minecraft:apple", "minecraft:aple"), "minecraft:aple");
        wrong.put(OTHER.replace("gold_block", "gold_blok"), "gold_blok");
        wrong.put(OTHER.replace(OTHER_STEP, "nobody:knows"), "nobody:knows");
        wrong.put(OTHER.replace("\"count\": 5", "\"count\": 0"), "count");
        wrong.put(OTHER.replace("\"blocks\": 2", "\"blocks\": 999"), "blocks");
        wrong.put(OTHER.replace("{\"type\": \"name\", \"tool\": \"minecraft:stick\"}", "{\"type\": \"clear\"}"), "last step");
        wrong.put(OTHER.replace("\"type\": \"offer\"", "\"type\": \"gems\", \"items\": [\"minecraft:stick\"]"), "more than one");
        wrong.put("[]", "ritual");
        wrong.forEach((file, reason) -> {
            try {
                RiteRules.usable(JsonParser.parseString(file));
            } catch (RuntimeException exception) {
                context.check(exception.getMessage().contains(reason), "It should speak of " + reason + ": " + exception.getMessage());
                return;
            }
            context.check(false, "It is taken in spite of " + reason);
        });
    }

    /** The ring hurts whoever has given their blood and does not jump, once, and nobody else. */
    private static void ring(Place place) {
        place.begin();
        place.prepare();
        ServerPlayer watcher = place.context.opponentAt(place.altar.offset(6, 0, 6));
        try {
            place.carve();
            place.stand(0, 0, 6);
            int hits = 0;
            for (int tick = 0; tick < RiteState.COMES * RiteState.BEAT; tick++) {
                float before = place.player.getHealth();
                PlatformEntities.allowNextHit(place.player);
                place.rite().tick();
                hits += place.player.getHealth() < before ? 1 : 0;
            }
            place.context.checkEqual(1, hits, "How often the ring has struck");
            place.context.checkEqual(watcher.getMaxHealth(), watcher.getHealth(), "Health of someone who only watches");
        } finally {
            place.context.removePlayer(watcher);
        }
    }

    /** It is made of what was built, fights nobody but those who gave their blood, and when it is defeated all comes back but what was given for it. */
    private static void won(Place place) {
        Map<BlockPos, BlockState> before = place.blocks();
        place.begin();
        place.prepare();
        place.carve();
        place.context.check(place.level.getBlockState(place.altar).isAir() && place.level.getBlockState(place.altar.offset(0, 0, -5)).isAir(), "It does not take what was built");
        BossEntity boss = place.call();
        boss.tick();
        place.context.checkEqual(Move.RISE, boss.plan().move(), "First move");
        place.context.checkEqual(Vec3.atBottomCenterOf(place.altar), boss.middle(), "Middle of the arena");
        while (boss.plan().move() == Move.RISE) {
            boss.tick();
        }
        ServerPlayer watcher = place.context.opponentAt(place.altar.offset(6, 0, 6));
        try {
            place.context.check(!hurts(boss, watcher), "Someone who only watches can hurt it");
            place.context.check(hurts(boss, place.player), "Nobody can hurt it");
        } finally {
            place.context.removePlayer(watcher);
        }
        for (int tick = 0; tick < 20000 && !boss.isDeadOrDying(); tick++) {
            boss.tick();
            hurts(boss, place.player);
            if (boss.plan().move() == Move.SCATTER) {
                List<BossForms.Cell> work = boss.plan().start().work();
                place.context.checkEqual(10, work.size(), "Blocks of what was built");
                place.context.checkEqual(9L, work.stream().filter(cell -> Block.stateById(cell.kind()).is(Blocks.BRICKS)).count(), "Bricks among them");
            }
        }
        place.rite().tick();
        place.context.checkEqual(Stage.RETURNING, place.state().stage(), "Stage after the fight");
        place.returning();
        place.context.checkEqual(Set.of(EquipmentItems.OUTSIDE_RIFT.get(), Imprint.ITEM.get()), Set.copyOf(place.items()), "Reward");
        place.context.checkEqual(2, place.items().size(), "Number of rewards");
        place.imprint();
        Map<BlockPos, BlockState> others = new HashMap<>(place.spent());
        for (int x = -2; x <= 2; x++) {
            others.put(place.altar.offset(x, 0, -5), Blocks.BRICKS.defaultBlockState());
            others.put(place.altar.offset(x, 1, -5), (x == 0 ? Blocks.GLASS : Blocks.BRICKS).defaultBlockState());
        }
        place.compare(before, others);
    }

    private static boolean hurts(BossEntity boss, ServerPlayer player) {
        PlatformEntities.allowNextHit(boss);
        float before = boss.getHealth();
        boss.hurt(player.level().damageSources().playerAttack(player), 10000F);
        return boss.getHealth() < before;
    }

    /** When nobody is left it goes, and blood and name are enough to call it again. */
    private static void lost(Place place) {
        place.begin();
        place.prepare();
        place.carve();
        BossEntity boss = place.call();
        boss.tick();
        place.stand(0, 0, 200);
        place.rite().tick();
        place.context.check(!boss.isRemoved(), "It does not wait for anybody");
        // The clock of the world does not go on within the test, so the boss is what is missing.
        boss.discard();
        for (int tick = 0; tick < 105; tick++) {
            place.rite().tick();
        }
        place.stand(0, 0, 3);
        place.context.checkEqual(Stage.PREPARING, place.state().stage(), "Stage after a lost fight");
        place.context.check(place.level.getBlockState(place.altar).is(Rites.ALTAR.get()), "The altar is not back");
        place.context.check(place.level.getBlockState(place.altar.offset(0, 1, -5)).is(Blocks.GLASS), "What was built is not back");
        place.context.check(place.level.getBlockState(place.altar.offset(5, 0, 9)).isAir(), "The hills are back");
        place.context.check(!place.rite().isFighter(place.player), "The blood still counts");
        for (int tick = 0; tick < 10; tick++) {
            place.rite().tick();
        }
        place.bleed();
        place.carve();
        place.call();
        place.rite().end();
        BossEntity orphan = place.level.getEntitiesOfClass(BossEntity.class, place.area()).get(0);
        orphan.tick();
        place.context.check(orphan.isRemoved(), "It stays without the ritual");
        place.context.checkEqual(List.of(), place.items(), "Items that are back after the name was written");
    }

    private static void oneAtATime(Place place) {
        place.begin();
        BlockPos other = place.altar.offset(12, 0, 0);
        place.set(12, 0, 0, Blocks.CRYING_OBSIDIAN);
        place.set(12, 1, 0, WorldBlocks.DUST_SOURCE.get());
        Rites.of(place.level).begin(other, place.player);
        place.context.check(Rites.of(place.level).at(other) == null, "Two rituals take each other's ground");
    }
}
