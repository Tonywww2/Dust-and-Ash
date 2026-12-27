package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.simulation.ReactorOperatingState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureIssue;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

public class FissionReactorControllerContainerMenu extends AbstractMachineMenu<FissionReactorControllerEntity> {
    public static final int PULL_RODS = 0;
    public static final int PUSH_RODS = 1;

    private final ContainerData data;

    public FissionReactorControllerContainerMenu(int id, Inventory playerInventory, FissionReactorControllerEntity controller, ContainerData data) {
        super(ReactorMenus.FISSION_REACTOR_CONTROLLER_CONTAINER.get(), id, playerInventory, controller,
            ReactorBlocks.FISSION_REACTOR_CONTROLLER.get(), 0, 17, 117);
        this.data = data;
        addDataSlots(data);
    }

    public FissionReactorControllerContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, FissionReactorControllerEntity.class),
            new SimpleContainerData(ReactorReading.slotCount()));
    }

    public BlockPos getControllerPos() {
        return tileEntity.getBlockPos();
    }

    /** In degrees. */
    public int getTemperature() {
        return ReactorReading.TEMPERATURE.read(data);
    }

    /** The temperature at which the fuel reacts best. */
    public int getIdealTemperature() {
        return ReactorReading.IDEAL_TEMPERATURE.read(data);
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

    /** Neutrons per tick. */
    public int getNeutronRate() {
        return ReactorReading.NEUTRON_RATE.read(data);
    }

    public int getFuelCellCount() {
        return ReactorReading.FUEL_CELL_COUNT.read(data);
    }

    public int getCoolingCellCount() {
        return ReactorReading.COOLING_CELL_COUNT.read(data);
    }

    /** How many of the cooling cells carry heat away. */
    public int getWorkingCellCount() {
        return ReactorReading.WORKING_CELL_COUNT.read(data);
    }

    /** The control rods as the player has set them, from 0 to 15. */
    public int getSetRods() {
        return ReactorReading.SET_RODS.read(data);
    }

    /** The control rods as the redstone signal pushes them, from 0 to 15. */
    public int getSignalRods() {
        return ReactorReading.SIGNAL_RODS.read(data);
    }

    /** In percent. */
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

    /** How many ports there are in the wall. */
    public int getPorts() {
        return ReactorReading.PORTS.read(data);
    }

    /** How many of the neutrons somebody takes, per tick. */
    public int getNeutronsTaken() {
        return ReactorReading.NEUTRONS_TAKEN.read(data);
    }

    /** FE per tick. */
    public int getEnergyRate() {
        return ReactorReading.ENERGY_RATE.read(data);
    }

    /** The two buttons beside the control rods. The game sends the click to the server. */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (player.isSpectator() || !stillValid(player) || button != PULL_RODS && button != PUSH_RODS) {
            return false;
        }
        tileEntity.setRods(tileEntity.getSetRods() + (button == PUSH_RODS ? 1 : -1));
        return true;
    }
}
