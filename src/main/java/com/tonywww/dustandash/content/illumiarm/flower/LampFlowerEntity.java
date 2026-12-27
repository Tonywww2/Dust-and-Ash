package com.tonywww.dustandash.content.illumiarm.flower;

import com.tonywww.dustandash.content.illumiarm.IllumiarmBlocks;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.content.illumiarm.part.Petal;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.machine.PlatformBlockEntity;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * What a lamp flower knows. The first dust that it gets decides, together with the light, which petal it will grow; then it wants the
 * same dust again in each stage. Without that, or in the wrong light, it only waits. One that nobody feeds, and that has no other lamp
 * flower near, grows a petal that takes no dust.
 */
public final class LampFlowerEntity extends PlatformBlockEntity {
    private static final String PETAL = "petal";
    private static final String FED = "fed";
    private static final String GROWN = "grown";
    /** So often it is seen to. */
    private static final int EVERY = 20;

    /** The name of the petal, or empty as long as that is open. */
    private String petal = "";
    /** Whether it has had its dust in this stage. */
    private boolean fed;
    /** Ticks in this stage. */
    private int grown;

    public LampFlowerEntity(BlockPos pos, BlockState state) {
        super(IllumiarmBlocks.LAMP_FLOWER_ENTITY.get(), pos, state);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        petal = PlatformNbt.getString(tag, PETAL);
        fed = PlatformNbt.getBoolean(tag, FED);
        grown = PlatformNbt.getInt(tag, GROWN);
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.putString(PETAL, petal);
        tag.putBoolean(FED, fed);
        tag.putInt(GROWN, grown);
    }

    /** What it will be, or null. */
    @Nullable
    public Petal petal() {
        return level == null ? null : Parts.of(level).petal(petal);
    }

    private int light() {
        return level.getMaxLocalRawBrightness(worldPosition);
    }

    void tick() {
        if (level != null && level.getGameTime() % EVERY == 0) {
            grow(EVERY);
        }
    }

    /** So many ticks are over; it uses them if it has what it needs. */
    public void grow(int ticks) {
        BlockState state = getBlockState();
        if (state.getValue(LampFlower.STAGE) == LampFlower.RIPE) {
            return;
        }
        Petal growing = petal();
        if (growing == null) {
            growing = first(Parts.of(level), candidate -> candidate.flower().dust().isEmpty() && candidate.flower().likes(light()) && isAlone(candidate.flower().alone()));
        }
        if (growing == null || growing.flower() == null || !thrives(growing.flower())) {
            return;
        }
        grown += ticks;
        setChanged();
        if (grown >= growing.flower().stageTicks()) {
            petal = growing.id();
            fed = false;
            grown = 0;
            level.setBlockAndUpdate(worldPosition, state.setValue(LampFlower.STAGE, state.getValue(LampFlower.STAGE) + 1));
            syncToClient();
        }
    }

    private boolean thrives(Petal.Flower flower) {
        return (fed || flower.dust().isEmpty()) && flower.likes(light()) && isAlone(flower.alone());
    }

    private boolean isAlone(int radius) {
        return radius == 0 || BlockPos.betweenClosedStream(worldPosition.offset(-radius, -radius, -radius), worldPosition.offset(radius, radius, radius))
            .noneMatch(pos -> !pos.equals(worldPosition) && level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof LampFlower);
    }

    @Nullable
    private static Petal first(Parts parts, Predicate<Petal> wanted) {
        return parts.petals().stream().filter(petal -> petal.flower() != null && wanted.test(petal)).findFirst().orElse(null);
    }

    private static boolean eats(Petal petal, ItemStack dust) {
        return !petal.flower().dust().isEmpty() && PlatformItems.named(petal.flower().dust()).contains(dust.getItem());
    }

    /** A player gives it something. Returns whether that is any of its business; runs on both sides. */
    public boolean use(Player player, ItemStack held) {
        Parts parts = Parts.of(level);
        if (held.isEmpty()) {
            if (!level.isClientSide()) {
                tell(player, state());
            }
            return true;
        }
        if (first(parts, candidate -> eats(candidate, held)) == null) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        Petal growing = petal();
        if (growing == null || growing.flower() == null || growing.flower().dust().isEmpty() && getBlockState().getValue(LampFlower.STAGE) == 0) {
            growing = first(parts, candidate -> eats(candidate, held) && candidate.flower().likes(light()));
        }
        if (growing == null) {
            tell(player, "wrong_light");
        } else if (!eats(growing, held)) {
            tell(player, "wrong_dust");
        } else if (fed) {
            tell(player, "fed_already");
        } else {
            petal = growing.id();
            fed = true;
            if (!player.isCreative()) {
                held.shrink(1);
            }
            syncToClient();
            level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, worldPosition, 0);
            tell(player, state());
        }
        return true;
    }

    private String state() {
        Petal growing = petal();
        if (growing == null || growing.flower() == null) {
            return "hungry";
        }
        return !fed && !growing.flower().dust().isEmpty() ? "hungry" : !growing.flower().likes(light()) ? "waits" : !isAlone(growing.flower().alone()) ? "crowded" : "grows";
    }

    private void tell(Player player, String what) {
        PlatformPlayers.showOverlayMessage(player, Component.translatable("illumiarm.dustandash.flower." + what));
    }

    /** What a ripe one gives. */
    List<ItemStack> harvest(ItemStack seed, RandomSource random) {
        Petal ripe = petal();
        ItemStack petals = ripe == null ? ItemStack.EMPTY : Parts.icon(ripe);
        if (petals.isEmpty() || ripe.flower() == null) {
            return List.of(seed);
        }
        petals.setCount(ripe.flower().count());
        List<ItemStack> all = new ArrayList<>(List.of(petals));
        if (random.nextDouble() < ripe.flower().seedChance()) {
            all.add(seed);
        }
        return all;
    }
}
