package com.tonywww.dustandash.content.reactor.ray;

import com.tonywww.dustandash.content.reactor.beam.ContainerGrade;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** What a {@link NeutronRayGun} keeps in its stack: neutrons, when they were counted last, and the plugins. */
final class GunData {
    private static final String NEUTRONS = "ray_neutrons";
    private static final String TIME = "ray_time";
    private static final String PLUGINS = "ray_plugins";
    private static final String SEPARATOR = ",";

    private GunData() {
    }

    /** What is left of the neutrons at the time {@code now}. */
    static int neutrons(ItemStack stack, long now) {
        CompoundTag tag = PlatformItemData.read(stack);
        if (tag == null) {
            return 0;
        }
        int neutrons = Math.max(0, PlatformNbt.getInt(tag, NEUTRONS));
        return neutrons - (int) Math.round(neutrons * grade(plugins(tag)).decay(now - PlatformNbt.getLong(tag, TIME)));
    }

    static void setNeutrons(ItemStack stack, int neutrons, long now) {
        CompoundTag tag = PlatformItemData.getOrCreate(stack);
        tag.putInt(NEUTRONS, Math.max(0, neutrons));
        tag.putLong(TIME, now);
        PlatformItemData.write(stack, tag);
    }

    static List<GunPlugin.Kind> plugins(ItemStack stack) {
        CompoundTag tag = PlatformItemData.read(stack);
        return tag == null ? List.of() : plugins(tag);
    }

    private static List<GunPlugin.Kind> plugins(CompoundTag tag) {
        List<GunPlugin.Kind> plugins = new ArrayList<>();
        for (String name : PlatformNbt.getString(tag, PLUGINS).split(SEPARATOR)) {
            for (GunPlugin.Kind kind : GunPlugin.Kind.values()) {
                if (kind.name().equals(name)) {
                    plugins.add(kind);
                }
            }
        }
        return plugins;
    }

    /** The plugins decide how fast neutrons decay, so those that are there are counted before. */
    static void setPlugins(ItemStack stack, List<GunPlugin.Kind> plugins, long now) {
        setNeutrons(stack, neutrons(stack, now), now);
        CompoundTag tag = PlatformItemData.getOrCreate(stack);
        tag.putString(PLUGINS, plugins.stream().map(Enum::name).collect(Collectors.joining(SEPARATOR)));
        PlatformItemData.write(stack, tag);
    }

    private static ContainerGrade grade(List<GunPlugin.Kind> plugins) {
        return plugins.contains(GunPlugin.Kind.VOID_CELL) ? ContainerGrade.VOID
            : plugins.contains(GunPlugin.Kind.LIGHT_CELL) ? ContainerGrade.LIGHT : ContainerGrade.PLAIN;
    }
}
