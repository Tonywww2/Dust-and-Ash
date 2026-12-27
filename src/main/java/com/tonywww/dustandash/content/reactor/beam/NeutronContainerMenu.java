package com.tonywww.dustandash.content.reactor.beam;

import com.tonywww.dustandash.content.reactor.ReactorMenus;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.core.gui.WideNumbers;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;

public class NeutronContainerMenu extends AbstractMachineMenu<NeutronContainerEntity> {
    private static final int NEUTRONS = 0;
    private static final int RECEIVED = 1;
    private static final int SENT = 2;
    private static final int DECAYED = 3;
    private static final int NUMBER_COUNT = 4;

    private final ContainerData data;

    public NeutronContainerMenu(int id, Inventory playerInventory, NeutronContainerEntity container, ContainerData data) {
        super(ReactorMenus.NEUTRON_CONTAINER.get(), id, playerInventory, container, container.getBlockState().getBlock(),
            NeutronContainerEntity.SLOT_COUNT, 17, 79);
        this.data = data;
        container.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            addSlot(new SlotItemHandler(handler, NeutronContainerEntity.ELECTRON_SLOT, 144, 37));
            addSlot(new SlotItemHandler(handler, NeutronContainerEntity.HYDROGEN_SLOT, 163, 37));
        });
        addDataSlots(data);
    }

    public NeutronContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, NeutronContainerEntity.class), WideNumbers.receive(NUMBER_COUNT));
    }

    public ContainerGrade getGrade() {
        return tileEntity.getGrade();
    }

    public int getNeutrons() {
        return WideNumbers.read(data, NEUTRONS);
    }

    /** Per tick, like the other rates. */
    public int getReceived() {
        return WideNumbers.read(data, RECEIVED);
    }

    public int getSent() {
        return WideNumbers.read(data, SENT);
    }

    public int getDecayed() {
        return WideNumbers.read(data, DECAYED);
    }
}
