package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.simulation.NeutronSlotState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorOperatingState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureIssue;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public class FissionReactorControllerContainerMenu extends AbstractMachineMenu<FissionReactorControllerEntity> {
    private final ContainerData data;

    public FissionReactorControllerContainerMenu(int id, Inventory playerInventory, FissionReactorControllerEntity controller, ContainerData data) {
        super(ReactorMenus.FISSION_REACTOR_CONTROLLER_CONTAINER.get(), id, playerInventory, controller,
            ReactorBlocks.FISSION_REACTOR_CONTROLLER.get(), 1, 17, 117);
        this.data = data;
        controller.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> addSlot(new SlotItemHandler(handler, 0, 7, 92)));
        addDataSlots(data);
    }

    public FissionReactorControllerContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, FissionReactorControllerEntity.class),
            new SimpleContainerData(ReactorReading.slotCount()));
    }

    public BlockPos getControllerPos() {
        return tileEntity.getBlockPos();
    }

    public int getHeat() {
        return ReactorReading.HEAT.read(data);
    }

    public int getEnergy() {
        return ReactorReading.ENERGY.read(data);
    }

    public int getRadius() {
        return ReactorReading.RADIUS.read(data);
    }

    public int getHeight() {
        return ReactorReading.HEIGHT.read(data);
    }

    public int getNeutron() {
        return ReactorReading.NEUTRON.read(data);
    }

    public int getFuelCellCount() {
        return ReactorReading.FUEL_CELL_COUNT.read(data);
    }

    public int getCoolingCellCount() {
        return ReactorReading.COOLING_CELL_COUNT.read(data);
    }

    public int getEfficiency() {
        return ReactorReading.EFFICIENCY.read(data);
    }

    public ReactorOperatingState getOperatingState() {
        return ReactorOperatingState.byId(ReactorReading.OPERATING_STATE.read(data));
    }

    public ReactorStructureIssue getStructureIssue() {
        return ReactorStructureIssue.byId(ReactorReading.STRUCTURE_ISSUE.read(data));
    }

    /** Where the wrong block is, or where the interface should be. */
    public BlockPos getProblemPos() {
        return new BlockPos(ReactorReading.PROBLEM_X.read(data), ReactorReading.PROBLEM_Y.read(data), ReactorReading.PROBLEM_Z.read(data));
    }

    public NeutronSlotState getNeutronSlotState() {
        return NeutronSlotState.byId(ReactorReading.NEUTRON_SLOT_STATE.read(data));
    }

    public int getEnergyGenerationRate() {
        return ReactorReading.ENERGY_RATE.read(data);
    }

    public ItemStack getNeutronContainer() {
        return this.slots.get(PLAYER_SLOT_COUNT).getItem();
    }
}
