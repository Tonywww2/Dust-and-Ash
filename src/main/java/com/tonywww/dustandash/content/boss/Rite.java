package com.tonywww.dustandash.content.boss;

import com.google.gson.JsonParser;
import com.tonywww.dustandash.api.RiteApi;
import com.tonywww.dustandash.content.boss.Imprint.Piece;
import com.tonywww.dustandash.content.boss.RitePacket.Part;
import com.tonywww.dustandash.content.boss.RitePacket.Shown;
import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossForms.Look;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.content.boss.rules.RiteState.Stage;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.data.PlatformLoot;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * One ritual in the world. How far it is and what may be done next is up to {@link RiteState}; this takes the blocks, the gems and
 * the blood, calls the boss, and brings everything back. Every block that is taken is written down first, see {@link Rites}.
 */
public final class Rite implements RiteApi.Ritual {
    /** The sides of the altar, by the numbers of {@link RiteState#carve}: at the first one x is 0 and z grows. */
    private static final List<Direction> SIDES = List.of(Direction.SOUTH, Direction.EAST, Direction.NORTH, Direction.WEST);
    private static final String SIGN = "message.dustandash.rite.sign";
    private static final String OFFERED = "message.dustandash.rite.offered";
    private static final String MISSES = "message.dustandash.rite.misses";

    /** The loot table of what everyone gets who has given their blood, once the boss is gone. */
    public static final String REWARD = "gameplay/avatar_of_azathoth";

    /** Whoever is this close takes part, or watches. */
    private static final double SIGHT = 48;
    /** All of its chunks have to be there. */
    private static final int REACH = 17;
    /** How far next to a circle one may point. */
    private static final double BESIDE = 1.2;
    /** Of all blocks above a part of the line at most so many are shown on their way up. */
    private static final int MOST_SHOWN = 36;
    /** The same where there is nothing but grass. */
    private static final int MOST_GRASS = 12;
    /** The ritual ends if nobody is there for so many ticks. */
    private static final int PATIENCE = 600;
    /** So long the boss may be missing, and so long may nobody be left to fight it. */
    private static final int MISSING = 100;
    private static final int ALONE = 200;
    private static final int TICKS_PER_MINUTE = 1200;
    /** Light without shadows is given for so many ticks at a time; when less than 200 are left the game lets it flicker. */
    private static final int LIGHT_TICKS = 280;
    private static final int LIGHT_EVERY = 40;
    /** The clients count on their own, and are told every so many ticks. */
    private static final int TELL_EVERY = 100;
    /** It remembers so many stacks of what it was given. */
    private static final int GIVEN = 64;

    /** Why a block is not in its place. */
    private enum Kind {
        LIFTED,
        /** The same, and it is to be seen in the air. */
        SHOWN,
        /** There is dust now. */
        FILLED,
        WORK, ALTAR,
        /** The dust source, once it is used up. */
        SPENT
    }

    private record Taken(BlockPos pos, BlockState state, Kind kind) {
    }

    private final Rites rites;
    private final ServerLevel level;
    private final BlockPos altar;
    private final Vec3 middle;
    private final RiteRules rules;
    private final RiteState state;
    /** What comes back if the name is never written. */
    private final ItemStackHandler given = new ItemStackHandler(GIVEN);
    /** What other mods remember. */
    private CompoundTag data = new CompoundTag();
    private final List<Taken> taken = new ArrayList<>();
    /** Those who have given their blood. Nobody else fights. */
    private final Set<UUID> fighters = new LinkedHashSet<>();
    @Nullable
    private UUID boss;
    /** When someone was here last, by the clock of the world. */
    private long seen;
    private boolean lost;
    /** How often the world has to be saved until nothing can be missing any more; 0 while the ritual goes on. */
    private int savesLeft;

    // What is not saved
    @Nullable
    private RiteEntity display;
    private boolean changed = true;
    private int missing;
    private final Set<UUID> swept = new HashSet<>();
    private final Set<ServerPlayer> lit = new HashSet<>();
    /** The steps of which the listeners know that they are done. */
    private final Set<String> told = new HashSet<>();

