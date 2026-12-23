package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class FissionReactorInterfaceContainerMenu extends AbstractMachineMenu<FissionReactorInterfaceEntity> {
    public FissionReactorInterfaceContainerMenu(int id, Inventory playerInventory, FissionReactorInterfaceEntity reactorInterface) {
        super(ReactorMenus.FISSION_REACTOR_INTERFACE_CONTAINER.get(), id, playerInventory, reactorInterface,
            ReactorBlocks.FISSION_REACTOR_INTERFACE.get(), FissionReactorInterfaceEntity.SLOT_COUNT, 8, 86);
        reactorInterface.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            addSlot(new SlotItemHandler(handler, FissionReactorInterfaceEntity.FUEL_INPUT_SLOT, 66, 21));
            addSlot(new SlotItemHandler(handler, FissionReactorInterfaceEntity.COOLING_INPUT_SLOT, 94, 21));
            addSlot(new SlotItemHandler(handler, FissionReactorInterfaceEntity.FUEL_OUTPUT_SLOT, 66, 49));
            addSlot(new SlotItemHandler(handler, FissionReactorInterfaceEntity.COOLING_OUTPUT_SLOT, 94, 49));
        });
    }

    public FissionReactorInterfaceContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, FissionReactorInterfaceEntity.class));
    }
}
