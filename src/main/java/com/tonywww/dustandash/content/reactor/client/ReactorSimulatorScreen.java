package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.reactor.rules.ReactorBalance;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore.Cell;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore.Sight;
import com.tonywww.dustandash.content.reactor.rules.ReactorRates;
import com.tonywww.dustandash.content.reactor.simulator.OpenSimulatorPacket;
import com.tonywww.dustandash.content.reactor.simulator.ReactorDesign;
import com.tonywww.dustandash.content.reactor.simulator.SaveDesignPacket;
import com.tonywww.dustandash.platform.client.PlatformClient;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformPlainScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.tonywww.dustandash.content.reactor.client.Terminal.TEXT;
import static com.tonywww.dustandash.content.reactor.client.Terminal.TEXT_BRIGHT;
import static com.tonywww.dustandash.content.reactor.client.Terminal.TEXT_DIM;
import static com.tonywww.dustandash.content.reactor.client.Terminal.compact;
import static com.tonywww.dustandash.content.reactor.client.Terminal.drawFitted;
import static com.tonywww.dustandash.content.reactor.client.Terminal.drawRightAligned;

/**
 * Lets the player fill the core of a reactor layer by layer and runs it at the same time, by the rules of the real one. North
 * is at the top. Lines at the edges of a fuel cell tell what its neutrons meet there.
 */
final class ReactorSimulatorScreen extends PlatformPlainScreen {
    private static final String TEXTURE = "textures/gui/reactor_simulator.png";
    private static final String KEY = "screen.dustandash.reactor_simulator.";
    private static final int WIDTH = 248;
    private static final int HEIGHT = 190;

    private static final int CORE_X = 9;
    private static final int CORE_Y = 20;
    private static final int CELL = 20;
    private static final int CORE_SIZE = CELL * ReactorCore.MAX_WIDTH;
    private static final int LAYERS_X = 114;
    private static final int BRUSH_Y = 127;
    private static final int RIGHT = 135;
    private static final int RIGHT_END = 239;
    private static final int UNIT_Y = 33;
    private static final int RODS_Y = 56;
    private static final int PARTS_Y = 167;

    private static final int SLOT = 0xFF0B100D;
    private static final int SLOT_CHOSEN = 0xFF6F9A79;
    private static final int GRID = 0xFF1B2A20;
    private static final int LINK = 0xFF62C8E8;
    private static final int LOST = 0xFF59635C;
    private static final Cell[] BRUSHES = {Cell.FUEL, Cell.COOLING, Cell.AIR};

    private final InteractionHand hand;
    private final ReactorRates rates;
    /** Everything that can be clicked in the present picture, in screen coordinates. */
    private final List<Spot> spots = new ArrayList<>();
    private ReactorDesign design;
    private ReactorBalance balance;
    private boolean changed;
    private Cell brush = Cell.FUEL;
    private int layer;
    /** In ideal temperatures of the fuel. */
    private double temperature;
    private int ticks;