    Rite(Rites rites, BlockPos altar, RiteRules rules, RiteState state) {
        this.rites = rites;
        this.level = rites.level();
        this.altar = altar.immutable();
        this.middle = Vec3.atBottomCenterOf(altar);
        this.rules = rules;
        this.state = state;
        this.seen = level.getGameTime();
        if (!BossConfig.FIGHT.usesWork.get()) {
            state.work(-1);
        }
    }

    // As other mods see it

    @Override
    public ServerLevel level() {
        return level;
    }

    @Override
    public BlockPos altar() {
        return altar;
    }

    @Override
    public Set<UUID> fighters() {
        return Collections.unmodifiableSet(fighters);
    }

    @Override
    public CompoundTag data() {
        return data;
    }

    @Override
    public void complete(String type) {
        for (int i = 0; i < rules.others().size(); i++) {
            if (rules.others().get(i).type().equals(type) && state.isOpen() && state.left(i) > 0) {
                state.leave(i, 0);
                changed();
            }
        }
    }

    /** The types of all steps that are done. */
    private List<String> done() {
        Map<String, Boolean> steps = new LinkedHashMap<>();
        steps.put(RiteRules.CLEAR, rules.clears() && state.isCleared());
        steps.put(RiteRules.BUILD, state.hasFrame() && state.isCleared() && state.isBuilt());
        steps.put(RiteRules.GEMS, !state.circles().isEmpty() && state.isSung());
        steps.put(RiteRules.CRYSTALS, !state.sides().isEmpty() && state.isPaired());
        steps.put(RiteRules.BLOOD, state.bled() > 0);
        for (int i = 0; i < rules.others().size(); i++) {
            steps.merge(rules.others().get(i).type(), state.left(i) == 0, Boolean::logicalAnd);
        }
        steps.put(RiteRules.NAME, state.signs() == RiteState.SIGNS);
        return steps.keySet().stream().filter(steps::get).toList();
    }

    /** Tells the listeners which steps are done now and were not before. */
    private void tellSteps() {
        List<String> done = done();
        told.retainAll(done);
        done.stream().filter(told::add).forEach(type -> RiteApi.tell(listener -> listener.stepDone(this, type)));
    }

    public RiteState state() {
        return state;
    }

    /** Whether everything is back. */
    public boolean isOver() {
        return savesLeft > 0;
    }

    /** The world was saved once more. */
    boolean mayBeForgotten() {
        return savesLeft > 0 && --savesLeft == 0;
    }

    // Time

    void tickIfLoaded() {
        if (!isOver() && level.hasChunksAt(altar.offset(-REACH, 0, -REACH), altar.offset(REACH, 0, REACH))) {
            tick();
        }
    }

    public void tick() {
        state.tick();
        appear();
        List<ServerPlayer> near = level.players().stream()
            .filter(player -> player.isAlive() && !player.isSpectator() && player.distanceToSqr(middle) < SIGHT * SIGHT).toList();
        switch (state.stage()) {
            case PREPARING -> prepare(near);
            case NAMED -> call(near);
            case FIGHTING -> watch(near);
            case RETURNING -> giveBack();
        }
        light(state.stage() == Stage.RETURNING ? List.of() : near);
        show();
    }

    private void prepare(List<ServerPlayer> near) {
        if (!stands() || isForsaken(near, lost ? BossConfig.FIGHT.minutesToTryAgain.get() * TICKS_PER_MINUTE : PATIENCE)) {
            end();
            return;
        }
        for (ServerPlayer player : near) {
            Vec3 at = player.position().subtract(middle);
            if (RiteState.isAtTheLine(at.x(), at.y(), at.z())) {
                int sector = RiteState.sector(at.x(), at.z());
                if (state.clear(sector)) {
                    clear(sector, player);
                    changed = true;
                }
            }
        }
        if (state.hasFrame() && state.isCleared()) {
            int work = work().size();
            if (work != state.work()) {
                state.work(work);
                changed = true;
            }
        }
        for (int i = 0; i < rules.others().size() && state.isOpen(); i++) {
            RiteApi.Step step = RiteApi.step(rules.others().get(i).type());
            if (step != null && state.left(i) > 0) {
                step.tick(this, rules.others().get(i).options());
            }
        }
        tellSteps();
    }

