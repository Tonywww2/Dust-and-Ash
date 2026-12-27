package com.tonywww.dustandash.content.illumiarm.combat;

import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.IllumiarmEntities;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The beams of a {@link PierceForm}, as they are seen. The entity only stays with its owner; every client finds out where the beams go
 * by itself, in every frame.
 */
public final class BeamEntity extends PlatformEntity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COUNT = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGETS = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SPREAD = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> REACH = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    /** At what age it is over. */
    private static final EntityDataAccessor<Integer> UNTIL = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.INT);
    private static final int NOBODY = -1;

    /** The beam of attacks that everyone has at the moment: the next attack goes on with it. */
    private static final Map<Player, BeamEntity> ATTACKS = new WeakHashMap<>();

    /** What the beams are for. */
    public enum Kind {
        ATTACK,
        SKILL,
        BLOOM
    }

    public BeamEntity(EntityType<? extends BeamEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Lets everyone see beams for so many ticks. */
    static void show(Wielder wielder, Kind kind, LightPath.Shot shot, int ticks) {
        Player owner = wielder.player();
        BeamEntity now = kind == Kind.ATTACK ? ATTACKS.get(owner) : null;
        if (now != null && !now.isRemoved() && now.level() == owner.level() && now.shot().equals(rounded(shot))) {
            now.entityData.set(UNTIL, now.tickCount + ticks);
            return;
        }
        BeamEntity beam = new BeamEntity(IllumiarmEntities.BEAM.get(), wielder.level());
        beam.setPos(owner.position());
        beam.entityData.set(OWNER, owner.getId());
        beam.entityData.set(KIND, kind.ordinal());
        beam.entityData.set(COUNT, shot.count());
        beam.entityData.set(TARGETS, shot.targets());
        beam.entityData.set(SPREAD, (float) shot.spread());
        beam.entityData.set(REACH, (float) shot.reach());
        beam.entityData.set(WIDTH, (float) shot.width());
        beam.entityData.set(UNTIL, ticks);
        wielder.level().addFreshEntity(beam);
        if (kind == Kind.ATTACK) {
            if (now != null) {
                now.discard();
            }
            ATTACKS.put(owner, beam);
        }
    }

    private static LightPath.Shot rounded(LightPath.Shot shot) {
        return new LightPath.Shot(shot.count(), (float) shot.spread(), (float) shot.reach(), (float) shot.width(), shot.targets());
    }

    @Override
    protected void defineData(PlatformEntityData data) {
        data.define(OWNER, NOBODY);
        data.define(KIND, 0);
        data.define(COUNT, 1);
        data.define(TARGETS, 1);
        data.define(SPREAD, 0F);
        data.define(REACH, 0F);
        data.define(WIDTH, 0F);
        data.define(UNTIL, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        Player owner = owner();
        if (owner == null || !owner.isAlive() || tickCount >= entityData.get(UNTIL)) {
            discard();
        } else {
            setPos(owner.position());
        }
    }

    @Nullable
    public Player owner() {
        Entity owner = level().getEntity(entityData.get(OWNER));
        return owner instanceof Player player ? player : null;
    }

    /** The Illumiarm that it comes from, which knows its colours. */
    public ItemStack illumiarm() {
        Player owner = owner();
        return owner == null ? ItemStack.EMPTY : owner.getMainHandItem();
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    public LightPath.Shot shot() {
        return new LightPath.Shot(entityData.get(COUNT), entityData.get(SPREAD), entityData.get(REACH), entityData.get(WIDTH), entityData.get(TARGETS));
    }

    /** How many ticks it will still be there, as far as is known. */
    public float left(float partialTick) {
        return entityData.get(UNTIL) - tickCount - partialTick;
    }

    @Override
    protected void loadData(CompoundTag tag) {
    }

    @Override
    protected void saveData(CompoundTag tag) {
    }
}
