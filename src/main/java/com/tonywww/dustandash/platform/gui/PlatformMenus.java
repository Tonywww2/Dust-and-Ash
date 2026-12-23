package com.tonywww.dustandash.platform.gui;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

import java.util.function.Consumer;
import java.util.function.Supplier;
//? if <26.1 {
import com.tonywww.dustandash.platform.machine.InvWrapper;
//?}
//? if forge {
import net.minecraftforge.common.extensions.IForgeMenuType;
//?} else {
/*import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
*///?}

/** Menus that belong to a block: the client gets the block's position and finds the block entity itself. */
public final class PlatformMenus {
    private PlatformMenus() {
    }

    /** Creates the client's menu; {@code buffer} holds the block position. */
    @FunctionalInterface
    public interface ClientFactory<M extends AbstractContainerMenu> {
        M create(int id, Inventory inventory, FriendlyByteBuf buffer);
    }

    /** Registers a menu type. */
    public static <M extends AbstractContainerMenu> Supplier<MenuType<M>> register(String name, ClientFactory<M> factory) {
        //? if forge {
        return PlatformRegistry.register(Registries.MENU, name, () -> IForgeMenuType.create(factory::create));
        //?} else {
        /*return PlatformRegistry.register(Registries.MENU, name, () -> IMenuTypeExtension.create(factory::create));
        *///?}
    }

    /** A slot of the player's inventory. */
    public static Slot playerSlot(Inventory inventory, int index, int x, int y) {
        //? if >=26.4 {
        /*return new Slot(inventory, index, x, y, Inventory.isHotbarSlot(index) ? Slot.Section.HOTBAR : Slot.Section.INVENTORY);
        *///?} else {
        return new Slot(inventory, index, x, y);
        //?}
    }

    /** The 27 inventory slots and, 58 pixels lower, the 9 hotbar slots; {@code add} gets them in this order. */
    public static void addPlayerSlots(Inventory inventory, int left, int top, Consumer<Slot> add) {
        //? if <26.1 {
        InvWrapper slots = new InvWrapper(inventory);
        //?}
        for (int slot = 0; slot < 36; slot++) {
            int index = slot < 27 ? slot + 9 : slot - 27;
            int x = left + slot % 9 * 18;
            int y = slot < 27 ? top + slot / 9 * 18 : top + 58;
            //? if <26.1 {
            add.accept(new SlotItemHandler(slots, index, x, y));
            //?} else {
            /*add.accept(playerSlot(inventory, index, x, y));
            *///?}
        }
    }
}
