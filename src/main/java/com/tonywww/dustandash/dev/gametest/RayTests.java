package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.reactor.item.ItemNeutrons;
import com.tonywww.dustandash.content.reactor.radiation.Radioactivity;
import com.tonywww.dustandash.content.reactor.ray.DeathRay;
import com.tonywww.dustandash.content.reactor.ray.DeathRayEntity;
import com.tonywww.dustandash.content.reactor.ray.GunPlugin;
import com.tonywww.dustandash.content.reactor.ray.NeutronRay;
import com.tonywww.dustandash.content.reactor.ray.NeutronRayEntity;
import com.tonywww.dustandash.content.reactor.ray.NeutronRayGun;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The death ray, the ray gun with its plugins, and what they leave behind. All rays go straight up, where no other test is. */
final class RayTests {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int CAPACITY = 128_000;
    private static final int COST = 1280;

    private RayTests() {
    }

    static void register() {
        PlatformGameTests.register("ray/way", 20, RayTests::way);
        PlatformGameTests.register("ray/seeking", 20, RayTests::seeking);
        PlatformGameTests.register("ray/strike", 20, RayTests::strike);
        PlatformGameTests.register("ray/death_ray", 60, RayTests::deathRay);
        PlatformGameTests.register("ray/sent", 20, RayTests::sent);
        PlatformGameTests.register("ray/gun", 80, RayTests::gun);
        PlatformGameTests.register("ray/decay", 20, RayTests::decay);
        PlatformGameTests.register("ray/plugins", 20, RayTests::plugins);
        PlatformGameTests.register("ray/items", 20, RayTests::items);
        PlatformGameTests.register("ray/radioactivity", 60, RayTests::radioactivity);
    }

    private static Vec3 start(GameTestContext context) {
        return Vec3.atCenterOf(context.center());
    }

    private static NeutronRayGun gun() {
        return (NeutronRayGun) ReactorItems.NEUTRON_RAY_GUN.get();
    }

    private static ItemStack gun(GameTestContext context, int neutrons, GunPlugin.Kind... plugins) {
        ItemStack stack = new ItemStack(gun());
        for (GunPlugin.Kind plugin : plugins) {
            stack = with(context, stack, plugin);
        }
        gun().setNeutrons(stack, neutrons, context.level().getGameTime());
        return stack;
    }

    /** The gun after a plugin was put on it. */
    private static ItemStack with(GameTestContext context, ItemStack stack, GunPlugin.Kind plugin) {
        Slot slot = slot(context, 0, stack);
        ItemStack carried = new ItemStack(ReactorItems.plugin(plugin));
        gun().overrideOtherStackedOnMe(slot.getItem(), carried, slot, ClickAction.SECONDARY, context.fakePlayer(), new Cursor());
        return slot.getItem();
    }

    /** A slot of an inventory with {@code stack} in it. */
    private static Slot slot(GameTestContext context, int index, ItemStack stack) {
        Slot slot = context.fakePlayer().inventoryMenu.getSlot(InventoryMenu.USE_ROW_SLOT_START + index);
        slot.set(stack);
        return slot;
    }

    /** What lies on the cursor. */
    private static final class Cursor implements SlotAccess {
        private ItemStack stack = ItemStack.EMPTY;

        @Override
        public ItemStack get() {
            return stack;
        }

        @Override
        public boolean set(ItemStack put) {
            stack = put;
            return true;
        }
    }

