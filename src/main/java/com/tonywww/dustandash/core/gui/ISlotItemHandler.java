package com.tonywww.dustandash.core.gui;

import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.IItemHandler;
import net.minecraft.world.entity.player.Player;

/** A machine slot that players may always empty, even when the machine does not give items away. */
public class ISlotItemHandler extends SlotItemHandler {
    public ISlotItemHandler(IItemHandler itemHandler, int index, int x, int y) {
        super(itemHandler, index, x, y);
    }

    @Override
    public boolean mayPickup(Player player) {
        return true;
    }
}
