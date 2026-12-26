package com.tonywww.dustandash.platform.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
//? if forge {
import net.minecraftforge.entity.PartEntity;
//?} else {
/*import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.level.Explosion;
import net.neoforged.neoforge.entity.PartEntity;
*///?}
//? if >=26.1 {
/*import com.mojang.serialization.MapCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}

/**
 * Base of the mod's own monsters: taking damage and saving behind the same signatures on every node, and a body that is hit only
 * where it is. Such a body consists of boxes, see {@link #occupy}. The monster neither uses portals nor leaves a peaceful world.
 */
public abstract class PlatformMonster extends Monster {
    /**
     * What can be hit. A client points at one of the first half and tells the server its number. By then the body may stand
     * differently there, so the server uses the second half itself and lets the first one count as the whole body; whether
     * someone reaches it is then never decided by a box that has gone elsewhere.
     */
    private final Part[] parts;
    /** So many of the parts, the first ones, can be hit. The others are what one can stand on, see {@link #support}. */
    private final int hit;
    /** The damage it is just taking. */
    @Nullable
    private DamageSource taking;

    /**
     * @param boxes how many boxes its body has at most
     * @param firm  how many of those it has at most that one can stand on
     */
    protected PlatformMonster(EntityType<? extends PlatformMonster> type, Level level, int boxes, int firm) {
        super(type, level);
        this.hit = boxes * 2;
        Part[] parts = new Part[hit + firm];
        for (int index = 0; index < parts.length; index++) {
            parts[index] = new Part(this);
        }
        this.parts = parts;
        //? if <26.4 {
        // As vanilla's dragon does it: the numbers of the parts follow that of the whole, so the client knows them, too.
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        //?}
    }

    /** Reads what {@link #saveData} wrote. */
    protected abstract void loadData(CompoundTag tag);

    protected abstract void saveData(CompoundTag tag);

    /** Whether damage does nothing now. Not asked about what nothing can withstand. */
    protected abstract boolean withstands(DamageSource source);

    /** It has taken damage. */
    protected abstract void struck(DamageSource source);

    /** Whether it is just taking damage that nothing can withstand, such as that of the command {@code kill}. */
    protected final boolean isTakingFinalDamage() {
        return taking != null && taking.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** Says where its body is. It is hit there and nowhere else. */
    protected final void occupy(List<AABB> boxes) {
        AABB whole = boxes.stream().reduce(AABB::minmax).orElseGet(this::getBoundingBox);
        setBoundingBox(whole);
        int half = hit / 2;
        int first = level().isClientSide() ? 0 : half;
        for (int index = 0; index < hit; index++) {
            boolean solid = index >= first && index < first + Math.min(half, boxes.size());
            parts[index].occupy(solid ? boxes.get(index - first) : whole, solid);
        }
    }

    /** Whether some of its body is in a box. */
    protected final boolean isIn(AABB box) {
        return Arrays.stream(parts).anyMatch(part -> part.solid && part.getBoundingBox().intersects(box));
    }

    /**
     * Says where one can stand on it. Players move on their own clients, and what they stand on moves with every tick, so only there
     * something has to be: a server that knew another moment of it would keep pulling them back. Everyone else goes through it.
     */
    public final void support(List<AABB> boxes) {
        AABB nowhere = AABB.ofSize(position(), 0, 0, 0);
        for (int index = hit; index < parts.length; index++) {
            boolean firm = index - hit < boxes.size();
            parts[index].firm = firm;
            parts[index].occupy(firm ? boxes.get(index - hit) : nowhere, false);
        }
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) { // not yet while the game's own constructors run
            for (int index = 0; index < parts.length; index++) {
                parts[index].setId(id + 1 + index);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    /** Its parts are pointed at instead. */
    @Override
    public boolean isPickable() {
        return false;
    }

    private boolean isImmune(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && withstands(source);
    }

    //? if >=26.1 {
    /*private static final MapCodec<CompoundTag> WHOLE_TAG = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        loadData(input.read(WHOLE_TAG).orElseGet(CompoundTag::new));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();
        saveData(tag);
        output.store(WHOLE_TAG, tag);
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return isImmune(source) || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        taking = source;
        try {
            boolean hurt = super.hurtServer(level, source, amount);
            if (hurt) {
                struck(source);
            }
            return hurt;
        } finally {
            taking = null;
        }
    }
    *///?} else {
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadData(tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        saveData(tag);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isImmune(source) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        taking = source;
        try {
            boolean hurt = super.hurt(source, amount);
            if (hurt) {
                struck(source);
            }
            return hurt;
        } finally {
            taking = null;
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
    //?}

    // Explosions look at every place inside a box, and they do hit the parts.
    //? if forge {
    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean ignoreExplosion() {
        return true;
    }
    //?} else {
    /*@Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }
    *///?}

    /** One box of the body. Whatever hits it hits the monster. */
    private static final class Part extends PartEntity<PlatformMonster> {
        private boolean solid;
        private boolean firm;

        private Part(PlatformMonster whole) {
            super(whole);
        }

        private void occupy(AABB box, boolean solid) {
            this.solid = solid;
            setPos((box.minX + box.maxX) / 2, box.minY, (box.minZ + box.maxZ) / 2);
            setBoundingBox(box);
        }

        @Override
        public boolean isPickable() {
            return solid;
        }

        //? if >=26.1 {
        /*@Override
        public boolean canBeCollidedWith(@Nullable Entity other) {
            return firm && (other == null || !other.level().isClientSide() || other.isLocalInstanceAuthoritative());
        }
        *///?} else {
        @Override
        public boolean canBeCollidedWith() {
            return firm;
        }
        //?}

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        //? if forge {
        @Override
        public boolean ignoreExplosion() {
            return !solid;
        }

        @Override
        protected void defineSynchedData() {
        }
        //?} else {
        /*@Override
        public boolean ignoreExplosion(Explosion explosion) {
            return !solid;
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
        }
        *///?}

        //? if >=26.1 {
        /*@Override
        public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
            return getParent().hurtServer(level, source, amount);
        }

        @Override
        protected void readAdditionalSaveData(ValueInput input) {
        }

        @Override
        protected void addAdditionalSaveData(ValueOutput output) {
        }
        *///?} else {
        @Override
        public boolean hurt(DamageSource source, float amount) {
            return getParent().hurt(source, amount);
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {
        }
        //?}
    }
}
