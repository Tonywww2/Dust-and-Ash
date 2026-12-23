package com.tonywww.dustandash.content.reactor.simulation;

import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.regex.Pattern;

/**
 * The neutrons an item has absorbed. Old versions also wrote the amount into the item's description; those lines are removed
 * when the item goes into a reactor again.
 */
public final class NeutronContainerUpdater {
    public static final String NEUTRON_TAG = "neutron";
    public static final int MAX_NEUTRON = 1280;

    private static final Pattern LEGACY_LORE = Pattern.compile("\\{\"text\":\"Neutron: \\d+/1280\"}");

    private NeutronContainerUpdater() {
    }

    public static int getNeutron(ItemStack stack) {
        CompoundTag tag = PlatformItemData.read(stack);
        return tag == null ? 0 : Math.max(0, Math.min(MAX_NEUTRON, PlatformNbt.getInt(tag, NEUTRON_TAG)));
    }

    public static boolean isFull(ItemStack stack) {
        return getNeutron(stack) >= MAX_NEUTRON;
    }

    public static boolean hasNeutronData(ItemStack stack) {
        CompoundTag tag = PlatformItemData.read(stack);
        return tag != null && PlatformNbt.hasInt(tag, NEUTRON_TAG);
    }

    public static boolean isLegacyLoreText(String text) {
        return text.matches("Neutron: \\d+/" + MAX_NEUTRON);
    }

    public static int getLegacyLoreCount(ItemStack stack) {
        CompoundTag tag = PlatformItemData.read(stack);
        if (tag == null || !PlatformNbt.hasCompound(tag, "display")
                || !(PlatformNbt.getCompound(tag, "display").get("Lore") instanceof ListTag lore)) {
            return 0;
        }
        return (int) lore.stream().filter(NeutronContainerUpdater::isLegacyLore).count();
    }

    private static boolean isLegacyLore(Tag line) {
        String text = PlatformNbt.text(line);
        return text != null && LEGACY_LORE.matcher(text).matches();
    }

    /** Adds one neutron unless the item is full, and cleans the item's data up. */
    public static UpdateResult absorbOne(ItemStack stack) {
        CompoundTag tag = PlatformItemData.getOrCreate(stack);
        boolean changed = removeLegacyLore(tag);
        int current = getNeutron(stack);
        if (!PlatformNbt.hasInt(tag, NEUTRON_TAG) || PlatformNbt.getInt(tag, NEUTRON_TAG) != current) {
            tag.putInt(NEUTRON_TAG, current);
            changed = true;
        }
        if (current >= MAX_NEUTRON) {
            if (changed) {
                PlatformItemData.write(stack, tag);
            }
            return changed ? UpdateResult.MIGRATED : UpdateResult.NONE;
        }
        tag.putInt(NEUTRON_TAG, current + 1);
        PlatformItemData.write(stack, tag);
        return UpdateResult.ABSORBED;
    }

    private static boolean removeLegacyLore(CompoundTag tag) {
        if (!PlatformNbt.hasCompound(tag, "display")) {
            return false;
        }
        CompoundTag display = PlatformNbt.getCompound(tag, "display");
        if (!(display.get("Lore") instanceof ListTag lore)) {
            return false;
        }
        boolean changed = lore.removeIf(NeutronContainerUpdater::isLegacyLore);
        if (lore.isEmpty()) {
            display.remove("Lore");
        }
        if (display.isEmpty()) {
            tag.remove("display");
        }
        return changed;
    }

    public enum UpdateResult {
        NONE(false, false),
        MIGRATED(true, false),
        ABSORBED(true, true);

        private final boolean changed;
        private final boolean absorbed;

        UpdateResult(boolean changed, boolean absorbed) {
            this.changed = changed;
            this.absorbed = absorbed;
        }

        public boolean changed() {
            return this.changed;
        }

        public boolean absorbed() {
            return this.absorbed;
        }
    }
}
