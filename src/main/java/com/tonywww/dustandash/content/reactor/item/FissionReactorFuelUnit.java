package com.tonywww.dustandash.content.reactor.item;

import com.tonywww.dustandash.platform.item.PlatformItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Fuel for all fuel cells of a reactor. It wears out by one per cell and working cycle. */
public class FissionReactorFuelUnit extends PlatformItem {
    private final double baseHeatRate;
    private final double baseNeutronRate;
    private final double idealHeat;

    /** Heat and neutrons are per fuel cell; at {@code idealHeat} the reactor is most efficient. */
    public FissionReactorFuelUnit(Properties properties, double baseHeatRate, double baseNeutronRate, double idealHeat) {
        super(properties);
        this.baseHeatRate = baseHeatRate;
        this.baseNeutronRate = baseNeutronRate;
        this.idealHeat = idealHeat;
    }

    public double getBaseHeatRate() {
        return baseHeatRate;
    }

    public double getBaseNeutronRate() {
        return baseNeutronRate;
    }

    public double getIdealHeat() {
        return idealHeat;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable Level level, List<Component> lines) {
        lines.add(Component.translatable("tooltip.dustandash.maxDurability"));
        lines.add(Component.literal(String.valueOf(stack.getMaxDamage())));
        lines.add(Component.translatable("tooltip.dustandash.baseHeatRate"));
        lines.add(Component.literal(String.valueOf(baseHeatRate)));
        lines.add(Component.translatable("tooltip.dustandash.baseNeutronRate"));
        lines.add(Component.literal(String.valueOf(baseNeutronRate)));
        lines.add(Component.translatable("tooltip.dustandash.idealHeat"));
        lines.add(Component.literal(String.valueOf(idealHeat)));
    }
}
