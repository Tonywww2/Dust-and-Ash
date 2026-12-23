package com.tonywww.dustandash.platform.machine;

import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
/*import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
*///?}

/**
 * Item slots of a machine. The loader's own interface up to 1.21.1; from 26.1 on the loader uses transactional resource
 * handlers, so the methods are declared here and {@link PlatformCapabilities} adapts both directions.
 */
//? if forge {
public interface IItemHandler extends net.minecraftforge.items.IItemHandler {
//?}
//? if neoforge && <26.1 {
/*public interface IItemHandler extends net.neoforged.neoforge.items.IItemHandler {
*///?}
//? if >=26.1 {
/*public interface IItemHandler {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, ItemStack stack);
*///?}

    /** Puts {@code stack} back into {@code slot} without any check, when a transfer that changed it is undone (26.1+). */
    default void restoreStack(int slot, ItemStack stack) {
        throw new UnsupportedOperationException("Slots of " + getClass().getName() + " cannot be restored");
    }

    //? if >=26.1 {
    /*static IItemHandler wrap(ResourceHandler<ItemResource> nativeHandler) {
        return new IItemHandler() {
            @Override public int getSlots() { return nativeHandler.size(); }
            @Override public ItemStack getStackInSlot(int slot) { return ItemUtil.getStack(nativeHandler, slot); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return ItemUtil.insertItemReturnRemaining(nativeHandler, slot, stack, simulate, null);
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                ItemResource resource = nativeHandler.getResource(slot);
                if (amount <= 0 || resource.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                try (Transaction transaction = Transaction.openRoot()) {
                    int extracted = nativeHandler.extract(slot, resource, Math.min(amount, resource.getMaxStackSize()), transaction);
                    if (!simulate) {
                        transaction.commit();
                    }
                    return resource.toStack(extracted);
                }
            }
            @Override public int getSlotLimit(int slot) { return nativeHandler.getCapacityAsInt(slot, ItemResource.EMPTY); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return nativeHandler.isValid(slot, ItemResource.of(stack)); }
        };
    }
    *///?} else {
    static IItemHandler wrap(
        //? if forge {
        net.minecraftforge.items.IItemHandler nativeHandler
        //?} else {
        /*net.neoforged.neoforge.items.IItemHandler nativeHandler
        *///?}
    ) {
        if (nativeHandler instanceof IItemHandler handler) {
            return handler;
        }
        return new IItemHandler() {
            @Override public int getSlots() { return nativeHandler.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return nativeHandler.getStackInSlot(slot); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return nativeHandler.insertItem(slot, stack, simulate); }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return nativeHandler.extractItem(slot, amount, simulate); }
            @Override public int getSlotLimit(int slot) { return nativeHandler.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return nativeHandler.isItemValid(slot, stack); }
        };
    }
    //?}
}
