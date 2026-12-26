package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.content.boss.client.BossClient;
import com.tonywww.dustandash.content.boss.rules.BossAdaptation;
import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Lesson;
import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Setting;
import com.tonywww.dustandash.content.boss.rules.BossBody.Drift;
import com.tonywww.dustandash.content.boss.rules.BossFight;
import com.tonywww.dustandash.content.boss.rules.BossFight.Damage;
import com.tonywww.dustandash.content.boss.rules.BossFight.Fighter;
import com.tonywww.dustandash.content.boss.rules.BossForms;
import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossForms.Look;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Mound;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Pose;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.content.boss.rules.RiteState.Stage;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.PlatformMonster;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3d;
import org.joml.Quaterniond;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * An avatar of Azathoth. The server fights by the rules in {@link BossFight} and tells everyone who watches which move it makes,
 * see {@link BossMovePacket}; the client works out the same move and goes through it at its own pace. The arena stays where
 * the fight began.
 */
public final class BossEntity extends PlatformMonster {
    /** It fights whoever is at most this far from the middle of the arena, and waits when there is nobody. */
    private static final double SIGHT = 48;
    /** Its body is hit in at most this many boxes, each at first about as wide as this many blocks. */
    private static final int BOXES = 32;
    private static final double BOX_SIZE = 1.5;
    /** One can stand on so many of its blocks at a time; they are those around the player. */
    public static final int FIRM = 96;
    /** Whoever stands on it is this close to where the server thinks its body is. */
    private static final double RIDES = 1.5;
    /** The client only corrects itself when it is more than this many ticks ahead or behind, so nothing jerks. */
    private static final int TICKS_OFF = 2;
    static final String NOT_HERE = "message.dustandash.boss.not_in_this_dimension";
    /** What it is made of if nobody has built anything for it. */
    private static final List<Cell> HUT = hut();

    private final Set<ServerPlayer> watchers = new HashSet<>();
    /** The middle of the arena, on its ground and in the middle of a block; null until the fight begins or is seen. */
    @Nullable
    private Vec3 middle;

    // On the server
    /** Where the ritual is held that has called it; null if there was none. */
    @Nullable
    private BlockPos altar;
    /** Whether it has yet to come out of nothing. */
    private boolean rises;
    /** Null as long as nobody has come. */
    @Nullable
    private BossFight fight;
    private BossAdaptation adaptation = new BossAdaptation(BossConfig.FIGHT.adaptation(), Setting.DEFAULT);
    private final BossBlows blows = new BossBlows(this);
    /** Where a fight that was saved goes on. */
    private int firstPhase = 1;
    /** As many as it has the health for. */
    private int opponents = 1;
    @Nullable
    private UUID target;
    @Nullable
    private DamageSource lastBlow;

    private List<Block> body = List.of();

    // On the client
    @Nullable
    private Plan shownPlan;
    private int shownTick;

