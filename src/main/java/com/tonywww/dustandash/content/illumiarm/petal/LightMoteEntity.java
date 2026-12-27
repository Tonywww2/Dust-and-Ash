package com.tonywww.dustandash.content.illumiarm.petal;

import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.IllumiarmEntities;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A bit of light that waits for the one who has made it, and flies to them once they are near. */
public final class LightMoteEntity extends PlatformEntity {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(LightMoteEntity.class, EntityDataSerializers.INT);
    /** For so long it only rises. */
    private static final int RISES = 10;
    private static final double RISE = 0.05;
    private static final double SEES = 8;
    private static final double TOUCHES = 1.2;
    private static final double SPEED = 0.45;

    @Nullable
    private Player owner;
    private int life;
    private Runnable reached = () -> { };

    public LightMoteEntity(EntityType<? extends LightMoteEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Lets a bit of light lie somewhere for so many ticks. {@code reached} is what its owner gets. */
    static void drop(Wielder wielder, Vec3 place, int ticks, int color, Runnable reached) {
        LightMoteEntity mote = new LightMoteEntity(IllumiarmEntities.LIGHT_MOTE.get(), wielder.level());
        mote.setPos(place);
        mote.entityData.set(COLOR, color);
        mote.owner = wielder.player();
        mote.life = ticks;
        mote.reached = reached;
        wielder.level().addFreshEntity(mote);
    }

    @Override
    protected void defineData(PlatformEntityData data) {
        data.define(COLOR, 0xFFFFFF);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != level() || tickCount > life) {
            discard();
            return;
        }
        Vec3 way = owner.position().add(0, owner.getBbHeight() * 0.6, 0).subtract(position());
        double distance = way.length();
        if (distance < TOUCHES) {
            reached.run();
            discard();
        } else if (tickCount <= RISES) {
            setPos(position().add(0, RISE, 0));
        } else if (distance < SEES) {
            setPos(position().add(way.scale(Math.min(distance, SPEED) / distance)));
        }
    }

    /** As 0xRRGGBB. */
    public int color() {
        return entityData.get(COLOR);
    }

    @Override
    protected void loadData(CompoundTag tag) {
    }

    @Override
    protected void saveData(CompoundTag tag) {
    }
}