    /** Whether the altar is there. A little after the beginning everything it consists of becomes one block. */
    private boolean stands() {
        if (level.getBlockState(altar).is(Rites.ALTAR.get())) {
            return true;
        }
        if (rites.sourceAbove(altar, rules) != state.source() || taken.stream().anyMatch(block -> block.kind() == Kind.ALTAR)) {
            return false;
        }
        if (state.age() >= RiteState.JOINS) {
            List<Taken> blocks = new ArrayList<>();
            for (int y = 0; y <= state.source(); y++) {
                BlockState block = level.getBlockState(altar.above(y));
                if (!block.isAir() && !block.hasBlockEntity()) {
                    blocks.add(new Taken(altar.above(y), block, Kind.ALTAR));
                }
            }
            if (!take(blocks)) {
                return false;
            }
            raise();
        }
        return true;
    }

    private void raise() {
        PlatformLevels.swap(level, altar, Rites.ALTAR.get().defaultBlockState());
        changed = true;
    }

    private boolean isForsaken(List<ServerPlayer> near, int patience) {
        if (!near.isEmpty()) {
            seen = level.getGameTime();
        }
        return level.getGameTime() - seen > patience;
    }

    /** The beats after the name was written. The ring has to be jumped over, by those who have given their blood. */
    private void call(List<ServerPlayer> near) {
        double beat = (double) state.stageAge() / RiteState.BEAT;
        for (ServerPlayer player : near) {
            Vec3 at = player.position().subtract(middle);
            if (isFighter(player) && RiteState.isSwept(beat, at.x(), at.y(), at.z()) && swept.add(player.getUUID())) {
                BossBlows.sweep(display, player);
            }
        }
        if (beat >= RiteState.COMES) {
            BossEntity called = new BossEntity(BossEntities.AVATAR_OF_AZATHOTH.get(), level);
            called.setPos(middle);
            called.call(altar);
            level.addFreshEntity(called);
            boss = called.getUUID();
            state.enter(Stage.FIGHTING);
            changed();
            RiteApi.tell(listener -> listener.called(this, called));
        }
    }

    private void watch(List<ServerPlayer> near) {
        BossEntity called = boss != null && level.getEntity(boss) instanceof BossEntity entity ? entity : null;
        if (called != null && called.isDeadOrDying()) {
            win();
            return;
        }
        missing = called == null ? missing + 1 : 0;
        if (missing > MISSING || isForsaken(near.stream().filter(this::isFighter).toList(), ALONE)) {
            if (called != null) {
                called.discard();
            }
            lose();
        }
    }

    // The steps

