package com.tonywww.dustandash.content.reactor.beam;

import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Neutrons that fly in a straight line from one machine to the next, all in the same tick. Nothing stores them on the way.
 * Mirrors keep them together. Without one they need no free way, since metal and stone do not stop them, but some are lost with
 * every block, and after a few blocks there is no beam any more. Only water stops them at once. Whoever stands in the beam gets hurt.
 */
public final class NeutronBeam {
    /** How many blocks may be between two machines. */
    public static final int REACH = 64;
    /** How many blocks in a row may be without a mirror. */
    public static final int WIDEST_GAP = 3;
    /** What is left after a block without a mirror. */
    public static final double GAP_SHARE = 0.98;
    /** What is left after a bend. */
    public static final double BEND_SHARE = 0.8;

    /** In ticks. A creature takes no damage more often. */
    private static final int DAMAGE_INTERVAL = 10;
    private static final int SPARK_INTERVAL = 4;
    private static final double NEUTRONS_PER_DAMAGE = 64;
    private static final float MOST_DAMAGE = 20;
    public static final ResourceKey<DamageType> DAMAGE = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "neutron");

    /** The machines that are letting neutrons out right now. In a ring of machines a beam ends where it began. */
    private static final Set<BlockPos> SENDING = new HashSet<>();

    private NeutronBeam() {
    }

    /** Where a beam ends: the first machine it gets into, and the share of the neutrons that arrives there. */
    private record End(NeutronReceiver receiver, Direction direction, double share) {
    }

    /**
     * Lets neutrons fly out of the block at {@code from}.
     *
     * @param surplus see {@link NeutronReceiver#receiveNeutrons}; these leave in any case
     * @return how many of the neutrons somebody takes, together with those that are lost on their way there
     */
    public static int send(Level level, BlockPos from, Direction direction, int neutrons, boolean surplus) {
        if (neutrons <= 0 || !SENDING.add(from)) {
            return 0;
        }
        try {
            return fly(level, from, direction, neutrons, surplus);
        } finally {
            SENDING.remove(from);
        }
    }

    private static int fly(Level level, BlockPos from, Direction direction, int neutrons, boolean surplus) {
        List<BlockPos> open = new ArrayList<>();
        End end = follow(level, from, direction, open);
        int used = 0;
        if (end != null) {
            int taken = end.receiver().receiveNeutrons(end.direction(), (int) (neutrons * end.share()), surplus);
            used = Math.min(neutrons, (int) Math.ceil(taken / end.share()));
        }
        if (level instanceof ServerLevel serverLevel && !open.isEmpty()) {
            strike(serverLevel, open, surplus ? neutrons : used);
        }
        return used;
    }

    /** Follows a beam to its end and puts the blocks where it is open into {@code open}. */
    @Nullable
    private static End follow(Level level, BlockPos from, Direction direction, List<BlockPos> open) {
        BlockPos.MutableBlockPos pos = from.mutable();
        double share = 1;
        int gap = 0;
        for (int length = 0; length <= REACH; length++) {
            pos.move(direction);
            if (!level.hasChunkAt(pos)) {
                return null;
            }
            BlockState state = level.getBlockState(pos);
            if (state.hasBlockEntity() && level.getBlockEntity(pos) instanceof NeutronReceiver receiver && receiver.isOpenTo(direction)) {
                return new End(receiver, direction, share);
            }
            if (state.getBlock() instanceof NeutronMirror mirror) {
                Direction next = mirror.lead(state, direction);
                if (next == null) {
                    return null;
                }
                if (next != direction) {
                    share *= BEND_SHARE;
                }
                direction = next;
                gap = 0;
            } else {
                gap++;
                if (gap > WIDEST_GAP || stops(state)) {
                    return null;
                }
                share *= GAP_SHARE;
                open.add(pos.immutable());
            }
        }
        return null;
    }

    /** Hydrogen stops neutrons, and nothing holds more of it than water. */
    public static boolean stops(BlockState state) {
        return state.getFluidState().is(FluidTags.WATER) || state.is(ModTags.Blocks.STOPS_NEUTRONS);
    }

    private static void strike(ServerLevel level, List<BlockPos> open, int neutrons) {
        if (neutrons <= 0) {
            return;
        }
        long time = level.getGameTime();
        if (time % SPARK_INTERVAL == 0) {
            for (BlockPos pos : open) {
                if (level.getBlockState(pos).isAir()) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.12, 0.12, 0.12, 0);
                }
            }
        }
        if (time % DAMAGE_INTERVAL == 0) {
            Set<LivingEntity> targets = new LinkedHashSet<>();
            for (BlockPos pos : open) {
                targets.addAll(level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)));
            }
            DamageSource source = PlatformEntities.damage(level, DAMAGE, null, null);
            float damage = (float) Math.min(MOST_DAMAGE, neutrons / NEUTRONS_PER_DAMAGE);
            targets.forEach(target -> PlatformEntities.hurt(target, source, damage));
        }
    }
}
