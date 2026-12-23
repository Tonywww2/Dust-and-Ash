package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.FissionReactorControllerContainerMenu;
import com.tonywww.dustandash.content.reactor.FissionReactorControllerEntity;
import com.tonywww.dustandash.content.reactor.simulation.NeutronContainerUpdater;
import com.tonywww.dustandash.content.reactor.simulation.ReactorOperatingState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureIssue;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Looks like a terminal: three bars, a column of numbers and below them what the reactor does or what it lacks. */
public class FissionReactorControllerScreen extends PlatformScreen<FissionReactorControllerContainerMenu> {
    private static final String TEXTURE = "textures/gui/fission_reactor_controller_gui.png";
    private static final String KEY = "screen.dustandash.fission_reactor_controller";
    private static final int GUI_WIDTH = 197;
    private static final int GUI_HEIGHT = 198;
    private static final int BAR_WIDTH = 116;

    private static final int TEXT = 0xB9E6BC;
    private static final int TEXT_BRIGHT = 0xD9F5CD;
    private static final int TEXT_DIM = 0x71977A;
    private static final int HEAT = 0xFFD07158;
    private static final int NEUTRON = 0xFFD0C05C;
    private static final int ENERGY = 0xFF62B99A;
    private static final int WARNING = 0xD5BC63;
    private static final int ERROR = 0xDD6A59;
    private static final int TRACK = 0xFF0B100D;

