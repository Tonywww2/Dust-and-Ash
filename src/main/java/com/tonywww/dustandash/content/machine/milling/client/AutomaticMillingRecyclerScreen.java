package com.tonywww.dustandash.content.machine.milling.client;

import com.tonywww.dustandash.content.machine.milling.AutomaticMillingRecyclerEntity;
import com.tonywww.dustandash.content.machine.milling.AutomaticMillingRecyclerMenu;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformButton;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class AutomaticMillingRecyclerScreen extends PlatformScreen<AutomaticMillingRecyclerMenu> {
    private static final String TEXTURE = "textures/gui/automatic_milling_recycler.png";
    private static final int PER_ROW = 5;
    private static final int CELL_SIZE = 12;
    private static final int CELL_SPACING = 13;

    private final GridButton[] cells = new GridButton[AutomaticMillingRecyclerEntity.GRID_SIZE];

    public AutomaticMillingRecyclerScreen(AutomaticMillingRecyclerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 227);
        inventoryLabelY = 134;
    }

    @Override
    protected void init() {
        super.init();
        for (int cell = 0; cell < cells.length; cell++) {
            cells[cell] = addRenderableWidget(new GridButton(cell));
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        for (GridButton cell : cells) {
            cell.update();
        }
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        canvas.wrappedText(Component.translatable("screen.dustandash.recycler.legend"), 81, 24, 87, LABEL_COLOR);
    }

    /** Compact symbols, with full localized text reserved for keyboard narration. */
    private final class GridButton extends PlatformButton {
        private final int cell;
        private boolean keep;

        private GridButton(int cell) {
            super(leftPos + 8 + cell % PER_ROW * CELL_SPACING, topPos + 20 + cell / PER_ROW * CELL_SPACING, CELL_SIZE, CELL_SIZE,
                Component.empty(), () -> toggle(cell));
            this.cell = cell;
            show(menu.isSlotEnabled(cell));
        }

        private void update() {
            if (keep != menu.isSlotEnabled(cell)) {
                show(!keep);
            }
        }

        private void show(boolean keep) {
            this.keep = keep;
            setMessage(Component.translatable("screen.dustandash.recycler.cell", cell / PER_ROW + 1, cell % PER_ROW + 1,
                Component.translatable(keep ? "screen.dustandash.recycler.keep" : "screen.dustandash.recycler.collect")));
        }

        @Override
        protected void draw(Canvas canvas) {
            int x = getX();
            int y = getY();
            canvas.fill(x, y, x + 12, y + 12, 0xFF222A27);
            canvas.fill(x + 1, y + 1, x + 11, y + 11, keep ? 0xFF365F47 : 0xFF70483B);
            canvas.fill(x + 3, y + 5, x + 9, y + 7, keep ? 0xFFB3D69C : 0xFFF1B371);
            if (keep) {
                canvas.fill(x + 5, y + 3, x + 7, y + 9, 0xFFB3D69C);
            }
        }
    }

    private void toggle(int cell) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode != null) {
            client.gameMode.handleInventoryButtonClick(menu.containerId, cell);
        }
    }
}
