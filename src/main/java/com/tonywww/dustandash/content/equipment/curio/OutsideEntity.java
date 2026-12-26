package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentDamageTypes;
import com.tonywww.dustandash.content.equipment.EquipmentEntities;
import com.tonywww.dustandash.content.equipment.EquipmentSounds;
import com.tonywww.dustandash.content.equipment.client.OutsideField;
import com.tonywww.dustandash.content.equipment.curio.OutsideGround.Cell;
import com.tonywww.dustandash.content.equipment.curio.OutsideGround.Change;
import com.tonywww.dustandash.platform.OutsideWord;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

/**
 * The outside around a target of someone who wears a Rift to the Outside. It goes with the target until that dies, and also stays
 * where the target was. Everyone in it is slower, and from time to time takes a part of all damage that was taken in it.
 */
public final class OutsideEntity extends PlatformEntity {
    /** How long it takes to close. */
    public static final int CLOSES = 24;
    private static final String SLOW = "outside";
    private static final int SLOWS_EVERY = 5;
    /** For so long it waits for a target that is nowhere to be found. */
    private static final int WAITS = 200;
    /** So far below the feet of the target it looks for ground. */
    private static final int DEEP = 4;
    /** While its target stands still, it looks only so often for ground that was not there before. */
    private static final int LOOKS_EVERY = 10;
    /** For so many ticks, and within so many blocks, a sound is not heard again. */
    private static final int SOUNDS = 3;
    private static final double HEARD = 8;
    /** All that are open, in all worlds of the server. */
    private static final List<OutsideEntity> OPEN = new ArrayList<>();
    /** What is to be taken at the end of the tick. Many may strike at once, and still everyone is hurt only once by each owner. */
    private static final Map<Due, Strike> DUE = new LinkedHashMap<>();

    private record Due(LivingEntity victim, @Nullable UUID owner) {
    }

