package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.content.equipment.weapon.WhiteLightning;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Shows the charges of White Lightning below the crosshair, the advanced ones first. */
final class WhiteLightningOverlay {
    private static final String TEXTURE = "textures/gui/white_lightning_gui.png";
    private static final int DOT_SIZE = 4;
    private static final int DOT_SPACING = 5;

    private WhiteLightningOverlay() {
    }

    static void draw(Canvas canvas, int screenWidth, int screenHeight) {
        Player player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(EquipmentItems.WHITE_LIGHTNING.get())) {
            return;
        }
        int advanced = WhiteLightning.getAdvCharges(stack);
        int total = WhiteLightning.getCharges(stack) + advanced;
        int normalCapacity = ImbaRules.whiteLightningMaxCharge(false) + ImbaRules.whiteLightningMaxAdvancedCharge(false);
        int perLine = ClientImbaMode.enabled() || total > normalCapacity ? 8 : 4;
        int left = screenWidth / 2 - DOT_SPACING * perLine / 2;
        int top = screenHeight / 2 + 4;
        for (int index = 0; index < total; index++) {
            canvas.blit(TEXTURE, left + DOT_SPACING * (index % perLine), top + DOT_SPACING * (index / perLine),
                index < advanced ? DOT_SIZE : 0, 0, DOT_SIZE, DOT_SIZE, 2 * DOT_SIZE, DOT_SIZE);
        }
    }
}
