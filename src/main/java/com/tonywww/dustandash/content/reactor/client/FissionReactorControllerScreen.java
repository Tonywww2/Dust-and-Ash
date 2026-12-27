package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.FissionReactorControllerContainerMenu;
import com.tonywww.dustandash.content.reactor.FissionReactorControllerEntity;
import com.tonywww.dustandash.content.reactor.rules.ReactorBalance;
import com.tonywww.dustandash.content.reactor.simulation.ReactorOperatingState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureIssue;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformButton;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.tonywww.dustandash.content.reactor.client.Terminal.ENERGY;
import static com.tonywww.dustandash.content.reactor.client.Terminal.ERROR;
import static com.tonywww.dustandash.content.reactor.client.Terminal.NEUTRON;
import static com.tonywww.dustandash.content.reactor.client.Terminal.TEXT;
import static com.tonywww.dustandash.content.reactor.client.Terminal.TEXT_BRIGHT;
import static com.tonywww.dustandash.content.reactor.client.Terminal.TEXT_DIM;
import static com.tonywww.dustandash.content.reactor.client.Terminal.WARNING;
import static com.tonywww.dustandash.content.reactor.client.Terminal.compact;
import static com.tonywww.dustandash.content.reactor.client.Terminal.drawFitted;
import static com.tonywww.dustandash.content.reactor.client.Terminal.drawRightAligned;
import static com.tonywww.dustandash.content.reactor.client.Terminal.drawTitle;

/** Three bars, a column of numbers with the control rods, and below them what the reactor does or what it lacks. */
public class FissionReactorControllerScreen extends PlatformScreen<FissionReactorControllerContainerMenu> {
    private static final String TEXTURE = "textures/gui/fission_reactor_controller_gui.png";
    private static final String KEY = "screen.dustandash.fission_reactor_controller";
    private static final int GUI_WIDTH = 197;
    private static final int GUI_HEIGHT = 198;
    private static final int BAR_WIDTH = 116;
    private static final int PULL_X = 161;
    private static final int PUSH_X = 183;
    private static final int RODS_Y = 62;