    public FissionReactorControllerScreen(FissionReactorControllerContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GUI_WIDTH, GUI_HEIGHT);
        this.titleLabelX = 7;
        this.titleLabelY = 4;
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, GUI_WIDTH, GUI_HEIGHT);
        drawBar(canvas, leftPos + 9, topPos + 28, menu.getHeat(), FissionReactorControllerEntity.MAX_HEAT, HEAT);
        drawBar(canvas, leftPos + 9, topPos + 45, menu.getNeutron(), FissionReactorControllerEntity.MAX_NEUTRON, NEUTRON);
        drawBar(canvas, leftPos + 9, topPos + 62, menu.getEnergy(), FissionReactorControllerEntity.MAX_ENERGY, ENERGY);
    }

    private static void drawBar(Canvas canvas, int x, int y, int value, int maximum, int color) {
        canvas.fill(x, y, x + BAR_WIDTH, y + 4, TRACK);
        int filled = Math.max(0, Math.min((int) Math.round(BAR_WIDTH * (value / (double) maximum)), BAR_WIDTH));
        if (filled > 0) {
            canvas.fill(x, y, x + filled, y + 4, color);
        }
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        canvas.text(Component.literal("> ").append(title), titleLabelX, titleLabelY, TEXT_BRIGHT);
        drawRightAligned(canvas, Component.translatable(KEY + ".status_short." + stateName()), 190, 4, stateColor());

        drawMeterLabel(canvas, "_heat", menu.getHeat(), FissionReactorControllerEntity.MAX_HEAT, 18);
        drawMeterLabel(canvas, "_neutron", menu.getNeutron(), FissionReactorControllerEntity.MAX_NEUTRON, 35);
        drawMeterLabel(canvas, "_energy", menu.getEnergy(), FissionReactorControllerEntity.MAX_ENERGY, 52);

        drawStat(canvas, "efficiency", String.valueOf(menu.getEfficiency()), 18);
        drawStat(canvas, "fuel", String.valueOf(menu.getFuelCellCount()), 27);
        drawStat(canvas, "cooling", String.valueOf(menu.getCoolingCellCount()), 36);
        drawStat(canvas, "radius", String.valueOf(menu.getRadius()), 45);
        drawStat(canvas, "height", String.valueOf(menu.getHeight()), 54);
        drawStat(canvas, "rate", formatCompact(menu.getEnergyGenerationRate()), 63);

        drawFitted(canvas, Component.translatable(KEY + ".status_prefix").append(state()), 8, 79, 181, stateColor());
        drawFitted(canvas, diagnosis(), 29, 92, 160, TEXT);
        drawFitted(canvas, neutronSlot(), 29, 102, 160, neutronSlotColor());
    }

    private static void drawMeterLabel(Canvas canvas, String keySuffix, int value, int maximum, int y) {
        canvas.text(Component.translatable(KEY + keySuffix), 8, y, TEXT_DIM);
        drawRightAligned(canvas, Component.literal(formatCompact(value) + " / " + formatCompact(maximum)), 125, y, TEXT_BRIGHT);
    }

    private static void drawStat(Canvas canvas, String name, String value, int y) {
        drawFitted(canvas, Component.translatable(KEY + ".stat." + name), 132, y, 37, TEXT_DIM);
        drawRightAligned(canvas, Component.literal(value), 189, y, TEXT_BRIGHT);
    }

    private static void drawRightAligned(Canvas canvas, Component text, int right, int y, int color) {
        canvas.text(text, right - canvas.width(text), y, color);
    }

    /** Makes the text smaller if it is too wide. */
    private static void drawFitted(Canvas canvas, Component text, int x, int y, int maximumWidth, int color) {
        int width = canvas.width(text);
        if (width <= maximumWidth) {
            canvas.text(text, x, y, color);
        } else {
            canvas.scaled(x, y, maximumWidth / (float) width, () -> canvas.text(text, 0, 0, color));
        }
    }

    private String stateName() {
        return menu.getOperatingState().name().toLowerCase(Locale.ROOT);
    }

    private Component state() {
        return Component.translatable(KEY + ".status." + stateName());
    }

    private int stateColor() {
        return switch (menu.getOperatingState()) {
            case MALFORMED -> ERROR;
            case MISSING_INTERFACE, MISSING_FUEL_CELL, WAITING_FOR_FUEL, COOLING_DOWN -> WARNING;
            case RUNNING -> ENERGY;
            case SCANNING -> TEXT_DIM;
        };
    }

    /** What is wrong with the structure, or what the state means. */
    private Component diagnosis() {
        ReactorStructureIssue issue = menu.getStructureIssue();
        if (issue != ReactorStructureIssue.NONE) {
            String key = KEY + ".issue." + issue.name().toLowerCase(Locale.ROOT);
            return hasProblemPos(issue) ? withProblemPos(key) : Component.translatable(key);
        }
        ReactorOperatingState state = menu.getOperatingState();
        if (state == ReactorOperatingState.MISSING_INTERFACE) {
            return withProblemPos(KEY + ".detail.missing_interface");
        }
        return Component.translatable(KEY + ".detail." + (state == ReactorOperatingState.MALFORMED ? "scanning" : stateName()));
    }

    private static boolean hasProblemPos(ReactorStructureIssue issue) {
        return issue == ReactorStructureIssue.INVALID_CASING || issue == ReactorStructureIssue.INVALID_WALL;
    }

    private Component withProblemPos(String key) {
        BlockPos pos = menu.getProblemPos();
        return Component.translatable(key, pos.getX(), pos.getY(), pos.getZ());
    }

    private Component neutronSlot() {
        String key = KEY + ".neutron_slot.";
        return switch (menu.getNeutronSlotState()) {
            case EMPTY -> Component.translatable(key + "empty");
            case INVALID_ITEM -> Component.translatable(key + "invalid_item");
            case WAITING_FOR_NEUTRONS -> Component.translatable(key + "waiting");
            case ABSORBING -> withNeutrons(key + "absorbing");
            case FULL -> withNeutrons(key + "full");
        };
    }

    private Component withNeutrons(String key) {
        return Component.translatable(key, NeutronContainerUpdater.getNeutron(menu.getNeutronContainer()), NeutronContainerUpdater.MAX_NEUTRON);
    }

    private int neutronSlotColor() {
        return switch (menu.getNeutronSlotState()) {
            case INVALID_ITEM -> ERROR;
            case WAITING_FOR_NEUTRONS -> WARNING;
            case ABSORBING, FULL -> NEUTRON;
            case EMPTY -> TEXT_DIM;
        };
    }

    @Override
    protected void drawOverlay(Canvas canvas, int mouseX, int mouseY) {
        if (isHovering(5, 77, 187, 35, mouseX, mouseY) && !isHovering(7, 92, 18, 18, mouseX, mouseY)) {
            canvas.tooltip(diagnosisTooltip(), mouseX, mouseY);
        } else if (isHovering(8, 18, 118, 15, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "heat", menu.getHeat(), FissionReactorControllerEntity.MAX_HEAT);
        } else if (isHovering(8, 35, 118, 15, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "neutron", menu.getNeutron(), FissionReactorControllerEntity.MAX_NEUTRON);
        } else if (isHovering(8, 52, 118, 15, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "energy", menu.getEnergy(), FissionReactorControllerEntity.MAX_ENERGY);
        } else if (isHovering(130, 62, 62, 10, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "rate", menu.getEnergyGenerationRate());
        }
    }

    private static void drawTelemetry(Canvas canvas, int mouseX, int mouseY, String name, Object... values) {
        canvas.tooltip(List.of(Component.translatable(KEY + ".telemetry." + name, values)), mouseX, mouseY);
    }

    private List<Component> diagnosisTooltip() {
        List<Component> lines = new ArrayList<>();
        lines.add(state());
        lines.add(diagnosis());
        if (hasProblemPos(menu.getStructureIssue())) {
            BlockPos problem = menu.getProblemPos();
            var level = Minecraft.getInstance().level;
            if (level != null) {
                lines.add(Component.translatable(KEY + ".issue.current_block", level.getBlockState(problem).getBlock().getName()));
            }
            BlockPos relative = problem.subtract(menu.getControllerPos());
            lines.add(Component.translatable(KEY + ".issue.relative", relative.getX(), relative.getY(), relative.getZ()));
        }
        lines.add(neutronSlot());
        return lines;
    }

    private static String formatCompact(int value) {
        long magnitude = Math.abs((long) value);
        if (magnitude >= 1_000_000_000L) {
            return String.format(Locale.ROOT, "%.2fG", value / 1_000_000_000D);
        }
        if (magnitude >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.2fM", value / 1_000_000D);
        }
        if (magnitude >= 1_000L) {
            return String.format(Locale.ROOT, "%.1fk", value / 1_000D);
        }
        return String.valueOf(value);
    }
}
