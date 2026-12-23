package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.curio.CurioCooldownManager;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Shows each running curio cooldown as the item and a bar that empties. */
final class CurioCooldownOverlay {
    private static final int ICON_SIZE = 16;
    private static final int BAR_WIDTH = 68;
    private static final int BAR_HEIGHT = 6;
    private static final int ROW_HEIGHT = 20;
    private static final int FRAME_COLOR = 0xB0FFFFFF;
    private static final int TRACK_COLOR = 0xB0303030;

    /** From top to bottom. */
    private static final List<Row> ROWS = List.of(
        new Row(CurioCooldownManager.JUDGEMENT, EquipmentItems.JUDGEMENT, 0xFFE6C84F),
        new Row(CurioCooldownManager.LIGHT_FORGED_HALO, EquipmentItems.LIGHT_FORGED_HALO, 0xFF70D7FF),
        new Row(CurioCooldownManager.VOID_RING, EquipmentItems.VOID_RING, 0xFFF2F2F2));

    private CurioCooldownOverlay() {
    }

    private record Row(String cooldownId, Supplier<Item> item, int fillColor) {
    }

    static void draw(Canvas canvas, int screenWidth, int screenHeight) {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Map<String, ClientCurioCooldowns.ActiveCooldown> active = ClientCurioCooldowns.active();
        int x = EquipmentConfig.CLIENT.cooldownOverlayX.get();
        int y = EquipmentConfig.CLIENT.cooldownOverlayY.get();
        for (Row row : ROWS) {
            ClientCurioCooldowns.ActiveCooldown cooldown = active.get(row.cooldownId());
            // With the stronger numbers the Light Forged Halo has no cooldown to show.
            boolean hidden = row.cooldownId().equals(CurioCooldownManager.LIGHT_FORGED_HALO) && ClientImbaMode.enabled();
            if (cooldown != null && !hidden) {
                drawRow(canvas, x, y, row, cooldown.progress(now));
                y += ROW_HEIGHT;
            }
        }
    }

    private static void drawRow(Canvas canvas, int x, int y, Row row, float progress) {
        canvas.item(new ItemStack(row.item().get()), x, y);
        int left = x + ICON_SIZE + 4;
        int top = y + (ICON_SIZE - BAR_HEIGHT) / 2;
        canvas.fill(left - 1, top - 1, left + BAR_WIDTH + 1, top + BAR_HEIGHT + 1, FRAME_COLOR);
        canvas.fill(left, top, left + BAR_WIDTH, top + BAR_HEIGHT, TRACK_COLOR);
        int fillWidth = Math.round(BAR_WIDTH * progress);
        if (fillWidth > 0) {
            canvas.fill(left, top, left + fillWidth, top + BAR_HEIGHT, row.fillColor());
        }
    }
}
