package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.chamber.Aim;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentChamberMenu;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentRecipe;
import com.tonywww.dustandash.content.reactor.chamber.ChamberState;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformButton;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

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
import static com.tonywww.dustandash.content.reactor.client.Terminal.drawTitle;

/** On top everything that can be made, in the order of the doses, and the dose itself; below the slots and what the chamber does. */
public class BombardmentChamberScreen extends PlatformScreen<BombardmentChamberMenu> {
    private static final String TEXTURE = "textures/gui/bombardment_chamber.png";
    private static final String KEY = "screen.dustandash.bombardment_chamber";
    private static final int GUI_WIDTH = 197;
    private static final int GUI_HEIGHT = 211;
    /** How many products fit side by side. */
    private static final int MOST_AIMS = 11;
    private static final int AIMS_X = 6;
    private static final int AIMS_Y = 17;
    private static final int AIM_SPACING = 17;
    private static final int DIAL_Y = 39;
    /** The buttons of the dose, in the order of {@link BombardmentChamberMenu#DIAL_BUTTONS}. */
    private static final int[] DIAL_X = {87, 100, 168, 177};
    private static final int BAR_X = 95;
    private static final int BAR_WIDTH = 34;

    private List<Aim> aims = List.of();

    public BombardmentChamberScreen(BombardmentChamberMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GUI_WIDTH, GUI_HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        for (int index = 0; index < DIAL_X.length; index++) {
            addRenderableWidget(new DialButton(index));
        }
        for (int index = 0; index < MOST_AIMS; index++) {
            addRenderableWidget(new AimButton(index));
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        aims = menu.getAims();
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, GUI_WIDTH, GUI_HEIGHT);
        Terminal.drawBar(canvas, leftPos + BAR_X, topPos + 79, BAR_WIDTH, menu.getAbsorbed() / (double) Math.max(1, menu.getNeeded()), NEUTRON);
    }