    public FissionReactorControllerScreen(FissionReactorControllerContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GUI_WIDTH, GUI_HEIGHT);
        this.titleLabelX = 7;
        this.titleLabelY = 4;
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, GUI_WIDTH, GUI_HEIGHT);
        Terminal.drawTemperature(canvas, leftPos + 9, topPos + 28, BAR_WIDTH, temperature());
        Terminal.drawBar(canvas, leftPos + 9, topPos + 45, BAR_WIDTH, menu.getEfficiency() / 100D, NEUTRON);
        Terminal.drawBar(canvas, leftPos + 9, topPos + 62, BAR_WIDTH, menu.getEnergy() / (double) FissionReactorControllerEntity.MAX_ENERGY, ENERGY);
    }

    /** In ideal temperatures of the fuel. */
    private double temperature() {
        return menu.getTemperature() / (double) Math.max(1, menu.getIdealTemperature());
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new RodButton(PULL_X, FissionReactorControllerContainerMenu.PULL_RODS, -1));
        addRenderableWidget(new RodButton(PUSH_X, FissionReactorControllerContainerMenu.PUSH_RODS, 1));
    }

    /** Pulls the control rods out or pushes them in by one step. */
    private final class RodButton extends PlatformButton {
        private final int direction;

        private RodButton(int x, int button, int direction) {
            super(leftPos + x, topPos + RODS_Y, 7, 9, Component.translatable(KEY + (direction < 0 ? ".rods.pull" : ".rods.push")), () -> click(button));
            this.direction = direction;
        }

        @Override
        protected void draw(Canvas canvas) {
            Terminal.drawArrow(canvas, getX(), getY(), direction, isPointedAt());
        }
    }

    private void click(int button) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode != null) {
            client.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        canvas.text(Component.literal("> ").append(title), titleLabelX, titleLabelY, TEXT_BRIGHT);
        drawRightAligned(canvas, Component.translatable(KEY + ".status_short." + stateName()), 183, 4, stateColor());

        drawMeterLabel(canvas, "temperature", menu.getTemperature() + " / " + menu.getIdealTemperature() + " ℃", 18);
        drawMeterLabel(canvas, "efficiency", menu.getEfficiency() + "%", 35);
        drawMeterLabel(canvas, "energy", compact(menu.getEnergy()) + " / " + compact(FissionReactorControllerEntity.MAX_ENERGY) + " FE", 52);

        drawStat(canvas, "neutrons", compact(menu.getNeutronRate()), 18);
        drawStat(canvas, "rate", compact(menu.getEnergyRate()), 27);
        drawStat(canvas, "fuel", String.valueOf(menu.getFuelCellCount()), 36);
        drawStat(canvas, "cooling", menu.getWorkingCellCount() + "/" + menu.getCoolingCellCount(), 45);
        int side = menu.getRadius() * 2 + 1;
        drawStat(canvas, "size", menu.getRadius() == 0 ? "-" : side + "×" + side + "×" + menu.getHeight(), 54);
        drawFitted(canvas, Component.translatable(KEY + ".stat.rods"), 132, RODS_Y + 1, 27, TEXT_DIM);
        Component rods = Component.literal(String.valueOf(rods()));
        canvas.text(rods, PULL_X + 15 - canvas.width(rods) / 2, RODS_Y + 1, rods() == 0 ? TEXT_BRIGHT : WARNING);

        drawFitted(canvas, Component.translatable(KEY + ".status_prefix").append(state()), 8, 79, 181, stateColor());
        drawFitted(canvas, diagnosis(), 8, 92, 181, TEXT);
        drawFitted(canvas, ports(), 8, 102, 181, portsColor());
    }

    private int rods() {
        return Math.max(menu.getSetRods(), menu.getSignalRods());
    }

    private static void drawMeterLabel(Canvas canvas, String name, String value, int y) {
        Component number = Component.literal(value);
        drawFitted(canvas, Component.translatable(KEY + ".meter." + name), 8, y, 114 - canvas.width(number), TEXT_DIM);
        drawRightAligned(canvas, number, 125, y, TEXT_BRIGHT);
    }

    private static void drawStat(Canvas canvas, String name, String value, int y) {
        drawFitted(canvas, Component.translatable(KEY + ".stat." + name), 132, y, 26, TEXT_DIM);
        drawRightAligned(canvas, Component.literal(value), 189, y, TEXT_BRIGHT);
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
            case MISSING_INTERFACE, MISSING_FUEL_CELL, WAITING_FOR_FUEL, COOLING_DOWN, SHUT_DOWN -> WARNING;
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
        if (state == ReactorOperatingState.RUNNING) {
            double temperature = temperature();
            return Component.translatable(KEY + ".detail." + (Terminal.isGood(temperature) ? "good" : temperature < 1 ? "cold" : "hot"));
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

    /** Where the neutrons go. */
    private Component ports() {
        return menu.getPorts() == 0 ? Component.translatable(KEY + ".ports.none")
            : Component.translatable(KEY + ".ports.some", menu.getPorts(), menu.getNeutronsTaken(), menu.getNeutronRate());
    }

    private int portsColor() {
        return menu.getNeutronsTaken() > 0 ? NEUTRON : TEXT_DIM;
    }

    @Override
    protected void drawOverlay(Canvas canvas, int mouseX, int mouseY) {
        if (isHovering(5, 77, 187, 35, mouseX, mouseY)) {
            canvas.tooltip(diagnosisTooltip(), mouseX, mouseY);
        } else if (isHovering(8, 18, 118, 15, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "temperature", menu.getTemperature(), menu.getIdealTemperature());
        } else if (isHovering(8, 35, 118, 15, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "efficiency", menu.getEfficiency());
        } else if (isHovering(8, 52, 118, 15, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "energy", menu.getEnergy(), FissionReactorControllerEntity.MAX_ENERGY);
        } else if (isHovering(130, 17, 62, 9, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "neutrons", menu.getNeutronRate());
        } else if (isHovering(130, 26, 62, 9, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "rate", menu.getEnergyRate());
        } else if (isHovering(130, 44, 62, 9, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "cooling", menu.getWorkingCellCount(), menu.getCoolingCellCount());
        } else if (isHovering(130, 61, 62, 11, mouseX, mouseY)) {
            drawTelemetry(canvas, mouseX, mouseY, "rods", rods(), Math.round(ReactorBalance.reaction(rods()) * 100), menu.getSetRods(), menu.getSignalRods());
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
        if (menu.getStructureIssue() == ReactorStructureIssue.NONE) {
            lines.add(ports());
        }
        return lines;
    }
}
