package com.tonywww.dustandash.platform.gui;

import com.tonywww.dustandash.platform.machine.IItemHandler;
//? if >=26.1 {
/*import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
*///?}

/** A menu slot on a machine's item slots. */
//? if forge {
public class SlotItemHandler extends net.minecraftforge.items.SlotItemHandler {
//?}
//? if neoforge && <26.1 {
/*public class SlotItemHandler extends net.neoforged.neoforge.items.SlotItemHandler {
*///?}
//? if >=26.1 {
/*public class SlotItemHandler extends Slot {
    private final IItemHandler handler;
    private final int index;
*///?}

    public SlotItemHandler(IItemHandler handler, int index, int x, int y) {
        //? if <26.1 {
        super(handler, index, x, y);
        //?}
        //? if >=26.1 && <26.4 {
        /*super(new SimpleContainer(0), index, x, y);
        *///?}
        //? if >=26.4 {
        /*super(new SimpleContainer(0), index, x, y, Section.CONTAINER);
        *///?}
        //? if >=26.1 {
        /*this.handler = handler;
        this.index = index;
        *///?}
    }

    //? if >=26.1 {
    /*@Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && handler.isItemValid(index, stack);
    }

    @Override
    public ItemStack getItem() {
        return handler.getStackInSlot(index);
    }

    @Override
    public void set(ItemStack stack) {
        handler.restoreStack(index, stack);
        setChanged();
    }

    @Override
    public void onQuickCraft(ItemStack picked, ItemStack original) {
    }

    @Override
    public int getMaxStackSize() {
        return handler.getSlotLimit(index);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Math.min(stack.getMaxStackSize(), handler.getSlotLimit(index));
    }

    @Override
    public boolean mayPickup(Player player) {
        return !handler.extractItem(index, 1, true).isEmpty();
    }

    @Override
    public ItemStack remove(int amount) {
        return handler.extractItem(index, amount, false);
    }

    @Override
    public boolean isSameInventory(Slot other) {
        return other instanceof SlotItemHandler slot && slot.handler == handler;
    }
    *///?}
}