    public BossEntity(EntityType<? extends BossEntity> type, Level level) {
        super(type, level, BOXES, FIRM);
        this.noPhysics = true;
        if (!level.isClientSide()) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(BossConfig.FIGHT.health.get());
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BossConfig.FIGHT.attackDamage.get());
            setHealth(getMaxHealth());
        }
    }

    /** Its health and its attack damage are those of the configuration, which is not read yet when this is asked for. */
    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, SIGHT);
    }

    /** A small house with a chimney. */
    private static List<Cell> hut() {
        List<Cell> blocks = new ArrayList<>();
        for (int u = -1; u <= 1; u++) {
            for (int n = -1; n <= 1; n++) {
                Look wall = u != 0 && n != 0 ? Look.LOG : Look.PLANKS;
                boolean door = u == 0 && n == 1;
                for (int y = 0; y < 2 && !door && (u != 0 || n != 0); y++) {
                    blocks.add(hut(u, y, n, wall));
                }
                blocks.add(hut(u, 2, n, Look.BRICKS));
            }
        }
        blocks.add(hut(0, 3, 0, Look.BRICKS));
        blocks.add(hut(1, 3, -1, Look.COBBLESTONE));
        blocks.add(hut(1, 4, -1, Look.MAGMA));
        return List.copyOf(blocks);
    }

    private static Cell hut(int u, int y, int n, Look look) {
        return new Cell(u, y + 0.5, n, 0, 1, 0, look);
    }

    /** A ritual calls it. Only those fight who took part, it is made of what they have built, and it is gone if the ritual is. */
    void call(BlockPos altar) {
        this.altar = altar;
        middle = Vec3.atBottomCenterOf(altar);
        rises = true;
    }

    /** What it is doing; null as long as it does nothing. */
    @Nullable
    public Plan plan() {
        return fight != null ? fight.plan() : shownPlan;
    }

    /** How far its move is, in beats. */
    public double beat(float partialTick) {
        Plan plan = plan();
        if (plan == null) {
            return 0;
        }
        double tick = fight != null ? fight.moveTick() : shownTick + partialTick;
        return Math.min(plan.move().beats(), tick / plan.beatTicks());
    }

    public int phase() {
        if (fight != null) {
            return fight.phase();
        }
        if (shownPlan == null) {
            return firstPhase;
        }
        // These two still have the body of the phase before.
        boolean changing = shownPlan.move() == Move.SHIFT || shownPlan.move() == Move.NULLIFY;
        return shownPlan.start().phase() + (changing ? 1 : 0);
    }

    /** How much of the health of this phase it still has, from 1 to 0. */
    public double phaseHealth() {
        double phases = getHealth() * BossFight.LAST_PHASE / getMaxHealth();
        return BossForms.clamp(phases - (BossFight.LAST_PHASE - phase()), 0, 1);
    }

    public Setting setting() {
        return adaptation.setting();
    }

    /** Where the middle of the arena is, on its ground. */
    public Vec3 middle() {
        return middle == null ? position() : middle;
    }

    /** The same seen from where the entity is drawn. */
    public Vec3 middleFromHere(float partialTick) {
        return middle().subtract(Mth.lerp(partialTick, xOld, getX()), Mth.lerp(partialTick, yOld, getY()), Mth.lerp(partialTick, zOld, getZ()));
    }

    /** What the arena stands on. */
    public BlockState ground() {
        return ground(0, 0);
    }

    /** The same at a place in the arena. */
    public BlockState ground(double x, double z) {
        return level().getBlockState(BlockPos.containing(middle().add(x, 0, z)).below());
    }

    @Override
    public void tick() {
        // The game looks into every block a creature is in; that has to be a few, not the whole body.
        setPos(position());
        super.tick();
        if (isRemoved()) {
            return;
        }
        if (level() instanceof ServerLevel level) {
            if (isAlive()) {
                fight(level);
            }
            // The game throws out whoever stays in the air for too long. They stand on something it does not know of.
            watchers.stream().filter(this::rides).forEach(rider -> rider.verticalCollisionBelow = true);
        } else if (shownPlan != null && shownTick < shownPlan.ticks()) {
            shownTick++;
        }
        stand();
        if (level().isClientSide()) {
            if (Platform.isPhysicalClient()) {
                BossClient.tick(this);
            }
        }
    }

    // The fight

    private void fight(ServerLevel level) {
        Rite rite = altar == null ? null : Rites.of(level).at(altar);
        if (altar != null && (rite == null || rite.state().stage() != Stage.FIGHTING)) {
            discard();
            return;
        }
        if (middle == null) {
            if (!BossConfig.FIGHT.canBeSummonedIn(level)) {
                level.players().stream().filter(player -> player.distanceToSqr(this) < SIGHT * SIGHT)
                    .forEach(player -> PlatformPlayers.showOverlayMessage(player, Component.translatable(NOT_HERE, getDisplayName())));
                discard();
                return;
            }
            middle = new Vec3(Math.floor(getX()) + 0.5, getY(), Math.floor(getZ()) + 0.5);
        }
        List<ServerPlayer> players = level.players().stream()
            .filter(player -> player.isAlive() && !player.isSpectator() && player.distanceToSqr(middle) < SIGHT * SIGHT)
            .filter(player -> rite == null || rite.isFighter(player)).toList();
        if (players.isEmpty()) {
            blows.release();
            return;
        }
        strengthen(rite == null ? players.size() : rite.fighters().size());
        List<Fighter> fighters = players.stream().map(player -> new Fighter(player.getUUID(), player.getX() - middle.x(), player.getY() - middle.y(),
            player.getZ() - middle.z(), rides(player))).toList();
        if (fight == null) {
            List<Cell> work = rite == null ? List.of() : rite.cells();
            fight = new BossFight(firstPhase, getRandom().nextLong(), Pose.standing(0, 0, 0), adaptation, BossConfig.FIGHT.damages(),
                work.isEmpty() ? HUT : work, new Narrator());
            if (rises) {
                rises = false;
                fight.rise();
            }
        }
        if (getHealth() <= leastHealth()) {
            fight.phaseCleared();
        }
        fight.tick(fighters, target(fighters));
        blows.tick(players, middle, fight);
        if (fight.isOver()) {
            players.forEach(Chapter::slay);
            setHealth(0);
            die(lastBlow != null ? lastBlow : damageSources().generic());
        }
    }

    /** It has more health the more fight it, and keeps the same part of it. When someone leaves it does not get weaker. */
    private void strengthen(int fighters) {
        if (fighters <= opponents) {
            return;
        }
        double each = BossConfig.FIGHT.healthPerExtraPlayer.get();
        double part = getHealth() / getMaxHealth();
        AttributeInstance most = getAttribute(Attributes.MAX_HEALTH);
        most.setBaseValue(most.getBaseValue() * (1 + each * (fighters - 1)) / (1 + each * (opponents - 1)));
        opponents = fighters;
        super.setHealth((float) (getMaxHealth() * part));
    }

    /** Whether a player stands on its body. What someone stands on is for their own client to say, see {@link #support}. */
    private boolean rides(ServerPlayer player) {
        if (middle == null || !player.onGround() || player.getY() - middle.y() < BossMoves.AIR || !level().noCollision(player, player.getBoundingBox().move(0, -0.1, 0))) {
            return false;
        }
        return isIn(player.getBoundingBox().inflate(RIDES));
    }

    /** It goes for someone else with every move. */
    private Fighter target(List<Fighter> fighters) {
        if (!fight.isMoveOver()) {
            for (Fighter fighter : fighters) {
                if (fighter.id().equals(target)) {
                    return fighter;
                }
            }
        }
        Fighter next = fighters.get(getRandom().nextInt(fighters.size()));
        target = next.id();
        return next;
    }

    private final class Narrator implements BossFight.Listener {
        @Override
        public void moveStarted(Plan plan) {
        }

        /** Everyone is told on each beat: a mound may have come up, and clients whose clock runs differently get back in step. */
        @Override
        public void beat(Plan plan, int beat) {
            BossMovePacket message = BossMovePacket.of(BossEntity.this, middle, plan, beat * plan.beatTicks());
            watchers.forEach(watcher -> BossMovePacket.MESSAGE.sendToPlayer(watcher, message));
            if (plan.move().isAttack() && beat == plan.move().warningBeats()) {
                Spot foot = plan.foot(beat);
                watchers.stream().filter(BossEntity.this::rides).forEach(rider -> blows.shakeOff(rider, middle.add(foot.x(), 0, foot.z())));
            }
        }

        @Override
        public void hit(UUID fighter, Plan plan, Spot source, Damage damage) {
            if (level().getPlayerByUUID(fighter) instanceof ServerPlayer player) {
                blows.strike(player, middle, plan, source, damage);
            }
        }

        @Override
        public void phaseStarted(int phase) {
        }

        @Override
        public void learned(Lesson lesson) {
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        super.remove(reason);
        blows.release();
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        watchers.add(player);
        if (fight != null && fight.plan() != null) {
            BossMovePacket.MESSAGE.sendToPlayer(player, BossMovePacket.of(this, middle, fight.plan(), fight.moveTick()));
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        watchers.remove(player);
    }

    /** The client learns what it is doing. */
    public void follow(BossMovePacket message) {
        middle = message.middle();
        if (shownPlan == null || shownPlan.seed() != message.seed() || !shownPlan.start().equals(message.start())) {
            shownPlan = BossMoves.plan(message.start(), message.seed());
            shownTick = message.tick();
        } else if (Math.abs(shownTick - message.tick()) > TICKS_OFF) {
            shownTick = message.tick();
        }
        for (Mound mound : message.mounds().subList(Math.min(shownPlan.mounds().size(), message.mounds().size()), message.mounds().size())) {
            shownPlan.raise(mound.beat(), mound.x(), mound.y(), mound.z());
        }
        if (shownPlan.goal() != message.goal()) {
            shownPlan.aim(message.tick() / shownPlan.beatTicks(), message.goal());
        }
    }

    // The body

    /** Its place and its body follow from the move. */
    private void stand() {
        Plan plan = plan();
        if (plan == null || middle == null) {
            return;
        }
        // On the client it is where it will be drawn at the end of this tick, as everything else that moves.
        double beat = beat(level().isClientSide() ? 1 : 0);
        Spot foot = plan.foot(beat);
        setPos(middle.add(foot.x(), plan.floor(beat), foot.z()));
        body = BossMoves.blocks(plan, beat, true);
        occupy(boxes(body));
    }

    /** Its blocks, in the arena. */
    public List<Block> body() {
        return body;
    }

    /** Boxes around blocks that are close to each other; what is in the ground or comes out of it does not count. */
    private List<AABB> boxes(List<Block> blocks) {
        List<AABB> single = blocks.stream().filter(block -> block.y() > 0 && block.look() != Look.GROUND).map(this::box).toList();
        for (double size = BOX_SIZE; ; size += 0.5) {
            Map<BlockPos, AABB> joined = new HashMap<>();
            for (AABB box : single) {
                joined.merge(BlockPos.containing(box.getCenter().scale(1 / size)), box, AABB::minmax);
            }
            if (joined.size() <= BOXES) {
                return List.copyOf(joined.values());
            }
        }
    }

    private AABB box(Block block) {
        Turn turn = block.turn();
        Matrix3d turned = new Matrix3d().rotation(new Quaterniond(turn.x(), turn.y(), turn.z(), turn.w()));
        double x = Math.abs(turned.m00()) * block.sizeX() + Math.abs(turned.m10()) * block.sizeY() + Math.abs(turned.m20()) * block.sizeZ();
        double y = Math.abs(turned.m01()) * block.sizeX() + Math.abs(turned.m11()) * block.sizeY() + Math.abs(turned.m21()) * block.sizeZ();
        double z = Math.abs(turned.m02()) * block.sizeX() + Math.abs(turned.m12()) * block.sizeY() + Math.abs(turned.m22()) * block.sizeZ();
        return AABB.ofSize(middle.add(block.x(), block.y(), block.z()), x, y, z);
    }

    // Its health

    /** What it keeps until the present phase is over. */
    private float leastHealth() {
        return Math.max(1F, getMaxHealth() * (BossFight.LAST_PHASE - phase()) / BossFight.LAST_PHASE);
    }

    /** No blow, however strong, takes more than the rest of a phase. If the game does not let it have all of its health, blows take less. */
    @Override
    public void setHealth(float health) {
        if (fight == null || fight.isOver() || isTakingFinalDamage()) {
            super.setHealth(health);
            return;
        }
        double part = Math.min(1, getMaxHealth() / getAttributeBaseValue(Attributes.MAX_HEALTH));
        float next = (float) (getHealth() + (health - getHealth()) * part);
        super.setHealth(Math.max(next, Math.min(getHealth(), leastHealth())));
    }

    /** It can only be hurt while it has a body, and never by where it stands: it is in the ground and in walls all the time. */
    @Override
    protected boolean withstands(DamageSource source) {
        return fight == null || !fight.isVulnerable() || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)
            || source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)
            || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH) || isFromOutside(source);
    }

    /** Whoever has not given their blood can only watch. */
    private boolean isFromOutside(DamageSource source) {
        Rite rite = altar != null && level() instanceof ServerLevel level ? Rites.of(level).at(altar) : null;
        return rite != null && source.getEntity() instanceof ServerPlayer player && !rite.isFighter(player);
    }

    @Override
    protected void struck(DamageSource source) {
        lastBlow = source;
        if (fight != null && source.getEntity() instanceof Player player) {
            fight.struckBy(player.getUUID());
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BossSounds.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BossSounds.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return BossSounds.LOUD;
    }

    /** In the end it finds the right note, so that one is never out of tune. */
    @Override
    public float getVoicePitch() {
        return isDeadOrDying() ? 1 : super.getVoicePitch();
    }

    // It stays where it is

    @Override
    public void travel(Vec3 input) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    // Saving

    @Override
    protected void saveData(CompoundTag tag) {
        CompoundTag saved = new CompoundTag();
        saved.putInt("Phase", phase());
        saved.putInt("Opponents", opponents);
        saved.putInt("Tempo", setting().tempo());
        saved.putString("Drift", setting().drift().name());
        if (middle != null) {
            saved.putDouble("X", middle.x());
            saved.putDouble("Y", middle.y());
            saved.putDouble("Z", middle.z());
        }
        if (altar != null) {
            saved.putIntArray("Altar", new int[] {altar.getX(), altar.getY(), altar.getZ()});
        }
        tag.put("Fight", saved);
    }

    /** It counts in again and goes on with the phase it was in, as quick and as shaped as it had become. */
    @Override
    protected void loadData(CompoundTag tag) {
        if (!PlatformNbt.hasCompound(tag, "Fight")) {
            return;
        }
        CompoundTag saved = PlatformNbt.getCompound(tag, "Fight");
        fight = null;
        firstPhase = Math.max(1, Math.min(BossFight.LAST_PHASE, PlatformNbt.getInt(saved, "Phase")));
        opponents = Math.max(1, PlatformNbt.getInt(saved, "Opponents"));
        adaptation = new BossAdaptation(BossConfig.FIGHT.adaptation(), setting(PlatformNbt.getInt(saved, "Tempo"), PlatformNbt.getString(saved, "Drift")));
        if (saved.contains("X")) {
            middle = new Vec3(PlatformNbt.getDouble(saved, "X"), PlatformNbt.getDouble(saved, "Y"), PlatformNbt.getDouble(saved, "Z"));
        }
        int[] at = PlatformNbt.getIntArray(saved, "Altar");
        altar = at.length == 3 ? new BlockPos(at[0], at[1], at[2]) : null;
    }

    private static Setting setting(int tempo, String drift) {
        try {
            return new Setting(tempo, Drift.valueOf(drift));
        } catch (IllegalArgumentException unknown) {
            return Setting.DEFAULT;
        }
    }
}
