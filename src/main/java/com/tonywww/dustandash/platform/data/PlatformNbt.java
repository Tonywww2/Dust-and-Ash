package com.tonywww.dustandash.platform.data;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
//? if neoforge {
/*import net.minecraft.nbt.NbtAccounter;
*///?}
//? if >=26.1 {
/*import net.minecraft.core.UUIDUtil;
*///?}

/**
 * Reading of NBT compounds. Missing or wrongly typed values give zero, false or an empty value on every node, as the
 * getters of {@link CompoundTag} did before they returned optionals. Writing uses the compound itself.
 */
public final class PlatformNbt {
    private PlatformNbt() {
    }

    /** What {@link #write} wrote; null if there is no such file. */
    @Nullable
    public static CompoundTag read(Path file) throws IOException {
        if (!Files.exists(file)) {
            return null;
        }
        try (InputStream stream = Files.newInputStream(file)) {
            //? if forge {
            return NbtIo.readCompressed(stream);
            //?} else {
            /*return NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
            *///?}
        }
    }

    /** Writes a whole file. Whatever happens on the way, either the old file or the new one is there afterwards. */
    public static void write(Path file, CompoundTag tag) throws IOException {
        Files.createDirectories(file.getParent());
        Path next = file.resolveSibling(file.getFileName() + ".next");
        try (OutputStream stream = Files.newOutputStream(next)) {
            NbtIo.writeCompressed(tag, stream);
        }
        Files.move(next, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** What {@link NbtUtils#writeBlockState} wrote, be it in an older version of the game; air if there is no such block any more. */
    public static BlockState getBlockState(CompoundTag tag, Level level) {
        //? if >=26.4 {
        /*if (tag.contains("Name")) {
            CompoundTag renamed = new CompoundTag();
            renamed.put("id", tag.get("Name"));
            if (tag.contains("Properties")) {
                renamed.put("properties", tag.get("Properties"));
            }
            tag = renamed;
        }
        *///?}
        return NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK), tag);
    }

    //? if >=26.1 {
    /*public static int getInt(CompoundTag tag, String key) { return tag.getIntOr(key, 0); }
    public static long getLong(CompoundTag tag, String key) { return tag.getLongOr(key, 0L); }
    public static float getFloat(CompoundTag tag, String key) { return tag.getFloatOr(key, 0F); }
    public static double getDouble(CompoundTag tag, String key) { return tag.getDoubleOr(key, 0D); }
    public static boolean getBoolean(CompoundTag tag, String key) { return tag.getBooleanOr(key, false); }
    public static String getString(CompoundTag tag, String key) { return tag.getStringOr(key, ""); }
    public static int[] getIntArray(CompoundTag tag, String key) { return tag.getIntArray(key).orElseGet(() -> new int[0]); }
    public static long[] getLongArray(CompoundTag tag, String key) { return tag.getLongArray(key).orElseGet(() -> new long[0]); }
    public static CompoundTag getCompound(CompoundTag tag, String key) { return tag.getCompoundOrEmpty(key); }
    public static boolean hasCompound(CompoundTag tag, String key) { return tag.getCompound(key).isPresent(); }
    public static boolean hasInt(CompoundTag tag, String key) { return tag.get(key) instanceof net.minecraft.nbt.IntTag; }
    public static ListTag getList(CompoundTag tag, String key) { return tag.getListOrEmpty(key); }
    public static CompoundTag getCompound(ListTag list, int index) { return list.getCompoundOrEmpty(index); }
    public static List<String> keys(CompoundTag tag) { return List.copyOf(tag.keySet()); }

    @Nullable
    public static UUID getUuid(CompoundTag tag, String key) { return tag.read(key, UUIDUtil.CODEC).orElse(null); }
    public static void putUuid(CompoundTag tag, String key, UUID value) { tag.store(key, UUIDUtil.CODEC, value); }

    /^* Text of a string tag, or null for any other tag. ^/
    @Nullable
    public static String text(Tag tag) { return tag.asString().orElse(null); }
    *///?} else {
    public static int getInt(CompoundTag tag, String key) { return tag.getInt(key); }
    public static long getLong(CompoundTag tag, String key) { return tag.getLong(key); }
    public static float getFloat(CompoundTag tag, String key) { return tag.getFloat(key); }
    public static double getDouble(CompoundTag tag, String key) { return tag.getDouble(key); }
    public static boolean getBoolean(CompoundTag tag, String key) { return tag.getBoolean(key); }
    public static String getString(CompoundTag tag, String key) { return tag.getString(key); }
    public static int[] getIntArray(CompoundTag tag, String key) { return tag.getIntArray(key); }
    public static long[] getLongArray(CompoundTag tag, String key) { return tag.getLongArray(key); }
    public static CompoundTag getCompound(CompoundTag tag, String key) { return tag.getCompound(key); }
    public static boolean hasCompound(CompoundTag tag, String key) { return tag.contains(key, Tag.TAG_COMPOUND); }
    public static boolean hasInt(CompoundTag tag, String key) { return tag.contains(key, Tag.TAG_INT); }
    public static ListTag getList(CompoundTag tag, String key) { return tag.getList(key, Tag.TAG_COMPOUND); }
    public static CompoundTag getCompound(ListTag list, int index) { return list.getCompound(index); }
    public static List<String> keys(CompoundTag tag) { return List.copyOf(tag.getAllKeys()); }

    @Nullable
    public static UUID getUuid(CompoundTag tag, String key) { return tag.hasUUID(key) ? tag.getUUID(key) : null; }
    public static void putUuid(CompoundTag tag, String key, UUID value) { tag.putUUID(key, value); }

    /** Text of a string tag, or {@code null} for any other tag. */
    @Nullable
    public static String text(Tag tag) { return tag.getId() == Tag.TAG_STRING ? tag.getAsString() : null; }
    //?}
}