    private record Strike(OutsideEntity from, float damage) {
    }

    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(OutsideEntity.class, EntityDataSerializers.INT);
    /** How often it has struck. */
    private static final EntityDataAccessor<Integer> STRIKES = SynchedEntityData.defineId(OutsideEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CLOSED = SynchedEntityData.defineId(OutsideEntity.class, EntityDataSerializers.BOOLEAN);

    private final Set<ServerPlayer> watchers = new HashSet<>();
    private OutsideGround ground = new OutsideGround(0);
    private Set<LivingEntity> slowed = Set.of();
    @Nullable
    private UUID owner;
    @Nullable
    private UUID target;
    private double range;
    /** The damage since the last strike. */
    private float damage;
    private int open;
    private int missing;
    private int closing;
    /** Where the target was when it last looked for ground. */
    @Nullable
    private Vec3 spreadAt;
    private long soundedAt = Long.MIN_VALUE;

    public OutsideEntity(EntityType<? extends OutsideEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static void open(ServerPlayer owner, LivingEntity target) {
        double range = Math.max(EquipmentConfig.CURIOS.outsideRiftRange.get(), target.getBbWidth() / 2 + EquipmentConfig.CURIOS.outsideRiftRangeBeyondTarget.get());
        OutsideEntity outside = new OutsideEntity(EquipmentEntities.OUTSIDE.get(), target.level());
        outside.begin(owner.getUUID(), target.getUUID(), range);
        outside.appear(target);
        outside.sound(EquipmentSounds.OUTSIDE_OPENS.get());
    }

    private void begin(@Nullable UUID owner, @Nullable UUID target, double range) {
        this.owner = owner;
        this.target = target;
        this.range = range;
        this.ground = new OutsideGround(Mth.ceil(range));
    }

    private void appear(LivingEntity target) {
        setPos(target.position());
        spread(target);
        level().addFreshEntity(this);
        OPEN.add(this);
    }

    /** Everything open that {@code entity} is in. */
    static List<OutsideEntity> around(LivingEntity entity) {
        OPEN.removeIf(outside -> outside.isRemoved() || !((ServerLevel) outside.level()).getServer().isRunning());
        return OPEN.stream().filter(outside -> outside.level() == entity.level() && outside.closing == 0 && outside.holds(entity)).toList();
    }

    /** Whether it reaches {@code entity}. */
    public boolean holds(LivingEntity entity) {
        AABB box = entity.getBoundingBox().deflate(1e-3);
        int feet = Mth.floor(box.minY);
        for (int x = Mth.floor(box.minX); x <= box.maxX; x++) {
            for (int z = Mth.floor(box.minZ); z <= box.maxZ; z++) {
                if (ground.covers(x, feet, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Someone in it took damage. */
    void remember(float damage) {
        this.damage += damage;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            follow();
            return;
        }
        if (closing > 0) {
            if (++closing > CLOSES) {
                discard();
            }
            return;
        }
        if (!OPEN.contains(this)) {
            OPEN.add(this);
        }
        if (target == null || !(level.getEntity(target) instanceof LivingEntity living)) {
            search(level);
            return;
        }
        if (!living.isAlive()) {
            close();
            return;
        }
        missing = 0;
        entityData.set(TARGET, living.getId());
        setPos(living.position());
        spread(living);
        if (++open % SLOWS_EVERY == 0) {
            slow(level);
        }
        if (open % EquipmentConfig.CURIOS.outsideRiftIntervalTicks.get() == 0) {
            strike(level);
        }
    }

    /** On the client. */
    private void follow() {
        if (isClosed()) {
            closing++;
        }
        Entity target = target();
        if (target != null) {
            setPos(target.position());
        }
        if (Platform.isPhysicalClient()) {
            OutsideField.tick(this);
        }
    }

    /** The target may have gone to another world; then the outside opens there. */
    private void search(ServerLevel level) {
        for (ServerLevel other : level.getServer().getAllLevels()) {
            if (target != null && other != level && other.getEntity(target) instanceof LivingEntity living && living.isAlive()) {
                OutsideEntity outside = new OutsideEntity(EquipmentEntities.OUTSIDE.get(), other);
                outside.begin(owner, target, range);
                outside.damage = damage;
                outside.open = open;
                outside.appear(living);
                close();
                return;
            }
        }
        if (++missing > WAITS) {
            close();
        }
    }

    private void close() {
        closing = 1;
        entityData.set(CLOSED, true);
        release(slowed);
    }

    private void spread(LivingEntity target) {
        if (target.position().equals(spreadAt) && open % LOOKS_EVERY != 0) {
            return;
        }
        spreadAt = target.position();
        Change change = ground.spread(target.getX(), Mth.floor(target.getY() + 1e-3), target.getZ(), range, EquipmentConfig.CURIOS.outsideRiftMostBlocks.get(), this::surface);
        if (!change.added().isEmpty() || !change.dropped().isEmpty()) {
            watchers.forEach(watcher -> OutsidePacket.MESSAGE.sendToPlayer(watcher, new OutsidePacket(getId(), change.added(), change.dropped())));
        }
    }

    private OptionalInt surface(int x, int feet, int z) {
        if (!level().hasChunkAt(new BlockPos(x, feet, z))) {
            return OptionalInt.empty();
        }
        for (int y = feet + 1; y >= feet - DEEP; y--) {
            if (isFirm(x, y, z) && !isFirm(x, y + 1, z)) {
                return OptionalInt.of(y);
            }
        }
        // Over an abyss it hangs in the air.
        return isFirm(x, feet, z) ? OptionalInt.empty() : OptionalInt.of(feet - 1);
    }

    private boolean isFirm(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        return !level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty();
    }

    // What it does

    private List<LivingEntity> victims(ServerLevel level) {
        if (ground.cells().isEmpty()) {
            return List.of();
        }
        int west = Integer.MAX_VALUE, down = Integer.MAX_VALUE, north = Integer.MAX_VALUE;
        int east = Integer.MIN_VALUE, up = Integer.MIN_VALUE, south = Integer.MIN_VALUE;
        for (Cell cell : ground.cells()) {
            west = Math.min(west, cell.x());
            down = Math.min(down, cell.y());
            north = Math.min(north, cell.z());
            east = Math.max(east, cell.x() + 1);
            up = Math.max(up, cell.y() + 2 + Mth.ceil(range));
            south = Math.max(south, cell.z() + 1);
        }
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(west, down, north, east, up, south),
            entity -> entity.isAlive() && !entity.isSpectator() && entity.attackable() && holds(entity) && !OutsideRift.isImmune(entity) && !OutsideRift.isWornBy(entity));
    }

    private void slow(ServerLevel level) {
        double part = 1 - EquipmentConfig.CURIOS.outsideRiftSlowness.get();
        Set<LivingEntity> before = new HashSet<>(slowed);
        slowed = new HashSet<>(victims(level));
        slowed.forEach(entity -> PlatformEntities.slow(entity, SLOW, part));
        before.removeAll(slowed);
        release(before);
    }

    /** They are as fast as before, unless they are in another one. */
    private void release(Set<LivingEntity> entities) {
        for (LivingEntity entity : entities) {
            if (OPEN.stream().noneMatch(other -> other != this && !other.isRemoved() && other.slowed.contains(entity))) {
                PlatformEntities.slow(entity, SLOW, 1);
            }
        }
    }

    private void strike(ServerLevel level) {
        float share = damage * EquipmentConfig.CURIOS.outsideRiftDamageShare.get().floatValue();
        damage = 0;
        if (share <= 0) {
            return;
        }
        entityData.set(STRIKES, entityData.get(STRIKES) + 1);
        sound(EquipmentSounds.OUTSIDE_STRIKES.get());
        for (LivingEntity victim : victims(level)) {
            DUE.merge(new Due(victim, owner), new Strike(this, share), (one, other) -> new Strike(one.from, one.damage + other.damage));
        }
    }

    /** After everyone in {@code level} had their turn, all strikes of the tick are dealt. */
    public static void settle(ServerLevel level) {
        if (DUE.isEmpty()) {
            return;
        }
        Map<Due, Strike> strikes = new LinkedHashMap<>(DUE);
        strikes.keySet().removeIf(due -> due.victim.level() != level);
        DUE.keySet().removeIf(due -> due.victim.level() == level || due.victim.isRemoved());
        strikes.forEach((due, strike) -> {
            LivingEntity victim = due.victim;
            // It comes from everywhere, so it pushes nobody.
            Vec3 speed = victim.getDeltaMovement();
            PlatformEntities.allowNextHit(victim);
            PlatformEntities.hurt(victim, EquipmentDamageTypes.outside(level, strike.from, due.owner == null ? null : level.getPlayerByUUID(due.owner)), strike.damage);
            PlatformEntities.allowNextHit(victim);
            victim.setDeltaMovement(speed);
        });
    }

    private void sound(SoundEvent sound) {
        long now = level().getGameTime();
        if (OPEN.stream().noneMatch(other -> other != this && other.level() == level() && now - SOUNDS < other.soundedAt && other.distanceToSqr(this) < HEARD * HEARD)) {
            soundedAt = now;
            level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, 1F, 1F);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (level() instanceof ServerLevel) {
            release(slowed);
            slowed = Set.of();
            OPEN.remove(this);
        }
    }

    // What the client knows

    /** Whom it goes with, if they are there. */
    @Nullable
    public Entity target() {
        return level().getEntity(entityData.get(TARGET));
    }

    public boolean isClosed() {
        return entityData.get(CLOSED);
    }

    @Override
    protected Component getTypeName() {
        return OutsideWord.get();
    }

    /** How often it has struck. */
    public int strikes() {
        return entityData.get(STRIKES);
    }

    /** How long it has been closing. */
    public int closing() {
        return closing;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        watchers.add(player);
        OutsidePacket.MESSAGE.sendToPlayer(player, new OutsidePacket(getId(), List.copyOf(ground.cells()), List.of()));
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        watchers.remove(player);
    }

    @Override
    protected void defineData(PlatformEntityData data) {
        data.define(TARGET, 0);
        data.define(STRIKES, 0);
        data.define(CLOSED, false);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        begin(PlatformNbt.getUuid(tag, "Owner"), PlatformNbt.getUuid(tag, "Target"), PlatformNbt.getDouble(tag, "Range"));
        damage = PlatformNbt.getFloat(tag, "Damage");
        open = PlatformNbt.getInt(tag, "Open");
        OutsidePacket.unpacked(PlatformNbt.getLongArray(tag, "Ground")).forEach(ground::add);
    }

    @Override
    protected void saveData(CompoundTag tag) {
        if (owner != null) {
            PlatformNbt.putUuid(tag, "Owner", owner);
        }
        if (target != null) {
            PlatformNbt.putUuid(tag, "Target", target);
        }
        tag.putDouble("Range", range);
        tag.putFloat("Damage", damage);
        tag.putInt("Open", open);
        tag.putLongArray("Ground", OutsidePacket.packed(ground.cells()));
    }
}
