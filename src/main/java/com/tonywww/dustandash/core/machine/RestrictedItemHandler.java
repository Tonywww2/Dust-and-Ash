package com.tonywww.dustandash.core.machine;

import com.tonywww.dustandash.platform.machine.IItemHandler;
import net.minecraft.world.item.ItemStack;

import java.util.function.IntPredicate;

/** A view of an inventory that allows insertion and extraction only in certain slots. */
public final class RestrictedItemHandler implements IItemHandler {
    private final IItemHandler delegate;
    private final IntPredicate canInsert;
    private final IntPredicate canExtract;

    public RestrictedItemHandler(IItemHandler delegate, IntPredicate canInsert, IntPredicate canExtract) {
        this.delegate = delegate;
        this.canInsert = canInsert;
        this.canExtract = canExtract;
    }

    @Override
    public int getSlots() {
        return delegate.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return delegate.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return isItemValid(slot, stack) ? delegate.insertItem(slot, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return canExtract.test(slot) ? delegate.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return delegate.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return canInsert.test(slot) && delegate.isItemValid(slot, stack);
    }

    @Override
    public void restoreStack(int slot, ItemStack stack) {
        delegate.restoreStack(slot, stack);
    }
}
