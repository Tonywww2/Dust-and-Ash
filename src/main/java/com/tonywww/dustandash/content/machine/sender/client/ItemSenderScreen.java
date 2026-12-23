package com.tonywww.dustandash.content.machine.sender.client;

import com.tonywww.dustandash.content.machine.sender.ItemSenderContainerMenu;
import com.tonywww.dustandash.content.machine.sender.ItemSenderEntity;
import com.tonywww.dustandash.content.machine.sender.ItemSenderSavePacket;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformEditBox;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.apache.commons.lang3.StringUtils;

import java.util.OptionalInt;

public class ItemSenderScreen extends PlatformScreen<ItemSenderContainerMenu> {
    private static final String TEXTURE = "textures/gui/item_sender_gui.png";
    private static final Component SLOT_ID = Component.translatable("screen.dustandash.item_sender_slot_id");
    /** Written by players who want an item to stay; an empty field means the same. */
    private static final String NO_SLOT = "-1";
    /** The upper left corner of the text fields; their labels are ten pixels higher. */
    private static final int[][] FIELDS = {{30, 26}, {100, 26}, {30, 55}, {100, 55}};

    private final PlatformEditBox[] targetSlots = new PlatformEditBox[ItemSenderEntity.TARGET_SLOT_COUNT];

    public ItemSenderScreen(ItemSenderContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        int[] saved = menu.getTileEntity().getTargetSlots();
        for (int index = 0; index < targetSlots.length; index++) {
            PlatformEditBox field = new PlatformEditBox(font, leftPos + FIELDS[index][0], topPos + FIELDS[index][1], 32, 8,
                Component.translatable("container.item_sender"));
            field.setMaxLength(4);
            field.setValue(Integer.toString(saved[index]));
            field.setTextColor(-1);
            field.acceptOnly(ItemSenderScreen::isSlot);
            targetSlots[index] = field;
            addEditBox(field);
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.dustandash.item_sender_save"), button -> save())
            .bounds(leftPos + 9, topPos + 67, 36, 12).build());
    }

    private static boolean isSlot(String text) {
        return text.isEmpty() || text.equals(NO_SLOT) || StringUtils.isNumeric(text) && Integer.parseInt(text) <= Byte.MAX_VALUE;
    }

    private void save() {
        byte[] slots = new byte[targetSlots.length];
        for (int index = 0; index < slots.length; index++) {
            String text = targetSlots[index].getValue();
            slots[index] = text.isEmpty() ? -1 : Byte.parseByte(text);
        }
        ItemSenderSavePacket.MESSAGE.sendToServer(new ItemSenderSavePacket(menu.getTileEntity().getBlockPos(), slots));
        menu.getTileEntity().setTargetSlots(slots);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight + 6);
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        canvas.text(title, titleLabelX, titleLabelY, LABEL_COLOR);
        canvas.text(playerInventoryTitle, inventoryLabelX, inventoryLabelY + 8, LABEL_COLOR);
        for (int[] field : FIELDS) {
            canvas.text(SLOT_ID, field[0], field[1] - 10, LABEL_COLOR);
        }
        for (int axis = 0; axis < 3; axis++) {
            OptionalInt coordinate = menu.getTarget(axis);
            canvas.text(Component.literal(coordinate.isPresent() ? Integer.toString(coordinate.getAsInt()) : "null"), 145, 30 + 10 * axis, LABEL_COLOR);
        }
    }
}