    /**
     * Lifts what stands on the ground next to a part of the line and fills what is too low. Containers and machines stay, and so does what the
     * player may not break.
     */
    private void clear(int sector, ServerPlayer player) {
        List<Taken> blocks = new ArrayList<>();
        List<Integer> visible = new ArrayList<>();
        List<Integer> grass = new ArrayList<>();
        int reach = (int) RiteState.CLEARED;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (Math.hypot(x, z) > RiteState.CLEARED || RiteState.sector(x, z) != sector || !PlatformPlayers.mayBreakAt(player, altar.offset(x, 0, z))) {
                    continue;
                }
                for (int y = -1; y < RiteState.CEILING; y++) {
                    BlockPos pos = altar.offset(x, y, z);
                    BlockState block = level.getBlockState(pos);
                    boolean isAltar = x == 0 && z == 0 && y <= state.source();
                    if (isAltar || block.hasBlockEntity() || block.getDestroySpeed(level, pos) < 0) {
                        continue;
                    }
                    if (y < 0 && !block.isFaceSturdy(level, pos, Direction.UP)) {
                        blocks.add(new Taken(pos, block, Kind.FILLED));
                    } else if (y >= 0 && !block.isAir()) {
                        if (canBeShown(block) && Direction.stream().anyMatch(side -> level.getBlockState(pos.relative(side)).isAir())) {
                            (block.canBeReplaced() ? grass : visible).add(blocks.size());
                        }
                        blocks.add(new Taken(pos, block, Kind.LIFTED));
                    }
                }
            }
        }
        int most = MOST_SHOWN;
        if (visible.isEmpty()) {
            visible = grass;
            most = MOST_GRASS;
        }
        double step = Math.max(1, (double) visible.size() / most);
        for (double i = 0; i < visible.size(); i += step) {
            blocks.set(visible.get((int) i), new Taken(blocks.get(visible.get((int) i)).pos(), blocks.get(visible.get((int) i)).state(), Kind.SHOWN));
        }
        take(blocks);
    }

    private static boolean canBeShown(BlockState block) {
        return block.getRenderShape() == RenderShape.MODEL && block.getFluidState().isEmpty();
    }

    /** What someone has built in the white frame. */
    private List<Taken> work() {
        List<Taken> blocks = new ArrayList<>();
        int reach = RiteState.FRAME_REACH;
        for (int y = 0; y < RiteState.FRAME_HEIGHT; y++) {
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    BlockPos pos = altar.offset(x + (int) BossMoves.REFUGE.x(), y, z + (int) BossMoves.REFUGE.z());
                    BlockState block = level.getBlockState(pos);
                    if (canBeShown(block) && !block.isAir() && !block.hasBlockEntity()) {
                        blocks.add(new Taken(pos, block, Kind.WORK));
                    }
                }
            }
        }
        return blocks;
    }

    /** @return whether the player has done something for the ritual */
    boolean use(ServerPlayer player, ItemStack stack, BlockHitResult hit) {
        if (state.stage() != Stage.PREPARING || stack.isEmpty()) {
            return false;
        }
        boolean isAltar = hit.getBlockPos().equals(altar);
        if (isAltar && RiteRules.is(stack, rules.tool()) && (isFighter(player) || !state.needsBlood()) && carve(player, SIDES.indexOf(hit.getDirection()))
            || useOther(player, stack, hit, isAltar)) {
            return true;
        }
        Vec3 at = hit.getLocation().subtract(middle);
        if (Math.abs(at.y()) > BESIDE) {
            return false;
        }
        int circle = closest(state.circles(), at);
        int side = closest(state.sides(), at);
        boolean put = circle >= 0 && IntStream.range(0, rules.gems().size()).anyMatch(gem -> RiteRules.is(stack, rules.gems().get(gem)) && state.putGem(circle, gem + 1))
            || side >= 0 && IntStream.range(0, rules.crystals().size()).anyMatch(crystal -> RiteRules.is(stack, rules.crystals().get(crystal)) && state.putCrystal(side, crystal + 1));
        if (put) {
            give(player, stack, 1);
            changed();
        }
        return put;
    }

    /** What the altar takes, and the steps of other mods. */
    private boolean useOther(ServerPlayer player, ItemStack stack, BlockHitResult hit, boolean isAltar) {
        for (int i = 0; i < rules.others().size() && state.isOpen(); i++) {
            RiteRules.Other other = rules.others().get(i);
            if (state.left(i) == 0) {
                continue;
            }
            RiteApi.Step step = RiteApi.step(other.type());
            if (step != null) {
                if (step.use(this, other.options(), player, stack, hit)) {
                    return true;
                }
            } else if (isAltar && RiteRules.is(stack, other.item())) {
                Component name = stack.getHoverName();
                int left = state.left(i) - give(player, stack, state.left(i));
                state.leave(i, left);
                PlatformPlayers.showOverlayMessage(player, left == 0 ? Component.translatable(OFFERED) : Component.translatable(MISSES, left, name));
                changed();
                return true;
            }
        }
        return false;
    }

    /** Takes up to {@code most} of a stack and remembers it. @return how many */
    private int give(ServerPlayer player, ItemStack stack, int most) {
        int count = Math.min(most, stack.getCount());
        ItemStack rest = stack.copy();
        rest.setCount(count);
        if (!player.getAbilities().instabuild) {
            stack.shrink(count);
        }
        for (int slot = 0; slot < GIVEN && !rest.isEmpty(); slot++) {
            rest = given.insertItem(slot, rest, false);
        }
        return count;
    }

    /** The circle at which someone points, or -1. */
    private static int closest(List<Spot> circles, Vec3 at) {
        for (int i = 0; i < circles.size(); i++) {
            if (Math.max(Math.abs(circles.get(i).x() - at.x()), Math.abs(circles.get(i).z() - at.z())) <= BESIDE) {
                return i;
            }
        }
        return -1;
    }

    private boolean carve(ServerPlayer player, int side) {
        int sign = side < 0 ? 0 : state.carve(side);
        if (sign == 0) {
            return false;
        }
        PlatformPlayers.showOverlayMessage(player, Component.translatable(SIGN + sign));
        if (sign == RiteState.SIGNS) {
            name();
        }
        changed();
        return true;
    }

    void bleed(ServerPlayer player) {
        Vec3 at = player.position().subtract(middle);
        if (!isFighter(player) && Math.hypot(at.x(), at.z()) <= BossMoves.ARENA && state.bleed(at.x(), at.y() + 1.1, at.z())) {
            fighters.add(player.getUUID());
            changed();
        }
    }

    /** The name is written: it takes what was built, and the altar. */
    private void name() {
        if (state.hasFrame()) {
            take(work());
        }
        if (!state.needsBlood()) {
            level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && player.distanceToSqr(middle) < RiteState.CLEARED * RiteState.CLEARED)
                .forEach(player -> fighters.add(player.getUUID()));
        }
        PlatformLevels.swap(level, altar, Blocks.AIR.defaultBlockState());
        swept.clear();
        state.enter(Stage.NAMED);
        tellSteps();
    }

    // The fight, as the boss sees it

    public boolean isFighter(ServerPlayer player) {
        return fighters.contains(player.getUUID());
    }

    /** What was built for it; empty if nobody had to. */
    List<Cell> cells() {
        return taken.stream().filter(block -> block.kind() == Kind.WORK).map(block -> new Cell(block.pos().getX() - altar.getX() - BossMoves.REFUGE.x(),
            block.pos().getY() - altar.getY() + 0.5, block.pos().getZ() - altar.getZ() - BossMoves.REFUGE.z(), 0, 1, 0, Look.OWN,
            Block.getId(block.state()))).toList();
    }

    // The end

    private void win() {
        state.win();
        spend();
        changed();
        RiteApi.tell(listener -> listener.ended(this, true));
    }

    /** What was built and the altar are back at once, and everything is ready to call it again. */
    private void lose() {
        List<Taken> back = taken.stream().filter(block -> block.kind() == Kind.WORK).toList();
        back.forEach(this::putBack);
        raise();
        makeRoom();
        taken.removeAll(back);
        fighters.clear();
        boss = null;
        missing = 0;
        lost = true;
        seen = level.getGameTime();
        state.fail();
        tellSteps();
        changed();
        RiteApi.tell(listener -> listener.lost(this));
    }

    /** Nobody goes on with it. What was given for it only comes back if the name was never written. */
    public void end() {
        if (lost || state.stage() != Stage.PREPARING) {
            spend();
        } else {
            for (int slot = 0; slot < GIVEN; slot++) {
                if (!given.getStackInSlot(slot).isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level, middle.x(), middle.y() + state.source() + 1.2, middle.z(), given.getStackInSlot(slot).copy()));
                }
            }
        }
        state.enter(Stage.RETURNING);
        changed();
        RiteApi.tell(listener -> listener.ended(this, false));
    }

    /** Everything that was given and the dust source are used up, and of the altar only a stone without tears is left. */
    private void spend() {
        taken.replaceAll(block -> block.pos().equals(altar) ? new Taken(altar, rules.after(block.state()), Kind.ALTAR)
            : block.pos().equals(altar.above(state.source())) ? new Taken(block.pos(), block.state(), Kind.SPENT) : block);
    }

    private void giveBack() {
        List<Taken> back = taken.stream().filter(block -> {
            BlockPos from = block.pos().subtract(altar);
            return block.kind() != Kind.SPENT && RiteState.back(from.getX(), from.getY(), from.getZ()) == state.stageAge();
        }).toList();
        if (!back.isEmpty()) {
            back.forEach(this::putBack);
            makeRoom();
        }
        if (state.stageAge() > RiteState.ALL_BACK) {
            if (state.isWon()) {
                reward();
            }
            savesLeft = 2;
            display.discard();
            rites.save();
        }
    }

    /** Everyone who has given their blood finds something of their own above the altar. Nobody else can take it, and it does not go away. */
    private void reward() {
        List<Piece> shape = taken.stream().filter(block -> block.kind() == Kind.WORK).map(block -> {
            BlockPos from = block.pos().subtract(altar);
            return new Piece(from.getX(), from.getY(), from.getZ(), block.state());
        }).toList();
        int number = 0;
        for (UUID fighter : fighters) {
            double angle = 2 * Math.PI * number++ / fighters.size();
            double away = fighters.size() == 1 ? 0 : 1.1;
            for (ItemStack stack : PlatformLoot.roll(level, REWARD, 0F)) {
                Imprint.shape(stack, shape);
                ItemEntity item = new ItemEntity(level, middle.x() + Math.sin(angle) * away, middle.y() + 1.4, middle.z() + Math.cos(angle) * away, stack, 0, 0, 0);
                item.setTarget(fighter);
                item.setUnlimitedLifetime();
                item.setNoGravity(true);
                level.addFreshEntity(item);
            }
        }
    }

    // Blocks

    /** Takes blocks out of the world, once they are written down. @return whether they could be */
    private boolean take(List<Taken> blocks) {
        taken.addAll(blocks);
        if (!rites.save()) {
            taken.removeAll(blocks);
            return false;
        }
        BlockState dust = Rites.SETTLED_DUST.get().defaultBlockState();
        blocks.forEach(block -> PlatformLevels.swap(level, block.pos(), block.kind() == Kind.FILLED ? dust : Blocks.AIR.defaultBlockState()));
        return true;
    }

    /** What someone has put there since then drops. */
    private void putBack(Taken block) {
        BlockState now = level.getBlockState(block.pos());
        if (now == block.state()) {
            return;
        }
        if (!isFree(now)) {
            level.destroyBlock(block.pos(), true);
        }
        PlatformLevels.swap(level, block.pos(), block.state());
    }

    private static boolean isFree(BlockState block) {
        return block.canBeReplaced() || block.is(Rites.SETTLED_DUST.get()) || block.is(Rites.ALTAR.get());
    }

    /** Whoever is where a block is again gets on top of it. */
    private void makeRoom() {
        AABB arena = new AABB(altar).inflate(REACH, 0, REACH).expandTowards(0, RiteState.CEILING, 0);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, arena, entity -> !(entity instanceof BossEntity))) {
            Vec3 to = entity.position();
            while (!level.noCollision(entity, entity.getBoundingBox().move(to.subtract(entity.position()))) && to.y() < arena.maxY + 2) {
                to = new Vec3(to.x(), Math.floor(to.y()) + 1, to.z());
            }
            if (!to.equals(entity.position())) {
                if (entity instanceof ServerPlayer player) {
                    PlatformPlayers.move(player, to);
                } else {
                    entity.setPos(to);
                }
            }
        }
    }

    // What the players see

    /** Once light and dark are one, everything is equally bright. Whoever sees in the dark for some other reason keeps that. */
    private void light(List<ServerPlayer> near) {
        if (state.age() % LIGHT_EVERY != 0 && !near.isEmpty()) {
            return;
        }
        List<ServerPlayer> now = state.isShadowless() ? near : List.of();
        for (ServerPlayer player : now) {
            if (StatusEffect.NIGHT_VISION.left(player) <= LIGHT_TICKS) {
                player.addEffect(StatusEffect.NIGHT_VISION.of(LIGHT_TICKS, 0, true, false));
                lit.add(player);
            }
        }
        lit.removeIf(player -> {
            if (now.contains(player)) {
                return false;
            }
            if (StatusEffect.NIGHT_VISION.left(player) <= LIGHT_TICKS) {
                StatusEffect.NIGHT_VISION.remove(player);
            }
            return true;
        });
    }

    /** Something has happened that the disk and the clients have to know. */
    private void changed() {
        changed = true;
        rites.save();
    }

    private void appear() {
        if (display == null || display.isRemoved()) {
            display = new RiteEntity(BossEntities.RITE.get(), level);
            display.setPos(middle);
            level.addFreshEntity(display);
            changed = true;
        }
    }

    private void show() {
        if (!isOver() && (changed || state.age() % TELL_EVERY == 0)) {
            display.show(state, taken.stream().filter(block -> block.kind() == Kind.SHOWN || block.kind() == Kind.WORK || block.kind() == Kind.ALTAR)
                .map(this::shown).toList());
            changed = false;
        }
    }

    private Shown shown(Taken block) {
        BlockPos from = block.pos().subtract(altar);
        Part part = switch (block.kind()) {
            case WORK -> Part.WORK;
            case ALTAR -> Part.ALTAR;
            default -> Part.GROUND;
        };
        return new Shown(from.getX(), from.getY(), from.getZ(), Block.getId(block.state()), part);
    }

    // Saving

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Altar", new int[] {altar.getX(), altar.getY(), altar.getZ()});
        tag.putString("Rules", rules.json().toString());
        tag.putIntArray("State", state.numbers());
        tag.put("Given", given.serializeNBT());
        tag.put("Data", data);
        tag.putLong("Seen", seen);
        tag.putBoolean("Lost", lost);
        tag.putBoolean("Over", isOver());
        if (boss != null) {
            PlatformNbt.putUuid(tag, "Boss", boss);
        }
        ListTag names = new ListTag();
        fighters.forEach(fighter -> {
            CompoundTag name = new CompoundTag();
            PlatformNbt.putUuid(name, "Id", fighter);
            names.add(name);
        });
        tag.put("Fighters", names);
        // The kinds of blocks, and for each block that was taken: x, y, z, its kind and why it was taken.
        Map<BlockState, Integer> kinds = new LinkedHashMap<>();
        int[] blocks = taken.stream().flatMapToInt(block -> IntStream.of(block.pos().getX() - altar.getX(), block.pos().getY() - altar.getY(),
            block.pos().getZ() - altar.getZ(), kinds.computeIfAbsent(block.state(), key -> kinds.size()), block.kind().ordinal())).toArray();
        ListTag palette = new ListTag();
        kinds.keySet().forEach(kind -> palette.add(NbtUtils.writeBlockState(kind)));
        tag.put("Kinds", palette);
        tag.putIntArray("Blocks", blocks);
        return tag;
    }

    static Rite load(Rites rites, CompoundTag tag) {
        int[] at = PlatformNbt.getIntArray(tag, "Altar");
        RiteRules rules = RiteRules.of(rites.level().getServer());
        String own = PlatformNbt.getString(tag, "Rules");
        boolean known = rules != null;
        if (!own.isEmpty()) {
            try {
                rules = RiteRules.usable(JsonParser.parseString(own));
                known = true;
            } catch (RuntimeException wrong) {
                // An item or a mod is gone. Nobody can go on with it, but everything has to get back to its place.
                ModInfo.LOGGER.error("The ritual at {} cannot go on: {}", Arrays.toString(at), wrong.getMessage());
                known = false;
            }
        }
        Rite rite = new Rite(rites, new BlockPos(at[0], at[1], at[2]), rules, new RiteState(PlatformNbt.getIntArray(tag, "State")));
        rite.given.deserializeNBT(PlatformNbt.getCompound(tag, "Given"));
        rite.data = PlatformNbt.getCompound(tag, "Data");
        rite.seen = PlatformNbt.getLong(tag, "Seen");
        rite.lost = PlatformNbt.getBoolean(tag, "Lost");
        rite.boss = PlatformNbt.getUuid(tag, "Boss");
        ListTag names = PlatformNbt.getList(tag, "Fighters");
        for (int i = 0; i < names.size(); i++) {
            rite.fighters.add(PlatformNbt.getUuid(PlatformNbt.getCompound(names, i), "Id"));
        }
        ListTag palette = PlatformNbt.getList(tag, "Kinds");
        List<BlockState> kinds = new ArrayList<>();
        for (int i = 0; i < palette.size(); i++) {
            kinds.add(PlatformNbt.getBlockState(PlatformNbt.getCompound(palette, i), rites.level()));
        }
        int[] blocks = PlatformNbt.getIntArray(tag, "Blocks");
        for (int i = 0; i + 4 < blocks.length; i += 5) {
            rite.taken.add(new Taken(rite.altar.offset(blocks[i], blocks[i + 1], blocks[i + 2]), kinds.get(blocks[i + 3]), Kind.values()[blocks[i + 4]]));
        }
        // The game stopped before the world was on the disk: whatever is still missing comes back once more.
        if (PlatformNbt.getBoolean(tag, "Over") || !known) {
            rite.state.enter(Stage.RETURNING);
        } else {
            rite.told.addAll(rite.done());
        }
        return rite;
    }
}
