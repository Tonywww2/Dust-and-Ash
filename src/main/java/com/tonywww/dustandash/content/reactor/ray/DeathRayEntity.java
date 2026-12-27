package com.tonywww.dustandash.content.reactor.ray;

import com.tonywww.dustandash.content.reactor.ReactorBlockEntities;
import com.tonywww.dustandash.content.reactor.ReactorSounds;
import com.tonywww.dustandash.content.reactor.beam.NeutronReceiver;
import com.tonywww.dustandash.platform.machine.PlatformBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Gathers the neutrons of half a second and lets them all go at once. */
public class DeathRayEntity extends PlatformBlockEntity implements NeutronReceiver {
    /** The neutrons it takes in a tick. */
    public static final int MOST = 1280;
    public static final int INTERVAL = 10;

    private boolean powered;
    private int room;
    private int gathered;
    private int ticks;
    /** What can be seen of the ray, while it is on. */
    @Nullable
    private NeutronRayEntity ray;

    public DeathRayEntity(BlockPos pos, BlockState state) {
        super(ReactorBlockEntities.DEATH_RAY_ENTITY.get(), pos, state);
    }

    static void tick(Level level, BlockPos pos, BlockState state, DeathRayEntity deathRay) {
        deathRay.powered = level.hasNeighborSignal(pos);
        deathRay.room = deathRay.powered ? MOST : 0;
        if (++deathRay.ticks >= INTERVAL) {
            deathRay.ticks = 0;
            int neutrons = deathRay.gathered;
            deathRay.gathered = 0;
            deathRay.strike((ServerLevel) level, pos, state, deathRay.powered ? neutrons : 0);
        }
    }

    private void strike(ServerLevel level, BlockPos pos, BlockState state, int neutrons) {
        boolean on = neutrons > 0;
        boolean was = state.getValue(DeathRay.LIT);
        if (on != was) {
            level.setBlock(pos, state.setValue(DeathRay.LIT, on), Block.UPDATE_CLIENTS);
            play(level, pos, on ? ReactorSounds.RAY_START : ReactorSounds.RAY_STOP);
        }
        if (on) {
            RayStrike.strike(level, DeathRay.way(level, pos, state.getValue(DeathRay.FACING)), RayPower.ofDeathRay(neutrons, INTERVAL), null);
            play(level, pos, ReactorSounds.RAY_HUM);
            if (ray == null || ray.isRemoved()) {
                ray = NeutronRayEntity.show(level, pos);
            }
        }
    }

    private static void play(Level level, BlockPos pos, Supplier<SoundEvent> sound) {
        level.playSound(null, pos, sound.get(), SoundSource.BLOCKS, 1F, 0.8F);
    }

    @Override
    public boolean isOpenTo(Direction direction) {
        return direction == getBlockState().getValue(DeathRay.FACING);
    }

    /** Without a redstone signal it takes nothing. */
    @Override
    public int receiveNeutrons(Direction direction, int neutrons, boolean surplus) {
        int taken = Math.min(neutrons, room);
        room -= taken;
        gathered += taken;
        return taken;
    }

    /** What it has gathered is gone in half a second, so nothing is saved. */
    @Override
    protected void loadData(CompoundTag tag) {
    }

    @Override
    protected void saveData(CompoundTag tag) {
    }
}