    /** Someone who holds {@code stack} and looks up. */
    private static ServerPlayer shooter(GameTestContext context, ItemStack stack) {
        ServerPlayer player = context.opponentAt(context.center().below(3));
        player.setXRot(-90);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static String lost(LivingEntity target) {
        return String.format(Locale.ROOT, "%.2f", target.getMaxHealth() - target.getHealth());
    }

    /** Stone, metal and glass do not stop neutrons, the first water does. */
    private static void way(GameTestContext context) {
        BlockPos pos = context.center().above(2);
        for (Block block : List.of(Blocks.AIR, Blocks.STONE, Blocks.IRON_BLOCK, Blocks.OBSIDIAN, Blocks.GLASS)) {
            context.level().setBlockAndUpdate(pos, block.defaultBlockState());
            context.checkEqual(List.of(start(context), start(context).add(0, 32, 0)), NeutronRay.straight(context.level(), start(context), UP, 32), "Through " + block);
        }
        for (Block block : List.of(Blocks.WATER, Blocks.ICE)) {
            context.level().setBlockAndUpdate(pos, block.defaultBlockState());
            List<Vec3> way = NeutronRay.straight(context.level(), start(context), UP, 32);
            context.checkEqual("1.5", String.format(Locale.ROOT, "%.1f", way.get(1).y() - way.get(0).y()), "Blocks to " + block);
        }
        List<Vec3> inside = NeutronRay.straight(context.level(), Vec3.atCenterOf(pos), UP, 32);
        context.checkEqual(inside.get(0), inside.get(1), "Out of water");
    }

    /** With a steering crystal the ray turns to monsters it would miss, but not to other creatures and not around by itself. */
    private static void seeking(GameTestContext context) {
        LivingEntity monster = context.creature("husk", context.center().above(6).east(3));
        LivingEntity second = context.creature("husk", context.center().above(16).east(3));
        LivingEntity pig = context.creature("pig", context.center().above(3).west(1));
        LivingEntity behind = context.creature("husk", context.center().below(3).east(2));
        List<Vec3> straight = NeutronRay.straight(context.level(), start(context), UP, 32);
        context.checkEqual(0, NeutronRay.hits(context.level(), straight, LivingEntity.class, entity -> true).size(), "Creatures in a straight ray");
        List<Vec3> way = NeutronRay.seeking(context.level(), start(context), UP, 32, null);
        List<LivingEntity> hits = NeutronRay.hits(context.level(), way, LivingEntity.class, entity -> true).stream().map(NeutronRay.Hit::entity).toList();
        context.checkEqual(List.of(monster, second), hits, "Creatures in a ray that turns, beside " + pig + " and " + behind);
        context.level().setBlockAndUpdate(context.center().above(2), Blocks.WATER.defaultBlockState());
        way = NeutronRay.seeking(context.level(), start(context), UP, 32, null);
        context.checkEqual(0, NeutronRay.hits(context.level(), way, LivingEntity.class, entity -> true).size(), "Creatures behind water");
        for (LivingEntity creature : List.of(monster, second, pig, behind)) {
            creature.discard();
        }
    }

    /** One strike of the gun: 5 points and 2.5 % of the health, a quarter less behind every target, half of it for bones and iron. */
    private static void strike(GameTestContext context) {
        BlockPos pos = context.center();
        context.level().setBlockAndUpdate(pos.above(4), Blocks.STONE.defaultBlockState());
        List<LivingEntity> targets = List.of(context.creature("husk", pos), context.creature("skeleton", pos.above(5)), context.creature("husk", pos.above(8)));
        ServerPlayer player = shooter(context, gun(context, CAPACITY));
        try {
            NeutronRayGun.shoot(context.level(), player, player.getMainHandItem());
            context.checkEqual("[5.50, 2.06, 3.09]", targets.stream().map(RayTests::lost).toList().toString(), "Health lost in one strike");
            context.checkEqual(player.getMaxHealth(), player.getHealth(), "Health of the shooter");
            context.checkEqual(CAPACITY - COST, gun().neutrons(player.getMainHandItem(), context.level().getGameTime()), "Neutrons left");
        } finally {
            context.removePlayer(player);
            targets.forEach(LivingEntity::discard);
        }
    }

    /** It takes neutrons at the back while it has a redstone signal, and hurts the more the more it gets. */
    private static void deathRay(GameTestContext context) {
        BlockPos pos = context.center();
        DeathRayEntity ray = MachineTests.place(context, pos, ReactorBlocks.DEATH_RAY, DeathRayEntity.class);
        context.level().setBlockAndUpdate(pos, ReactorBlocks.DEATH_RAY.get().defaultBlockState().setValue(DeathRay.FACING, Direction.UP));
        context.check(ray.isOpenTo(Direction.UP), "Closed to neutrons that fly up");
        context.check(!ray.isOpenTo(Direction.DOWN) && !ray.isOpenTo(Direction.NORTH), "Open at the front or a side");
        MachineTests.tick(ray, 1);
        context.checkEqual(0, ray.receiveNeutrons(Direction.UP, 5000, true), "Neutrons without a signal");

        context.level().setBlockAndUpdate(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        for (int[] example : new int[][]{{64, 110}, {128, 220}, {1280, 2200}, {5000, 2200}}) {
            LivingEntity golem = context.creature("husk", pos.above(3));
            golem.setHealth(20);
            int taken = 0;
            for (int tick = 0; tick < 2 * DeathRayEntity.INTERVAL && golem.getHealth() == 20; tick++) {
                MachineTests.tick(ray, 1);
                taken = ray.receiveNeutrons(Direction.UP, example[0], true);
            }
            // The first strike may have gathered fewer ticks: only a full one is looked at.
            golem.setHealth(20);
            for (int tick = 0; tick < DeathRayEntity.INTERVAL; tick++) {
                ray.receiveNeutrons(Direction.UP, tick == 0 ? 0 : example[0], true);
                MachineTests.tick(ray, 1);
            }
            context.checkEqual(Math.min(DeathRayEntity.MOST, example[0]), taken, "Neutrons in a tick");
            context.checkEqual(String.format(Locale.ROOT, "%.2f", Math.min(2000, example[1]) / 100.0), lost(golem), "Health lost with " + example[0]);
            golem.discard();
        }
        context.check(context.level().getBlockState(pos).getValue(DeathRay.LIT), "It is not lit");
        context.checkEqual(1, rays(context, pos).size(), "Rays to be seen");
        context.level().removeBlock(pos.north(), false);
        MachineTests.tick(ray, 2 * DeathRayEntity.INTERVAL);
        context.check(!context.level().getBlockState(pos).getValue(DeathRay.LIT), "It is still lit without a signal");
        rays(context, pos).forEach(NeutronRayEntity::tick);
        context.checkEqual(0, rays(context, pos).size(), "Rays to be seen without a signal");
    }

    /** A death ray has nothing to tell the players who see it, and they take that without an error. */
    private static void sent(GameTestContext context) {
        BlockPos pos = context.center();
        DeathRayEntity ray = MachineTests.place(context, pos, ReactorBlocks.DEATH_RAY, DeathRayEntity.class);
        context.send(ray, new DeathRayEntity(pos, ray.getBlockState()));
    }

    private static List<NeutronRayEntity> rays(GameTestContext context, BlockPos pos) {
        return context.level().getEntitiesOfClass(NeutronRayEntity.class, new AABB(pos).inflate(3), ray -> ray.isAlive());
    }

    /** As long as the key is held there is a strike every half second. It ends with the neutrons, and nobody is faster by letting go. */
    private static void gun(GameTestContext context) {
        ServerPlayer player = shooter(context, gun(context, 3 * COST));
        LivingEntity target = context.creature("iron_golem", context.center().above());
        try {
            context.checkEqual("true 3", hold(context, player, 30), "Uses the gun, strikes in 30 ticks");
            context.checkEqual(1, rays(context, player.blockPosition()).size(), "Rays to be seen");
            hold(context, player, NeutronRayGun.INTERVAL);
            context.check(!player.isUsingItem(), "It shoots without neutrons");
            context.check(PlatformPlayers.isOnCooldown(player, gun()), "It can be used again at once");
            context.check(target.getHealth() < target.getMaxHealth(), "The target is not hurt");
            player.setItemInHand(InteractionHand.MAIN_HAND, gun(context, COST - 1));
            for (int tick = 0; tick < 2 * NeutronRayGun.INTERVAL; tick++) {
                player.getCooldowns().tick();
            }
            context.checkEqual("false 0", hold(context, player, 20), "With too few neutrons");
            context.checkEqual(COST / 2, NeutronRayGun.cost(gun(context, 0, GunPlugin.Kind.COLLIMATOR)), "Neutrons of a strike with a collimator");
        } finally {
            context.removePlayer(player);
            target.discard();
        }
    }

    /** Holds the use key for some ticks. Returns whether the gun is in use afterwards, and how many strikes there were. */
    private static String hold(GameTestContext context, ServerPlayer player, int ticks) {
        int before = gun().neutrons(player.getMainHandItem(), context.level().getGameTime());
        player.getMainHandItem().use(context.level(), player, InteractionHand.MAIN_HAND);
        for (int tick = 0; tick < ticks; tick++) {
            player.doTick();
        }
        return player.isUsingItem() + " " + (before - gun().neutrons(player.getMainHandItem(), context.level().getGameTime())) / COST;
    }

    /** Half of the neutrons are gone after ten minutes, with a light cell after a hundred, with a formless one never. */
    private static void decay(GameTestContext context) {
        long now = context.level().getGameTime();
        List<Integer> left = new ArrayList<>();
        for (ItemStack stack : List.of(gun(context, CAPACITY), gun(context, CAPACITY, GunPlugin.Kind.LIGHT_CELL), gun(context, CAPACITY, GunPlugin.Kind.VOID_CELL))) {
            left.add(gun().neutrons(stack, now + 12_000));
            left.add(gun().neutrons(stack, now + 120_000));
        }
        context.checkEqual(List.of(64_000, 125, 119_428, 64_000, 128_000, 128_000), left, "Neutrons after ten and a hundred minutes");
        context.checkEqual(CAPACITY, gun().neutrons(gun(context, 1_000_000), now), "Neutrons in a gun that is overfilled");
    }

    /** Plugins go in and out with a right click, whichever of the two lies on the cursor. */
    private static void plugins(GameTestContext context) {
        ServerPlayer player = context.fakePlayer();
        ItemStack stack = with(context, gun(context, CAPACITY, GunPlugin.Kind.LIGHT_CELL), GunPlugin.Kind.VOID_CELL);
        context.checkEqual(List.of(GunPlugin.Kind.LIGHT_CELL), NeutronRayGun.plugins(stack), "Two cells");
        stack = with(context, with(context, stack, GunPlugin.Kind.AMPLIFIER), GunPlugin.Kind.COLLIMATOR);
        context.checkEqual(List.of(GunPlugin.Kind.LIGHT_CELL, GunPlugin.Kind.AMPLIFIER), NeutronRayGun.plugins(stack), "Three plugins");
        context.checkEqual(CAPACITY, gun().neutrons(stack, context.level().getGameTime()), "Neutrons after plugins were put in");

        // The gun in the slot, nothing on the cursor.
        Slot slot = slot(context, 0, stack);
        Cursor cursor = new Cursor();
        context.check(!gun().overrideOtherStackedOnMe(slot.getItem(), ItemStack.EMPTY, slot, ClickAction.PRIMARY, player, cursor), "A left click takes a plugin out");
        context.check(gun().overrideOtherStackedOnMe(slot.getItem(), ItemStack.EMPTY, slot, ClickAction.SECONDARY, player, cursor), "A right click does nothing");
        context.check(cursor.get().is(ReactorItems.ACTIVATION_AMPLIFIER.get()), "Taken out: " + cursor.get());

        // The gun on the cursor.
        ItemStack carried = slot.getItem();
        Slot empty = slot(context, 1, ItemStack.EMPTY);
        context.check(gun().overrideStackedOnOther(carried, empty, ClickAction.SECONDARY, player), "A right click on an empty slot does nothing");
        context.check(empty.getItem().is(ReactorItems.LIGHT_CELL.get()), "Put down: " + empty.getItem());
        context.checkEqual(List.of(), NeutronRayGun.plugins(carried), "Plugins in the empty gun");
        context.check(gun().overrideStackedOnOther(carried, empty, ClickAction.SECONDARY, player), "A right click on a plugin does nothing");
        context.check(empty.getItem().isEmpty(), "The plugin is still there");
        context.checkEqual(List.of(GunPlugin.Kind.LIGHT_CELL), NeutronRayGun.plugins(carried), "Plugins after it was picked up");
        context.check(!gun().overrideStackedOnOther(carried, slot(context, 2, new ItemStack(Items.DIRT)), ClickAction.SECONDARY, player), "The gun does something to dirt");
    }

    /** What lies on the ground absorbs a twentieth of the neutrons, keeps them, and changes when it has enough. */
    private static void items(GameTestContext context) {
        BlockPos pos = context.center();
        ItemEntity iron = item(context, pos, Items.IRON_INGOT);
        ItemEntity dirt = item(context, pos.above(), Items.DIRT);
        ServerPlayer player = shooter(context, gun(context, CAPACITY));
        try {
            for (int strike = 0; strike < 7; strike++) {
                NeutronRayGun.shoot(context.level(), player, player.getMainHandItem());
            }
            context.checkEqual(7 * COST / 20, ItemNeutrons.get(iron.getItem()), "Neutrons in the iron");
            NeutronRayGun.shoot(context.level(), player, player.getMainHandItem());
            context.check(!iron.isAlive(), "The iron is still there");
            List<String> found = context.level().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2), ItemEntity::isAlive).stream()
                .map(entity -> entity.getItem().getCount() + " " + entity.getItem().getItem().toString().replaceAll(".*:", "")).sorted().toList();
            context.checkEqual(List.of("1 dirt", "1 electron", "1 nickel_ingot"), found, "Items on the ground");
            context.check(dirt.isAlive(), "The dirt is gone");
        } finally {
            context.removePlayer(player);
        }
    }

