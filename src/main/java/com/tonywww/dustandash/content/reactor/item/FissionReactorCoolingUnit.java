package com.tonywww.dustandash.content.reactor.item;

import com.tonywww.dustandash.platform.item.PlatformItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Coolant for all cooling cells of a reactor. It wears out with the heat they carry away. */
public class FissionReactorCoolingUnit extends PlatformItem {
    private final double strength;

    /** Basic coolant has the strength 1. */
    public FissionReactorCoolingUnit(Properties properties, double strength) {
        super(properties);
        this.strength = strength;
    }

    public double getStrength() {
        return strength;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable Level level, List<Component> lines) {
        FissionReactorFuelUnit.addLine(lines, "maxDurability", String.valueOf(stack.getMaxDamage()));
        FissionReactorFuelUnit.addLine(lines, "coolingStrength", FissionReactorFuelUnit.percent(strength));
    }
}
