package com.tonywww.dustandash.content.reactor.item;

import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.regex.Pattern;

/**
 * The neutrons an item has absorbed outside a bombardment chamber, which counts them: in the ray of a weapon, or in the days when the
 * reactor's controller filled items one by one. Even older versions also wrote the amount into the item's description.
 */
public final class ItemNeutrons {
    public static final String TAG = "neutron";
    /** How many an item could absorb. */
    public static final int MOST = 1280;

    private static final Pattern LEGACY_LORE = Pattern.compile("\\{\"text\":\"Neutron: \\d+/1280\"}");

    private ItemNeutrons() {
    }

    public static int get(ItemStack stack) {
        CompoundTag tag = PlatformItemData.read(stack);
        return tag == null ? 0 : Math.max(0, Math.min(MOST, PlatformNbt.getInt(tag, TAG)));
    }

    public static void set(ItemStack stack, int neutrons) {
        CompoundTag tag = PlatformItemData.getOrCreate(stack);
        tag.putInt(TAG, Math.max(0, Math.min(MOST, neutrons)));
        PlatformItemData.write(stack, tag);
    }

    public static boolean isFull(ItemStack stack) {
        return get(stack) >= MOST;
    }

    public static boolean isPresent(ItemStack stack) {
        CompoundTag tag = PlatformItemData.read(stack);
        return tag != null && PlatformNbt.hasInt(tag, TAG);
    }

    public static boolean isLegacyLoreText(String text) {
        return text.matches("Neutron: \\d+/" + MOST);
    }

    public static int getLegacyLoreCount(ItemStack stack) {
        CompoundTag tag = PlatformItemData.read(stack);
        if (tag == null || !PlatformNbt.hasCompound(tag, "display")
                || !(PlatformNbt.getCompound(tag, "display").get("Lore") instanceof ListTag lore)) {
            return 0;
        }
        return (int) lore.stream().filter(ItemNeutrons::isLegacyLore).count();
    }

    private static boolean isLegacyLore(Tag line) {
        String text = PlatformNbt.text(line);
        return text != null && LEGACY_LORE.matcher(text).matches();
    }
}
