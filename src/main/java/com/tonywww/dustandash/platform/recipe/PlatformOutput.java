package com.tonywww.dustandash.platform.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;
//? if neoforge {
/*import net.minecraft.network.RegistryFriendlyByteBuf;
*///?}

/**
 * What a recipe gives: an item with a count, or the first item of a tag. The stack is made when it is asked for, because
 * neither tags nor, from 26.1 on, the data of items are complete while recipes load.
 */
public final class PlatformOutput {
    public static final PlatformOutput EMPTY = new PlatformOutput(() -> ItemStack.EMPTY);

    private final Supplier<ItemStack> source;

    private PlatformOutput(Supplier<ItemStack> source) {
        this.source = source;
    }

    /** The output, or an empty stack. */
    public ItemStack stack() {
        return source.get();
    }

    /** One item, named as in an ingredient; a tag gives its first item. */
    public static PlatformOutput read(JsonElement json) {
        PlatformIngredient named = PlatformIngredient.read(json);
        return new PlatformOutput(() -> {
            List<ItemStack> stacks = named.stacks();
            return stacks.isEmpty() ? ItemStack.EMPTY : stacks.get(0).copy();
        });
    }

    /** {@code {"item": …, "count": …}}; the count is 1 when it is missing. */
    public static PlatformOutput readStack(JsonObject json) {
        String id = GsonHelper.getAsString(json, "item");
        Item item = PlatformItems.byId(id);
        if (item == null) {
            throw new JsonSyntaxException("Unknown item " + id);
        }
        int count = GsonHelper.getAsInt(json, "count", 1);
        //? if >=26.1 {
        /*int limit = Item.ABSOLUTE_MAX_STACK_SIZE;
        *///?} else {
        int limit = new ItemStack(item).getMaxStackSize();
        //?}
        if (count < 1 || count > limit) {
            throw new JsonSyntaxException("Invalid count " + count + " of " + id);
        }
        return new PlatformOutput(() -> new ItemStack(item, count));
    }

    public static PlatformOutput read(FriendlyByteBuf buffer) {
        //? if forge {
        ItemStack stack = buffer.readItem();
        //?} else {
        /*ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buffer);
        *///?}
        return stack.isEmpty() ? EMPTY : new PlatformOutput(stack::copy);
    }

    public void write(FriendlyByteBuf buffer) {
        //? if forge {
        buffer.writeItemStack(stack(), false);
        //?} else {
        /*ItemStack.OPTIONAL_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buffer, stack());
        *///?}
    }
}
