package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.content.boss.RitePacket.Shown;
import com.tonywww.dustandash.content.boss.client.RiteClient;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What there is to see of a {@link Rite}, for everyone who is near. It stands in the middle of the altar and is not saved. */
public final class RiteEntity extends PlatformEntity {
    private final Set<ServerPlayer> watchers = new HashSet<>();
    /** On the client null until it is told. */
    @Nullable
    private RiteState state;
    private List<Shown> shown = List.of();

    public RiteEntity(EntityType<? extends RiteEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** On the server: tells everyone how far the ritual is, and all blocks from the first one on that is new or not the same any more. */
    void show(RiteState state, List<Shown> blocks) {
        int from = 0;
        while (from < Math.min(shown.size(), blocks.size()) && shown.get(from).equals(blocks.get(from))) {
            from++;
        }
        this.state = new RiteState(state.numbers());
        this.shown = List.copyOf(blocks);
        for (ServerPlayer watcher : watchers) {
            tell(watcher, from);
        }
    }

    private void tell(ServerPlayer player, int from) {
        int next = from;
        do {
            int end = Math.min(shown.size(), next + RitePacket.LONGEST_LIST);
            RitePacket.MESSAGE.sendToPlayer(player, new RitePacket(getId(), state.numbers(), next, shown.subList(next, end)));
            next = end;
        } while (next < shown.size());
    }

    /** On the client. */
    public void follow(RitePacket message) {
        RiteState next = new RiteState(message.numbers());
        if (state != null) {
            next.follow(state);
        }
        state = next;
        List<Shown> blocks = new ArrayList<>(shown.subList(0, Math.min(message.from(), shown.size())));
        blocks.addAll(message.shown());
        shown = List.copyOf(blocks);
    }

    /** How far the ritual is. */
    @Nullable
    public RiteState state() {
        return state;
    }

    /** The blocks that are in the air or on their way, by the order in which they were taken. */
    public List<Shown> shown() {
        return shown;
    }

    @Override
    public void tick() {
        super.tick();
        if (state != null) {
            state.tick();
        }
        if (level().isClientSide()) {
            if (Platform.isPhysicalClient()) {
                RiteClient.tick(this);
            }
        }
    }

    /** The light that falls on it is that above the altar, where its blocks are. */
    @Override
    public Vec3 getLightProbePosition(float partialTick) {
        return position().add(0, 5.5, 0);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        watchers.add(player);
        if (state != null) {
            tell(player, 0);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        watchers.remove(player);
    }

    @Override
    protected void defineData(PlatformEntityData data) {
    }

    @Override
    protected void loadData(CompoundTag tag) {
    }

    @Override
    protected void saveData(CompoundTag tag) {
    }
}
