package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.api.RiteApi;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import com.tonywww.dustandash.platform.level.PlatformLevelEvents;
import com.tonywww.dustandash.platform.player.PlatformPlayerEvents;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The rituals in one world. They keep every block they take in a file of their own, which is written before the block is gone: the
 * game saves its chunks whenever it likes, and nothing may be lost if it stops in between.
 */
public final class Rites {
    /** Lies where the ground was too low or not firm, as long as the ritual lasts. */
    public static final Supplier<Block> SETTLED_DUST = PlatformRegistry.blockWithoutItem("settled_dust", Block::new,
        () -> PlatformBlocks.copy(Blocks.SAND).mapColor(MapColor.COLOR_LIGHT_GRAY).noLootTable());

    /** What crying obsidian and dust source become once a ritual has begun, with all that is between them. Only the ritual draws it. */
    public static final Supplier<Block> ALTAR = PlatformRegistry.blockWithoutItem("rite_altar", Block::new,
        () -> PlatformBlocks.immovable(PlatformBlocks.copy(Blocks.CRYING_OBSIDIAN)).strength(4, 1200).noOcclusion().noLootTable());

    /** Two altars have to be this far away from each other, so that neither takes what belongs to the other. */
    private static final double APART = 40;
    private static final String TOO_CLOSE = "message.dustandash.rite.too_close";
    private static final Map<ServerLevel, Rites> ALL = new HashMap<>();
    private final ServerLevel level;
    private final Path file;
    private final List<Rite> rites = new ArrayList<>();

    private Rites(ServerLevel level) {
        this.level = level;
        this.file = level.getServer().getWorldPath(LevelResource.ROOT).resolve(ModInfo.MOD_ID).resolve("rites").resolve(name(level.dimension()));
        load();
    }

    static void bootstrap() {
        PlatformPlayerEvents.onBlockPlaced((player, pos) -> of(player).begin(pos, player));
        PlatformPlayerEvents.onUseOnBlock((player, hand, hit) -> {
            Rite rite = of(player).around(player.blockPosition());
            return rite != null && rite.use(player, player.getItemInHand(hand), hit);
        });
        PlatformLevelEvents.onTickEnd(level -> of(level).tick());
        PlatformLevelEvents.onSave(level -> of(level).worldSaved());
        PlatformLevelEvents.onUnload(Rites::unload);
    }

    /** The world is gone. When it comes back everything goes on as it is written in the file. */
    public static void unload(ServerLevel level) {
        Rites rites = ALL.remove(level);
        if (rites != null) {
            rites.close();
        }
    }

    public static Rites of(ServerLevel level) {
        return ALL.computeIfAbsent(level, Rites::new);
    }

    static Rites of(ServerPlayer player) {
        return of((ServerLevel) player.level());
    }

    /** The file of a world: its own full name, as folders. */
    private static String name(ResourceKey<?> dimension) {
        // It ends with "/ namespace:path]" on every version.
        String name = dimension.toString();
        return name.substring(name.lastIndexOf(' ') + 1, name.length() - 1).replace(':', '/') + ".dat";
    }

    // What happens

    private void tick() {
        // Whoever writes a data pack learns at once what is wrong with it.
        RiteRules.of(level.getServer());
        List.copyOf(rites).forEach(Rite::tickIfLoaded);
    }

    /** Begins a ritual if the block that a player has put down is a part of an altar. */
    public void begin(BlockPos pos, ServerPlayer player) {
        RiteRules rules = RiteRules.of(level.getServer());
        for (int below = 0; below <= RiteState.SOURCE_REACH; below++) {
            BlockPos altar = pos.below(below);
            int height = rules == null ? 0 : sourceAbove(altar, rules);
            if (height > 0) {
                begin(altar, height, player, rules);
                return;
            }
        }
    }

    /** How far above an altar the source is; 0 if one of the two is missing. */
    int sourceAbove(BlockPos altar, RiteRules rules) {
        if (!RiteRules.is(level.getBlockState(altar), rules.altar())) {
            return 0;
        }
        for (int height = 1; height <= RiteState.SOURCE_REACH; height++) {
            if (RiteRules.is(level.getBlockState(altar.above(height)), rules.source())) {
                return height;
            }
        }
        return 0;
    }

    /** The same with rules that no data pack needs to have. */
    public void begin(BlockPos altar, int height, ServerPlayer player, RiteRules rules) {
        if (at(altar) != null) {
            return;
        }
        if (!BossConfig.FIGHT.canBeSummonedIn(level)) {
            PlatformPlayers.showOverlayMessage(player, Component.translatable(BossEntity.NOT_HERE, BossEntities.AVATAR_OF_AZATHOTH.get().getDescription()));
            return;
        }
        if (rites.stream().anyMatch(rite -> !rite.isOver() && rite.altar().distSqr(altar) < APART * APART)) {
            PlatformPlayers.showOverlayMessage(player, Component.translatable(TOO_CLOSE));
            return;
        }
        if (!RiteApi.mayBegin(level, altar, player)) {
            return;
        }
        Rite rite = new Rite(this, altar, rules, new RiteState(height, rules.needs()));
        rites.add(rite);
        save();
        RiteApi.tell(listener -> listener.begun(rite));
    }

    /** The ritual at an altar, unless it is over. */
    @Nullable
    public Rite at(BlockPos altar) {
        return rites.stream().filter(rite -> !rite.isOver() && rite.altar().equals(altar)).findFirst().orElse(null);
    }

    @Nullable
    private Rite around(BlockPos pos) {
        return rites.stream().filter(rite -> !rite.isOver() && rite.altar().distSqr(pos) < APART * APART / 4).findFirst().orElse(null);
    }

    void bleed(ServerPlayer player) {
        Rite rite = around(player.blockPosition());
        if (rite != null) {
            rite.bleed(player);
        }
    }

    ServerLevel level() {
        return level;
    }

    // The file

    /** @return whether everything is on the disk; if not, nothing may be taken */
    boolean save() {
        try {
            CompoundTag tag = new CompoundTag();
            ListTag list = new ListTag();
            rites.forEach(rite -> list.add(rite.save()));
            tag.put("Rites", list);
            PlatformNbt.write(file, tag);
            return true;
        } catch (IOException exception) {
            ModInfo.LOGGER.error("Could not save the rituals to {}", file, exception);
            return false;
        }
    }

    private void load() {
        try {
            CompoundTag tag = PlatformNbt.read(file);
            if (tag != null) {
                ListTag list = PlatformNbt.getList(tag, "Rites");
                for (int i = 0; i < list.size(); i++) {
                    rites.add(Rite.load(this, PlatformNbt.getCompound(list, i)));
                }
            }
        } catch (IOException | RuntimeException exception) {
            // It is the only place that knows where the blocks belong, so it must not be written over.
            Path kept = file.resolveSibling(file.getFileName() + ".unreadable");
            ModInfo.LOGGER.error("Could not read the rituals, their file is now {}", kept, exception);
            if (!file.toFile().renameTo(kept.toFile())) {
                ModInfo.LOGGER.error("{} could not be renamed", file);
            }
            rites.clear();
        }
    }

    private void worldSaved() {
        if (!rites.isEmpty()) {
            rites.removeIf(Rite::mayBeForgotten);
            save();
        }
    }

    /** The world is on the disk as a whole, so what is back is back. */
    private void close() {
        if (rites.removeIf(Rite::isOver)) {
            save();
        }
    }
}