    /** A part of the picture that does something when clicked and says something when pointed at. */
    private record Spot(int x, int y, int width, int height, @Nullable Runnable action, List<Component> tooltip) {
        private boolean contains(int mouseX, int mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    private ReactorSimulatorScreen(OpenSimulatorPacket packet) {
        super(Component.translatable(KEY + "title"));
        this.hand = packet.hand();
        this.rates = packet.rates();
        this.design = packet.design();
        this.balance = design.balance(rates);
        this.layer = design.core().height() / 2;
    }

    static void open(OpenSimulatorPacket packet) {
        PlatformClient.show(new ReactorSimulatorScreen(packet));
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    private void change(ReactorDesign next) {
        double degrees = balance.degrees(temperature);
        design = next;
        balance = next.balance(rates);
        temperature = balance.temperature(degrees);
        layer = Math.min(layer, next.core().height() - 1);
        changed = true;
    }

    private void setSize(int width, int height) {
        if (width >= 1 && width <= ReactorCore.MAX_WIDTH) {
            change(new ReactorDesign(design.core().resized(width, Math.max(width, Math.min(ReactorCore.MAX_HEIGHT, height))),
                design.fuel(), design.coolant(), design.rods()));
        }
    }

    private void paint(int x, int z) {
        ReactorCore core = design.core();
        core.set(x, layer, z, core.at(x, layer, z) == brush ? Cell.AIR : brush);
        change(design);
    }

    private void clear() {
        change(new ReactorDesign(new ReactorCore(design.core().width(), design.core().height()), design.fuel(), design.coolant(), design.rods()));
        temperature = 0;
    }

    private void nextFuel() {
        change(new ReactorDesign(design.core(), (design.fuel() + 1) % ReactorItems.FUELS.size(), design.coolant(), design.rods()));
    }

    private void nextCoolant() {
        int next = design.coolant() + 1 < ReactorItems.COOLANTS.size() ? design.coolant() + 1 : ReactorDesign.NO_COOLANT;
        change(new ReactorDesign(design.core(), design.fuel(), next, design.rods()));
    }

    private void moveRods(int steps) {
        change(new ReactorDesign(design.core(), design.fuel(), design.coolant(), Math.max(0, Math.min(ReactorBalance.MAX_RODS, design.rods() + steps))));
    }

    @Override
    public void tick() {
        super.tick();
        if (++ticks % ReactorBalance.STEP_TICKS == 0) {
            temperature = balance.next(temperature);
        }
    }

    /** The design goes back into the item. */
    @Override
    public void removed() {
        super.removed();
        if (changed) {
            SaveDesignPacket.MESSAGE.sendToServer(new SaveDesignPacket(hand, design));
        }
    }

    @Override
    protected void turn(int direction) {
        layer = Math.max(0, Math.min(design.core().height() - 1, layer - direction));
    }

    @Override
    protected void click(int mouseX, int mouseY) {
        for (Spot spot : List.copyOf(spots)) {
            if (spot.action != null && spot.contains(mouseX, mouseY)) {
                spot.action.run();
                return;
            }
        }
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY) {
        spots.clear();
        int x = left();
        int y = top();
        canvas.blit(TEXTURE, x, y, 0, 0, WIDTH, HEIGHT);
        canvas.text(Component.literal("> ").append(title), x + 8, y + 4, TEXT_BRIGHT);
        drawRightAligned(canvas, Component.translatable(KEY + "layer", layer + 1, design.core().height()), x + RIGHT_END, y + 4, TEXT_DIM);
        drawCore(canvas, x + CORE_X, y + CORE_Y);
        drawLayers(canvas, x + LAYERS_X, y + CORE_Y, mouseX, mouseY);
        drawBrushes(canvas, x + CORE_X, y + BRUSH_Y, mouseX, mouseY);
        drawSettings(canvas, x, y, mouseX, mouseY);
        drawReadings(canvas, x, y);
        drawParts(canvas, x, y);
        for (Spot spot : spots) {
            if (spot.contains(mouseX, mouseY) && !spot.tooltip.isEmpty()) {
                canvas.tooltip(spot.tooltip, mouseX, mouseY);
                break;
            }
        }
    }

    private static String texture(Cell cell, boolean lit) {
        return "textures/block/fission_reactor_" + (cell == Cell.FUEL ? "fuel" : "cooling") + "_cell_side" + (lit ? "_on" : "") + ".png";
    }

    private void drawCore(Canvas canvas, int coreX, int coreY) {
        ReactorCore core = design.core();
        int margin = (CORE_SIZE - core.width() * CELL) / 2;
        for (int z = 0; z < core.width(); z++) {
            for (int x = 0; x < core.width(); x++) {
                int cellX = coreX + margin + x * CELL;
                int cellY = coreY + margin + z * CELL;
                drawCell(canvas, x, z, cellX, cellY);
                int column = x;
                int row = z;
                spots.add(new Spot(cellX, cellY, CELL, CELL, () -> paint(column, row), describe(x, z)));
            }
        }
    }

    private void drawCell(Canvas canvas, int x, int z, int cellX, int cellY) {
        ReactorCore core = design.core();
        canvas.fill(cellX, cellY, cellX + CELL, cellY + CELL, GRID);
        canvas.fill(cellX + 1, cellY + 1, cellX + CELL - 1, cellY + CELL - 1, SLOT);
        Cell cell = core.at(x, layer, z);
        if (cell == Cell.OTHER) {
            canvas.fill(cellX + 2, cellY + 2, cellX + CELL - 2, cellY + CELL - 2, LOST);
        }
        if (cell != Cell.FUEL && cell != Cell.COOLING) {
            return;
        }
        canvas.blit(texture(cell, core.isCooling(x, layer, z)), cellX + 2, cellY + 2, 0, 0, 16, 16, 16, 16);
        if (cell == Cell.FUEL) {
            int right = cellX + CELL;
            int bottom = cellY + CELL;
            canvas.fill(cellX + 4, cellY, right - 4, cellY + 2, color(core.look(x, layer, z, 0)));
            canvas.fill(right - 2, cellY + 4, right, bottom - 4, color(core.look(x, layer, z, 1)));
            canvas.fill(cellX + 4, bottom - 2, right - 4, bottom, color(core.look(x, layer, z, 2)));
            canvas.fill(cellX, cellY + 4, cellX + 2, bottom - 4, color(core.look(x, layer, z, 3)));
            // Up and down have no edge of their own in this picture, so an arrow stands for each.
            drawArrow(canvas, cellX + CELL / 2, cellY + 4, 1, color(core.look(x, layer, z, 4)));
            drawArrow(canvas, cellX + CELL / 2, bottom - 5, -1, color(core.look(x, layer, z, 5)));
        }
    }

    /** An arrow of three rows with its tip at (x, y); it gets wider in {@code direction}. */
    private static void drawArrow(Canvas canvas, int x, int y, int direction, int color) {
        canvas.fill(x - 4, Math.min(y, y + 2 * direction) - 1, x + 4, Math.max(y, y + 2 * direction) + 2, SLOT);
        for (int row = 0; row < 3; row++) {
            canvas.fill(x - 1 - row, y + row * direction, x + 1 + row, y + row * direction + 1, color);
        }
    }

    private static int color(Sight sight) {
        return switch (sight) {
            case WALL -> Terminal.NEUTRON;
            case LINK -> LINK;
            case FAST -> Terminal.HEAT;
            case LOST -> LOST;
        };
    }

    private List<Component> describe(int x, int z) {
        ReactorCore core = design.core();
        List<Component> lines = new ArrayList<>();
        Cell cell = core.at(x, layer, z);
        if (cell == Cell.FUEL) {
            lines.add(ReactorBlocks.FISSION_REACTOR_FUEL_CELL.get().getName());
            lines.add(Component.translatable(KEY + "activity", core.activity(x, layer, z)));
            for (Sight sight : Sight.values()) {
                int count = core.count(x, layer, z, sight);
                if (count > 0) {
                    int color = color(sight) & 0xFFFFFF;
                    lines.add(Component.literal("■ ").withStyle(style -> style.withColor(color))
                        .append(Component.translatable(KEY + "sight." + sight.name().toLowerCase(Locale.ROOT), count).withStyle(style -> style.withColor(TEXT))));
                }
            }
        } else if (cell == Cell.COOLING) {
            lines.add(ReactorBlocks.FISSION_REACTOR_COOLING_CELL.get().getName());
            lines.add(Component.translatable(KEY + (core.isCooling(x, layer, z) ? "cooling.working" : "cooling.idle")));
        } else if (cell == Cell.OTHER) {
            lines.add(Component.translatable(KEY + "other"));
        }
        return lines;
    }

    /** One step for every layer, the lowest at the bottom, with a dot for what is in it. */
    private void drawLayers(Canvas canvas, int x, int y, int mouseX, int mouseY) {
        ReactorCore core = design.core();
        int step = CORE_SIZE / ReactorCore.MAX_HEIGHT;
        int first = y + CORE_SIZE - (ReactorCore.MAX_HEIGHT - core.height()) * step / 2;
        for (int index = 0; index < core.height(); index++) {
            int layerY = first - (index + 1) * step;
            Spot spot = new Spot(x, layerY, 14, step, action(index), List.of(Component.translatable(KEY + "layer", index + 1, core.height())));
            boolean chosen = index == layer;
            canvas.fill(x, layerY + 1, x + 14, layerY + step - 1, chosen ? SLOT_CHOSEN : spot.contains(mouseX, mouseY) ? 0xFF35553F : GRID);
            Component number = Component.literal(String.valueOf(index + 1));
            canvas.text(number, x + 7 - canvas.width(number) / 2, layerY + 6, chosen ? 0x0B100D : TEXT);
            spots.add(spot);
        }
    }

    private Runnable action(int index) {
        return () -> layer = index;
    }

    private void drawBrushes(Canvas canvas, int x, int y, int mouseX, int mouseY) {
        for (int index = 0; index < BRUSHES.length; index++) {
            Cell cell = BRUSHES[index];
            int brushX = x + index * 22;
            canvas.fill(brushX, y, brushX + CELL, y + CELL, brush == cell ? SLOT_CHOSEN : GRID);
            canvas.fill(brushX + 1, y + 1, brushX + CELL - 1, y + CELL - 1, SLOT);
            if (cell != Cell.AIR) {
                canvas.blit(texture(cell, false), brushX + 2, y + 2, 0, 0, 16, 16, 16, 16);
            }
            spots.add(new Spot(brushX, y, CELL, CELL, () -> brush = cell, List.of(Component.translatable(KEY + "brush." + cell.name().toLowerCase(Locale.ROOT)))));
        }
        drawTextButton(canvas, x + 70, y, "clear", this::clear, mouseX, mouseY);
        drawTextButton(canvas, x + 70, y + 11, "restart", () -> temperature = 0, mouseX, mouseY);
    }

    private void drawTextButton(Canvas canvas, int x, int y, String name, Runnable action, int mouseX, int mouseY) {
        Spot spot = new Spot(x, y, 49, 9, action, List.of(Component.translatable(KEY + name + ".tooltip")));
        spots.add(spot);
        Terminal.drawButton(canvas, x, y, 49, 9, spot.contains(mouseX, mouseY));
        drawFitted(canvas, Component.translatable(KEY + name), x + 3, y + 1, 43, TEXT);
    }

    private void drawSettings(Canvas canvas, int x, int y, int mouseX, int mouseY) {
        ReactorCore core = design.core();
        // The player counts the shell, too.
        drawStepper(canvas, x + RIGHT, y + CORE_Y, 47, "width", String.valueOf(core.width() + 2),
            () -> setSize(core.width() - 2, core.height()), () -> setSize(core.width() + 2, core.height()), mouseX, mouseY);
        drawStepper(canvas, x + RIGHT + 57, y + CORE_Y, 47, "height", String.valueOf(core.height() + 2),
            () -> setSize(core.width(), core.height() - 1), () -> setSize(core.width(), core.height() + 1), mouseX, mouseY);
        drawUnit(canvas, x + RIGHT, y + UNIT_Y, "fuel", design.fuelItem(), this::nextFuel);
        drawUnit(canvas, x + RIGHT + 54, y + UNIT_Y, "coolant", design.coolantItem(), this::nextCoolant);
        drawStepper(canvas, x + RIGHT, y + RODS_Y, 104, "rods", design.rods() + "/" + ReactorBalance.MAX_RODS,
            () -> moveRods(-1), () -> moveRods(1), mouseX, mouseY);
    }

    /** A name and a number between two arrows. */
    private void drawStepper(Canvas canvas, int x, int y, int stepperWidth, String name, String value, Runnable less, Runnable more, int mouseX, int mouseY) {
        List<Component> tooltip = List.of(Component.translatable(KEY + name + ".tooltip"));
        int arrows = stepperWidth > 60 ? 48 : 24;
        Spot back = new Spot(x + stepperWidth - arrows - 7, y, 7, 9, less, tooltip);
        Spot forth = new Spot(x + stepperWidth - 7, y, 7, 9, more, tooltip);
        spots.add(back);
        spots.add(forth);
        spots.add(new Spot(x, y, stepperWidth, 9, null, tooltip));
        drawFitted(canvas, Component.translatable(KEY + name), x, y + 1, stepperWidth - arrows - 9, TEXT_DIM);
        Terminal.drawArrow(canvas, back.x, y, -1, back.contains(mouseX, mouseY));
        Terminal.drawArrow(canvas, forth.x, y, 1, forth.contains(mouseX, mouseY));
        Component number = Component.literal(value);
        int middle = (back.x + 7 + forth.x) / 2;
        canvas.text(number, middle - canvas.width(number) / 2, y + 1, TEXT_BRIGHT);
    }

    /** The fuel or the coolant; a click takes the next one. */
    private void drawUnit(Canvas canvas, int x, int y, String name, @Nullable Item item, Runnable next) {
        canvas.fill(x, y, x + 18, y + 18, GRID);
        canvas.fill(x + 1, y + 1, x + 17, y + 17, SLOT);
        List<Component> tooltip = new ArrayList<>();
        if (item == null) {
            tooltip.add(Component.translatable(KEY + name + ".none"));
        } else {
            ItemStack stack = new ItemStack(item);
            canvas.item(stack, x + 1, y + 1);
            tooltip.add(stack.getHoverName());
        }
        tooltip.add(Component.translatable(KEY + name + ".tooltip"));
        drawFitted(canvas, Component.translatable(KEY + name), x + 21, y + 5, 28, TEXT_DIM);
        spots.add(new Spot(x, y, 50, 18, next, tooltip));
    }

    private void drawReadings(Canvas canvas, int x, int y) {
        int barX = x + RIGHT;
        int barWidth = RIGHT_END - RIGHT;
        boolean reacting = balance.isReacting();
        drawReading(canvas, x, y + 71, "temperature", Math.round(balance.degrees(temperature)) + " / " + Math.round(balance.degrees(1)) + " ℃");
        Terminal.drawTemperature(canvas, barX, y + 82, barWidth, temperature);
        if (reacting) {
            // Where the temperature will settle.
            int goal = barX + (int) Math.round(barWidth * Math.min(1, balance.settled() / ReactorBalance.HOTTEST));
            canvas.fill(goal - 1, y + 87, goal + 2, y + 88, 0xFF000000 | TEXT_BRIGHT);
            canvas.fill(goal, y + 86, goal + 1, y + 87, 0xFF000000 | TEXT_BRIGHT);
        }
        drawReading(canvas, x, y + 91, "efficiency", Math.round(balance.efficiency(temperature) * 100) + "%");
        Terminal.drawBar(canvas, barX, y + 101, barWidth, balance.efficiency(temperature), Terminal.NEUTRON);
        drawReading(canvas, x, y + 109, "neutrons", compact(Math.round(balance.neutrons(temperature))));
        drawReading(canvas, x, y + 119, "energy", compact(Math.round(balance.energy(temperature))));
        drawReading(canvas, x, y + 129, "fuel_time", time(design.fuelItem(), balance.fuelWear()));
        drawReading(canvas, x, y + 139, "coolant_time", time(design.coolantItem(), balance.coolantWear(temperature)));
        spots.add(new Spot(barX, y + 70, barWidth, 20, null, List.of(Component.translatable(KEY + "temperature.tooltip"))));
        spots.add(new Spot(barX, y + 90, barWidth, 17, null, List.of(Component.translatable(KEY + "efficiency.tooltip"))));
        drawFitted(canvas, hint(reacting), x + CORE_X, y + 154, WIDTH - 2 * CORE_X, reacting ? Terminal.temperatureColor(balance.settled()) & 0xFFFFFF : TEXT_DIM);
    }

    private static void drawReading(Canvas canvas, int x, int y, String name, String value) {
        canvas.text(Component.translatable(KEY + name), x + RIGHT, y, TEXT_DIM);
        drawRightAligned(canvas, Component.literal(value), x + RIGHT_END, y, TEXT_BRIGHT);
    }

    /** How long one unit lasts, as minutes and seconds. */
    private static String time(@Nullable Item unit, double wear) {
        if (unit == null || wear <= 0.001) {
            return "-";
        }
        long seconds = Math.round(new ItemStack(unit).getMaxDamage() / wear * ReactorBalance.STEP_TICKS / 20);
        return seconds >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
            : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** What to change, judged by where the temperature will settle. */
    private Component hint(boolean reacting) {
        String name;
        if (!reacting) {
            name = design.core().count(Cell.FUEL) == 0 ? "empty" : "stopped";
        } else {
            double settled = balance.settled();
            name = Terminal.isGood(settled) ? "good" : settled < 1 ? "cold" : "hot";
        }
        return Component.translatable(KEY + "hint." + name);
    }

    /** What has to be made to build it. */
    private void drawParts(Canvas canvas, int x, int y) {
        ReactorCore core = design.core();
        int side = core.width();
        int walls = 2 * side * side + 4 * side * core.height();
        int casings = 8 + 8 * side + 4 * core.height();
        int partX = x + CORE_X;
        partX = drawPart(canvas, partX, y + PARTS_Y, new ItemStack(ReactorBlocks.FISSION_REACTOR_FUEL_CELL.get()), core.count(Cell.FUEL), null);
        partX = drawPart(canvas, partX, y + PARTS_Y, new ItemStack(ReactorBlocks.FISSION_REACTOR_COOLING_CELL.get()), core.count(Cell.COOLING), null);
        partX = drawPart(canvas, partX, y + PARTS_Y, new ItemStack(ReactorBlocks.FISSION_REACTOR_CASING.get()), casings, null);
        partX = drawPart(canvas, partX, y + PARTS_Y, new ItemStack(Items.IRON_BLOCK), walls, Component.translatable(KEY + "walls"));
        partX = drawPart(canvas, partX, y + PARTS_Y, new ItemStack(ReactorBlocks.FISSION_REACTOR_CONTROLLER.get()), 1, null);
        drawPart(canvas, partX, y + PARTS_Y, new ItemStack(ReactorBlocks.FISSION_REACTOR_INTERFACE.get()), 1, null);
    }

    private int drawPart(Canvas canvas, int x, int y, ItemStack stack, int count, @Nullable Component name) {
        canvas.item(stack, x, y);
        canvas.text(Component.literal(String.valueOf(count)), x + 18, y + 5, count == 0 ? TEXT_DIM : TEXT_BRIGHT);
        spots.add(new Spot(x, y, 34, 16, null, List.of(name == null ? stack.getHoverName() : name)));
        return x + 39;
    }
}