    private void click(int button) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode != null) {
            client.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    /** Makes the dose smaller or larger; the outer two with two arrows do it ten times as fast. */
    private final class DialButton extends PlatformButton {
        private final int index;

        private DialButton(int index) {
            super(leftPos + DIAL_X[index], topPos + DIAL_Y, isLarge(index) ? 11 : 7, 9,
                Component.translatable(KEY + (index < 2 ? ".dose.less" : ".dose.more"), Math.abs(BombardmentChamberMenu.DIAL_BUTTONS.get(index))), () -> click(index));
            this.index = index;
        }

        @Override
        protected void draw(Canvas canvas) {
            int direction = index < 2 ? -1 : 1;
            if (isLarge(index)) {
                Terminal.drawArrows(canvas, getX(), getY(), direction, isPointedAt());
            } else {
                Terminal.drawArrow(canvas, getX(), getY(), direction, isPointedAt());
            }
        }
    }

    private static boolean isLarge(int index) {
        return index == 0 || index == DIAL_X.length - 1;
    }

    /** A product. The one that comes out has a golden frame, those the dose does not reach have none. */
    private final class AimButton extends PlatformButton {
        private final int index;

        private AimButton(int index) {
            super(leftPos + AIMS_X + index * AIM_SPACING, topPos + AIMS_Y, 16, 18, Component.translatable(KEY + ".product"),
                () -> click(BombardmentChamberMenu.FIRST_AIM + index));
            this.index = index;
        }

        @Override
        protected void draw(Canvas canvas) {
            if (index >= aims.size()) {
                return;
            }
            Aim aim = aims.get(index);
            int x = getX();
            int y = getY();
            Terminal.drawButton(canvas, x, y, 16, 18, isPointedAt());
            canvas.item(aim.step().results().get(0), x, y);
            int mark = isChosen(aim) ? NEUTRON : aim.step().dose() <= menu.getDial() ? ENERGY : Terminal.TRACK;
            canvas.fill(x, y + 16, x + 16, y + 18, mark);
        }
    }

    /** Whether this is what the chamber makes at its dose. */
    private boolean isChosen(Aim aim) {
        return aim.source().id().equals(menu.getRecipeId()) && aim.index() == aim.recipe().stepAt(menu.getDial());
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        drawTitle(canvas, title);
        if (aims.isEmpty() && menu.getState() != ChamberState.CHARGING) {
            drawFitted(canvas, Component.translatable(KEY + ".no_products"), 8, 23, 181, TEXT_DIM);
        }
        drawFitted(canvas, Component.translatable(KEY + ".dose"), 8, DIAL_Y + 1, 76, TEXT_DIM);
        drawCentered(canvas, Component.literal(String.format(Locale.ROOT, "%,d", menu.getDial())), (DIAL_X[1] + 7 + DIAL_X[2]) / 2, DIAL_Y + 1, TEXT_BRIGHT);
        drawCentered(canvas, Component.literal(compact(menu.getRate()) + " n/t"), BAR_X + BAR_WIDTH / 2, 67, TEXT);
        drawCentered(canvas, Component.literal("×" + menu.getBatch()), BAR_X + BAR_WIDTH / 2, 88, TEXT);
        drawFitted(canvas, Component.literal("> ").append(state()), 8, 116, 181, stateColor());
    }

    private static void drawCentered(Canvas canvas, Component text, int middle, int y, int color) {
        canvas.text(text, middle - canvas.width(text) / 2, y, color);
    }

    private Component state() {
        ChamberState state = menu.getState();
        MutableComponent text = Component.translatable(KEY + ".state." + state.name().toLowerCase(Locale.ROOT));
        return state == ChamberState.MISSING_ADDITIONS ? text.append(needs()) : text;
    }

    /** Everything the recipe of the chamber needs. */
    private Component needs() {
        MutableComponent needs = Component.empty();
        aims.stream().filter(aim -> aim.source().id().equals(menu.getRecipeId())).findFirst().ifPresent(aim -> {
            List<BombardmentRecipe.Part> parts = new ArrayList<>();
            parts.add(aim.recipe().material());
            parts.addAll(aim.recipe().additions());
            for (BombardmentRecipe.Part part : parts) {
                List<ItemStack> stacks = part.ingredient().stacks();
                if (!stacks.isEmpty()) {
                    needs.append(needs.getSiblings().isEmpty() ? "" : " + ").append(stacks.get(0).getHoverName()).append(" ×" + part.count());
                }
            }
        });
        return needs;
    }

    private int stateColor() {
        return switch (menu.getState()) {
            case NO_RECIPE -> ERROR;
            case DOSE_TOO_LOW, MISSING_ADDITIONS, OUTPUT_FULL, WAITING_FOR_NEUTRONS -> WARNING;
            case WORKING, CHARGING -> ENERGY;
            case EMPTY -> TEXT_DIM;
        };
    }

    @Override
    protected void drawOverlay(Canvas canvas, int mouseX, int mouseY) {
        for (int index = 0; index < Math.min(MOST_AIMS, aims.size()); index++) {
            if (isHovering(AIMS_X + index * AIM_SPACING, AIMS_Y, 16, 18, mouseX, mouseY)) {
                canvas.tooltip(describe(aims.get(index)), mouseX, mouseY);
                return;
            }
        }
        if (isHovering(6, DIAL_Y - 1, 185, 11, mouseX, mouseY)) {
            canvas.tooltip(List.of(Component.translatable(KEY + ".hint.dose")), mouseX, mouseY);
        } else if (isHovering(92, 65, 40, 34, mouseX, mouseY)) {
            canvas.tooltip(List.of(Component.translatable(KEY + ".hint.absorbed", menu.getAbsorbed(), menu.getNeeded()),
                Component.translatable(KEY + ".hint.batch", menu.getBatch())), mouseX, mouseY);
        }
    }

    private static List<Component> describe(Aim aim) {
        List<Component> lines = new ArrayList<>();
        for (ItemStack result : aim.step().results()) {
            lines.add(Component.empty().append(result.getHoverName()).append(" ×" + result.getCount()));
        }
        lines.add(Component.translatable(KEY + ".hint.product", String.format(Locale.ROOT, "%,d", aim.step().dose())));
        return lines;
    }
}
