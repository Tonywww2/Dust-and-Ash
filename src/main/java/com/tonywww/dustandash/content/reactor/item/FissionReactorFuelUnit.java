package com.tonywww.dustandash.content.reactor.item;

import com.tonywww.dustandash.content.reactor.rules.FuelTraits;
import com.tonywww.dustandash.content.reactor.rules.ReactorBalance;
import com.tonywww.dustandash.platform.item.PlatformItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Fuel for all fuel cells of a reactor. It wears out with their activity. */
public class FissionReactorFuelUnit extends PlatformItem {
    private final FuelTraits traits;

    public FissionReactorFuelUnit(Properties properties, FuelTraits traits) {
        super(properties);
        this.traits = traits;
    }

    public FuelTraits getTraits() {
        return traits;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable Level level, List<Component> lines) {
        addLine(lines, "maxDurability", String.valueOf(stack.getMaxDamage()));
        addLine(lines, "heatOutput", percent(traits.heat()));
        addLine(lines, "neutronOutput", percent(traits.neutrons()));
        addLine(lines, "idealTemperature", Math.round(ReactorBalance.idealDegrees(traits)) + " ℃");
    }

    static void addLine(List<Component> lines, String name, String value) {
        lines.add(Component.translatable("tooltip.dustandash." + name));
        lines.add(Component.literal(value));
    }

    static String percent(double value) {
        return Math.round(value * 100) + "%";
    }
}
