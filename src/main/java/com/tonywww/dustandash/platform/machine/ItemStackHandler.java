package com.tonywww.dustandash.platform.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
//? if neoforge {
/*import com.tonywww.dustandash.platform.data.PlatformRegistryAccess;
*///?}
//? if >=26.1 {
/*import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.Item;
*///?}

/**
 * The inventory of a machine. The saved form is the same compound on every node: {@code Size} and {@code Items}, each item
 * with its {@code Slot}.
 */
//? if forge {
public class ItemStackHandler extends net.minecraftforge.items.ItemStackHandler implements IItemHandler {
//?}
//? if neoforge && <26.1 {
/*public class ItemStackHandler extends net.neoforged.neoforge.items.ItemStackHandler implements IItemHandler {
*///?}
//? if <26.1 {
    public ItemStackHandler(int slots) {
        super(slots);
    }
//?}

    //? if neoforge && <26.1 {
    /*public CompoundTag serializeNBT() {
        return super.serializeNBT(PlatformRegistryAccess.current());
    }

    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(PlatformRegistryAccess.current(), tag);
    }
    *///?}

    //? if >=26.1 {
/*public class ItemStackHandler implements IItemHandler {
    protected NonNullList<ItemStack> stacks;

    public ItemStackHandler(int slots) {
        this.stacks = NonNullList.withSize(slots, ItemStack.EMPTY);
    }

    @Override
    public int getSlots() {
        return stacks.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return stacks.get(slot);
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        stacks.set(slot, stack);
        onContentsChanged(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (!isItemValid(slot, stack)) {
            return stack;
        }
        ItemStack existing = stacks.get(slot);
        int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
        if (!existing.isEmpty()) {
            if (!PlatformItems.sameStack(stack, existing)) {
                return stack;
            }
            limit -= existing.getCount();
        }
        if (limit <= 0) {
            return stack;
        }
        boolean reachedLimit = stack.getCount() > limit;
        if (!simulate) {
            if (existing.isEmpty()) {
                stacks.set(slot, reachedLimit ? stack.copyWithCount(limit) : stack);
            } else {
                existing.grow(reachedLimit ? limit : stack.getCount());
            }
            onContentsChanged(slot);
        }
        return reachedLimit ? stack.copyWithCount(stack.getCount() - limit) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack existing = stacks.get(slot);
        if (amount == 0 || existing.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int extracted = Math.min(amount, existing.getMaxStackSize());
        if (existing.getCount() <= extracted) {
            if (simulate) {
                return existing.copy();
            }
            stacks.set(slot, ItemStack.EMPTY);
            onContentsChanged(slot);
            return existing;
        }
        if (!simulate) {
            stacks.set(slot, existing.copyWithCount(existing.getCount() - extracted));
            onContentsChanged(slot);
        }
        return existing.copyWithCount(extracted);
    }

    @Override
    public int getSlotLimit(int slot) {
        return Item.ABSOLUTE_MAX_STACK_SIZE;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }

    protected void onContentsChanged(int slot) {
    }

    public CompoundTag serializeNBT() {
        var ops = PlatformRegistryAccess.current().createSerializationContext(NbtOps.INSTANCE);
        ListTag items = new ListTag();
        for (int slot = 0; slot < stacks.size(); slot++) {
            if (!stacks.get(slot).isEmpty()) {
                CompoundTag item = (CompoundTag) ItemStack.CODEC.encodeStart(ops, stacks.get(slot)).getOrThrow();
                item.putInt("Slot", slot);
                items.add(item);
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Items", items);
        tag.putInt("Size", stacks.size());
        return tag;
    }

    public void deserializeNBT(CompoundTag tag) {
        var ops = PlatformRegistryAccess.current().createSerializationContext(NbtOps.INSTANCE);
        stacks = NonNullList.withSize(tag.getIntOr("Size", stacks.size()), ItemStack.EMPTY);
        for (var entry : tag.getListOrEmpty("Items")) {
            int slot = entry instanceof CompoundTag item ? item.getIntOr("Slot", -1) : -1;
            if (slot >= 0 && slot < stacks.size()) {
                ItemStack.CODEC.parse(ops, entry).result().ifPresent(stack -> stacks.set(slot, stack));
            }
        }
    }
    *///?}

    @Override
    public void restoreStack(int slot, ItemStack stack) {
        setStackInSlot(slot, stack);
    }
}
