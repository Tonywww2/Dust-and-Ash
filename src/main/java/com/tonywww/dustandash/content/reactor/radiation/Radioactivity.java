package com.tonywww.dustandash.content.reactor.radiation;

import com.tonywww.dustandash.content.reactor.ReactorConfig;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.entity.PlatformEffect;
import com.tonywww.dustandash.platform.entity.PlatformEntityEvents;
import com.tonywww.dustandash.platform.level.PlatformLevelEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * What has absorbed neutrons is radioactive for a while. Creatures take damage and heal less, and blocks pass it on to whoever stands
 * next to them.
 */
public final class Radioactivity {
    public static final Supplier<PlatformEffect> EFFECT = PlatformRegistry.register(Registries.MOB_EFFECT, "radioactive", RadioactiveEffect::new);
    static final ResourceKey<DamageType> DAMAGE = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "radioactivity");

    private static final int TICKS_PER_SECOND = 20;
    /** Nobody and nothing is radioactive for longer. */
    private static final int LONGEST = 5 * 60 * TICKS_PER_SECOND;
    /** How many blocks of a world are radioactive at most. The oldest ones are forgotten first. */
    private static final int MOST_BLOCKS = 256;
    /** How far a block reaches. */
    private static final double REACH = 1;
    /** What a second beside a radioactive block does, compared with a strike of the gun. */
    private static final double BLOCK_SHARE = 0.2;

    private static final List<RadiationHandler> HANDLERS = new ArrayList<>();
    /** The radioactive blocks of every world, and until when they are. */
    private static final Map<ServerLevel, Map<BlockPos, Long>> BLOCKS = new HashMap<>();

    private Radioactivity() {
    }

    public static void bootstrap() {
        PlatformEntityEvents.onHeal(entity -> EFFECT.get().left(entity) > 0 ? ReactorConfig.RAYS.radiationHealing() : 1);
        PlatformLevelEvents.onTickEnd(Radioactivity::tick);
        PlatformLevelEvents.onUnload(BLOCKS::remove);
    }

    /** Lets another mod take care of radiation. Call while the mod is constructed. */
    public static void handle(RadiationHandler handler) {
        HANDLERS.add(handler);
    }

    /** A creature has absorbed neutrons; {@code amount} is 1 for those of a strike of the gun. */
    public static void expose(LivingEntity target, double amount) {
        if (amount <= 0 || !target.isAlive()) {
            return;
        }
        for (RadiationHandler handler : HANDLERS) {
            if (handler.expose(target, amount)) {
                return;
            }
        }
        int left = EFFECT.get().left(target);
        int ticks = Math.min(LONGEST, left + ticks(amount));
        if (ticks > left) {
            target.addEffect(EFFECT.get().of(ticks, 0));
        }
    }

    /** Blocks have absorbed neutrons. */
    public static void activate(ServerLevel level, List<BlockPos> blocks, double amount) {
        if (blocks.isEmpty() || amount <= 0) {
            return;
        }
        BlockPos last = blocks.get(blocks.size() - 1);
        for (RadiationHandler handler : HANDLERS) {
            if (handler.pollute(level, last, amount)) {
                return;
            }
        }
        long now = level.getGameTime();
        Map<BlockPos, Long> active = BLOCKS.computeIfAbsent(level, key -> new LinkedHashMap<>());
        for (BlockPos pos : blocks) {
            Long until = active.remove(pos);
            long left = until == null ? 0 : Math.max(0, until - now);
            long ticks = Math.min(LONGEST, left + ticks(amount));
            if (ticks > 0) {
                active.put(pos, now + ticks);
            }
        }
        Iterator<BlockPos> oldest = active.keySet().iterator();
        for (int tooMany = active.size() - MOST_BLOCKS; tooMany > 0; tooMany--) {
            oldest.next();
            oldest.remove();
        }
    }

    /** For how many more ticks a block is radioactive. */
    public static long left(ServerLevel level, BlockPos pos) {
        Long until = BLOCKS.getOrDefault(level, Map.of()).get(pos);
        return until == null ? 0 : Math.max(0, until - level.getGameTime());
    }

    private static int ticks(double amount) {
        return (int) Math.min(LONGEST, amount * ReactorConfig.RAYS.activation() * TICKS_PER_SECOND);
    }

    private static void tick(ServerLevel level) {
        Map<BlockPos, Long> active = BLOCKS.get(level);
        long now = level.getGameTime();
        if (active == null || now % TICKS_PER_SECOND != 0) {
            return;
        }
        active.entrySet().removeIf(entry -> entry.getValue() <= now || level.hasChunkAt(entry.getKey()) && level.getBlockState(entry.getKey()).isAir());
        if (active.isEmpty()) {
            BLOCKS.remove(level);
            return;
        }
        for (BlockPos pos : List.copyOf(active.keySet())) {
            if (level.hasChunkAt(pos)) {
                level.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.4, 0.4, 0.4, 0);
                level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(REACH), entity -> !entity.isSpectator())
                    .forEach(entity -> expose(entity, BLOCK_SHARE));
            }
        }
    }
}
