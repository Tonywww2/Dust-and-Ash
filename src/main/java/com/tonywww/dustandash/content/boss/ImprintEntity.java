package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.content.boss.Imprint.Piece;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** An {@link Imprint} that stands somewhere. Whoever hits it gets it back. */
public final class ImprintEntity extends PlatformEntity {
    private static final int LOOKS_EVERY = 20;

    private List<Piece> pieces = List.of();

    public ImprintEntity(EntityType<? extends ImprintEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.blocksBuilding = true;
    }

    void stand(ItemStack stack, Vec3 at, float yaw) {
        pieces = Imprint.shape(stack, level());
        setPos(at);
        setYRot(yaw);
    }

    /** What it consists of; empty for one that nobody has built. */
    public List<Piece> pieces() {
        return pieces;
    }

    /** On the client. */
    public void follow(ImprintPacket message) {
        pieces = Imprint.read(message.shape(), level());
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount % LOOKS_EVERY == 0 && level().noCollision(this, getBoundingBox().move(0, -0.1, 0))) {
            drop();
        }
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof Player player && player.mayBuild() && !level().isClientSide() && !isRemoved()) {
            if (player.getAbilities().instabuild) {
                sound(false);
                discard();
            } else {
                drop();
            }
        }
        return true;
    }

    private void drop() {
        ItemStack stack = new ItemStack(Imprint.ITEM.get());
        Imprint.shape(stack, pieces);
        ItemEntity item = new ItemEntity(level(), getX(), getY() + 0.3, getZ(), stack);
        item.setDefaultPickUpDelay();
        level().addFreshEntity(item);
        sound(false);
        discard();
    }

    void sound(boolean stands) {
        level().playSound(null, getX(), getY(), getZ(), (stands ? BossSounds.IMPRINT_STANDS : BossSounds.IMPRINT_TAKEN).get(), SoundSource.BLOCKS, 1F, 1F);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        ImprintPacket.MESSAGE.sendToPlayer(player, new ImprintPacket(getId(), Imprint.write(pieces)));
    }

    @Override
    protected void defineData(PlatformEntityData data) {
    }

    @Override
    protected void loadData(CompoundTag tag) {
        pieces = Imprint.read(PlatformNbt.getCompound(tag, "Shape"), level());
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.put("Shape", Imprint.write(pieces));
    }
}
