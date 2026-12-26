package com.tonywww.dustandash.api;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * What other mods can do with the ritual that calls the Avatar of Azathoth: bring steps of their own, and learn what happens. Which
 * steps a ritual has is written in {@code data/dustandash/rites/avatar_of_azathoth.json}; {@code docs/RITES.md} explains that file.
 * Everything here happens on the server.
 */
public final class RiteApi {
    private static final Map<String, Step> STEPS = new ConcurrentHashMap<>();
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private RiteApi() {
    }

    /** One ritual in the world. */
    public interface Ritual {
        ServerLevel level();

        BlockPos altar();

        /** Those who have given their blood, whether they are here or not. */
        Set<UUID> fighters();

        /** Whatever other mods want to remember. It is saved with the ritual; use the name of your mod as key. */
        CompoundTag data();

        /** All steps of this type are done. */
        void complete(String type);
    }

    /** A step that another mod brings along. The name may not be written before it is done. */
    public interface Step {
        /** Once in every tick in which the step may be done and is not. Call {@link Ritual#complete} when it is. */
        default void tick(Ritual ritual, JsonObject options) {
        }

        /**
         * Someone uses an item on a block while the step may be done and is not.
         *
         * @param options the step as it is written in the file
         * @return whether the step has done something with it; then nothing else happens. Taking the item is up to the step
         */
        default boolean use(Ritual ritual, JsonObject options, ServerPlayer player, ItemStack stack, BlockHitResult hit) {
            return false;
        }
    }

    /** Learns what happens to the rituals. */
    public interface Listener {
        /** Whether a player who has just finished an altar may begin a ritual. Whoever says no should tell them why. */
        default boolean mayBegin(ServerLevel level, BlockPos altar, ServerPlayer player) {
            return true;
        }

        default void begun(Ritual ritual) {
        }

        /** A step is done. {@code type} is that of the file: {@code "gems"}, or {@code "yourmod:step"}. */
        default void stepDone(Ritual ritual, String type) {
        }

        /** The boss is there. */
        default void called(Ritual ritual, LivingEntity boss) {
        }

        /** Nobody was left to fight the boss. The ritual goes on: blood and name have to be given again. */
        default void lost(Ritual ritual) {
        }

        /** Everything goes back to its place, either because the boss was defeated or because nobody goes on with the ritual. */
        default void ended(Ritual ritual, boolean won) {
        }
    }

    /**
     * Adds a type of steps. Do this while your mod is constructed.
     *
     * @param type {@code "yourmod:step"}. The black pages say {@code dustandash.rite_step.yourmod.step} about it
     */
    public static void register(String type, Step step) {
        if (!type.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || STEPS.putIfAbsent(type, step) != null) {
            throw new IllegalArgumentException("Not a new type of steps: " + type);
        }
    }

    public static void listen(Listener listener) {
        LISTENERS.add(listener);
    }

    /** The step of a type, or null if there is none. */
    @Nullable
    public static Step step(String type) {
        return STEPS.get(type);
    }

    /** Dust and Ash itself calls the listeners. */
    public static void tell(Consumer<Listener> what) {
        LISTENERS.forEach(what);
    }

    /** Dust and Ash itself asks the listeners. */
    public static boolean mayBegin(ServerLevel level, BlockPos altar, ServerPlayer player) {
        return LISTENERS.stream().allMatch(listener -> listener.mayBegin(level, altar, player));
    }
}