    private static ItemEntity item(GameTestContext context, BlockPos pos, Item item) {
        ItemEntity entity = new ItemEntity(context.level(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(item), 0, 0, 0);
        entity.setNoGravity(true);
        context.check(context.level().addFreshEntity(entity), "Not added: " + entity);
        return entity;
    }

    /** Creatures and blocks in the ray are radioactive for ten seconds a strike: it hurts, and healing works by half. Plugins change it. */
    private static void radioactivity(GameTestContext context) {
        BlockPos stone = context.center().above(2);
        context.level().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        List<Integer> ticks = new ArrayList<>();
        List<Long> blocks = new ArrayList<>();
        for (GunPlugin.Kind[] plugins : new GunPlugin.Kind[][]{{GunPlugin.Kind.FILTER}, {}, {GunPlugin.Kind.AMPLIFIER}}) {
            LivingEntity target = context.creature("husk", context.center());
            ServerPlayer player = shooter(context, gun(context, CAPACITY, plugins));
            NeutronRayGun.shoot(context.level(), player, player.getMainHandItem());
            context.removePlayer(player);
            ticks.add(Radioactivity.EFFECT.get().left(target));
            blocks.add(Radioactivity.left(context.level(), stone));
            target.discard();
        }
        context.checkEqual(List.of(0, 200, 800), ticks, "Ticks of radioactivity with a filter, without plugins and with an amplifier");
        context.checkEqual(List.of(0L, 200L, 1000L), blocks, "The same for a block, which was hit three times");

        LivingEntity victim = context.creature("husk", stone.above());
        victim.setHealth(10);
        victim.heal(4);
        context.checkEqual(14F, victim.getHealth(), "Health after healing");
        context.later(25, () -> {
            context.check(Radioactivity.EFFECT.get().left(victim) > 0, "Beside the block nobody becomes radioactive");
            victim.setHealth(10);
            victim.heal(4);
            context.checkEqual(12F, victim.getHealth(), "Health after healing somebody who is radioactive");
            victim.discard();
            context.level().removeBlock(stone, false);
        });
    }
}
