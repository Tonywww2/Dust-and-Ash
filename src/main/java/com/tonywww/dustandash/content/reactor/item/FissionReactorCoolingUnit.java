package com.tonywww.dustandash.content.reactor.item;

import com.tonywww.dustandash.platform.item.PlatformItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Coolant for all cooling cells of a reactor. It wears out by one per cell and working cycle. */
public class FissionReactorCoolingUnit extends PlatformItem {
    private final double baseCoolingRate;

    public FissionReactorCoolingUnit(Properties properties, double baseCoolingRate) {
        super(properties);
        this.baseCoolingRate = baseCoolingRate;
    }

    public double getBaseCoolingRate() {
        return baseCoolingRate;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable Level level, List<Component> lines) {
        lines.add(Component.translatable("tooltip.dustandash.maxDurability"));
        lines.add(Component.literal(String.valueOf(stack.getMaxDamage())));
        lines.add(Component.translatable("tooltip.dustandash.baseCoolingRate"));
        lines.add(Component.literal(String.valueOf(baseCoolingRate)));
    }
}
