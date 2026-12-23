package com.tonywww.dustandash.content.reactor;

import com.google.common.collect.Queues;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.item.FissionReactorCoolingUnit;
import com.tonywww.dustandash.content.reactor.item.FissionReactorFuelUnit;
import com.tonywww.dustandash.content.reactor.simulation.NeutronContainerUpdater;
import com.tonywww.dustandash.content.reactor.simulation.NeutronSlotState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorConsumableService;
import com.tonywww.dustandash.content.reactor.simulation.ReactorCoreSnapshot;
import com.tonywww.dustandash.content.reactor.simulation.ReactorEnergyDistributor;
import com.tonywww.dustandash.content.reactor.simulation.ReactorOperatingState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorPhysicsEngine;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureDiagnostic;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureIssue;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureScanner;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureSnapshot;
import com.tonywww.dustandash.core.machine.BasicMachineEntity;
import com.tonywww.dustandash.core.machine.DroppableInventory;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.machine.IEnergyStorage;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import com.tonywww.dustandash.platform.machine.PlatformCapability;
import com.tonywww.dustandash.platform.machine.PlatformOptional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Queue;

/**
 * The state of a fission reactor. Every fourth tick it checks the structure below and burns fuel, which makes heat and
 * neutrons; neutrons beyond half of the maximum become energy. Every tick it gives energy to its neighbours and one neutron
 * to the container in its only slot.
 */
public class FissionReactorControllerEntity extends BasicMachineEntity implements MenuProvider, DroppableInventory {
    public static final int MAX_HEAT = 50000;
    public static final int MAX_ENERGY = 2000000000;
    public static final int MAX_RADIUS = 3;
    public static final int MAX_HEIGHT = 7;
    public static final int MAX_NEUTRON = 4096;
    public static final int MAX_TRANSFER = 400000000;

    public final ItemStackHandler invItemStackHandler = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };
    /** Neighbours may take energy but not give any. */
    public final IEnergyStorage energyStorage = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            int extracted = Math.min(getEnergyStored(), amount);
            if (!simulate && extracted != 0) {
                energy -= extracted;
                inventoryChanged();
            }
            return extracted;
        }

        @Override
        public int getEnergyStored() {
            return Math.max(0, Math.min(MAX_ENERGY, energy));
        }

        @Override
        public int getMaxEnergyStored() {
            return MAX_ENERGY;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return false;
        }

        @Override
        public void restoreEnergy(int amount) {
            energy = amount;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> invItemStackHandler);
    private final ManagedCapability<IEnergyStorage> energyStorageHandler = managedCapability(() -> energyStorage);
    /** The side that gets energy first; it changes every tick. */
    private final Queue<Direction> directionQueue = Queues.newArrayDeque(Direction.Plane.HORIZONTAL);

    private double heat;
    private int energy;
    private int radius;
    private int height;
    private int neutron;
    private int fuelCellCount;
    private int coolingCellCount;
    private int efficiency;
    private int energyGenerationPerWorkTick;
    private ReactorOperatingState operatingState = ReactorOperatingState.SCANNING;
    private ReactorStructureIssue structureIssue = ReactorStructureIssue.NONE;
    private BlockPos problemPos = BlockPos.ZERO;
    private NeutronSlotState neutronSlotState = NeutronSlotState.EMPTY;

    protected final ContainerData dataAccess = ReactorReading.send(reading -> switch (reading) {
        case HEAT -> (int) heat;
        case EFFICIENCY -> efficiency;
        case RADIUS -> radius;
        case HEIGHT -> height;
        case NEUTRON -> neutron;
        case FUEL_CELL_COUNT -> fuelCellCount;
        case COOLING_CELL_COUNT -> coolingCellCount;
        case ENERGY -> energy;
        case OPERATING_STATE -> operatingState.getId();
        case STRUCTURE_ISSUE -> structureIssue.getId();
        case PROBLEM_X -> problemPos.getX();
        case PROBLEM_Y -> problemPos.getY();
        case PROBLEM_Z -> problemPos.getZ();
        case NEUTRON_SLOT_STATE -> neutronSlotState.getId();
        case ENERGY_RATE -> energyGenerationPerWorkTick;
    });

    public FissionReactorControllerEntity(BlockPos pos, BlockState state) {
        super(ReactorBlockEntities.FISSION_REACTOR_CONTROLLER_ENTITY.get(), pos, state);
    }

    @Override
    public ItemStackHandler getInventory() {
        return invItemStackHandler;
    }

    static void tick(Level level, BlockPos pos, BlockState state, FissionReactorControllerEntity controller) {
        if (controller.advanceWorkCycle(1)) {
            controller.energyGenerationPerWorkTick = 0;
            controller.updateReactorState(level, pos);
            controller.resetWorkCycle();
        }
        controller.neutronBombardment();
        controller.distributeEnergy();
    }

    private void updateReactorState(Level level, BlockPos pos) {
        ReactorStructureDiagnostic diagnostic = ReactorStructureScanner.diagnose(level, pos, MAX_RADIUS, MAX_HEIGHT);
        this.structureIssue = diagnostic.issue();
        this.problemPos = diagnostic.problemPos() == null ? BlockPos.ZERO : diagnostic.problemPos();
        if (!diagnostic.isFormed()) {
            this.radius = 0;
            this.height = 0;
            this.fuelCellCount = 0;
            this.coolingCellCount = 0;
            this.efficiency = 0;
            this.operatingState = ReactorOperatingState.MALFORMED;
            inventoryChanged();
            return;
        }

        ReactorStructureSnapshot structure = diagnostic.structure();
        this.radius = structure.radius();
        this.height = structure.height();
        ReactorCoreSnapshot core = ReactorStructureScanner.scanCore(level, pos, structure);
        this.fuelCellCount = core.fuelCellCount();
        this.coolingCellCount = core.coolingCellCount();
        if (structure.interfacePos() == null
                || !(level.getBlockEntity(structure.interfacePos()) instanceof FissionReactorInterfaceEntity reactorInterface)) {
            this.efficiency = 0;
            this.problemPos = ReactorStructureScanner.getSuggestedInterfacePos(pos, structure.radius(), structure.height());
            this.operatingState = ReactorOperatingState.MISSING_INTERFACE;
            inventoryChanged();
            return;
        }

        ItemStack fuel = reactorInterface.itemStackHandler.getStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT);
        if (this.fuelCellCount == 0) {
            this.operatingState = ReactorOperatingState.MISSING_FUEL_CELL;
        } else if (fuel.getItem() instanceof FissionReactorFuelUnit) {
            this.operatingState = ReactorOperatingState.RUNNING;
        } else {
            this.operatingState = this.heat > 0 ? ReactorOperatingState.COOLING_DOWN : ReactorOperatingState.WAITING_FOR_FUEL;
        }
        runReactorCycle(level, core, reactorInterface);
    }

    private void runReactorCycle(Level level, ReactorCoreSnapshot core, FissionReactorInterfaceEntity reactorInterface) {
        ItemStackHandler inventory = reactorInterface.itemStackHandler;
        ItemStack fuel = inventory.getStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT);
        ItemStack cooling = inventory.getStackInSlot(FissionReactorInterfaceEntity.COOLING_INPUT_SLOT);
        if (fuel.getItem() instanceof FissionReactorFuelUnit fuelUnit) {
            ReactorPhysicsEngine.FueledStep step = ReactorPhysicsEngine.calculateFueledStep(
                core, fuelUnit, cooling.getItem() instanceof FissionReactorCoolingUnit unit ? unit : null,
                this.heat, this.neutron, this.tickPerOperation,
                ReactorConfig.REACTOR.minimumEfficiency.get(), ReactorConfig.REACTOR.maximumEfficiency.get(),
                ReactorConfig.REACTOR.efficiencyMultiplier.get(), ReactorConfig.REACTOR.idealHeatRate.get(), MAX_HEAT);
            this.heat = step.heat();
            this.efficiency = step.efficiency();
            this.neutron = step.neutron();
            this.fuelCellCount = step.fuelCellCount();
            this.coolingCellCount = step.coolingCellCount();
            ReactorConsumableService.damageAndRecycle(fuel, this.fuelCellCount, level.getRandom(),
                inventory, FissionReactorInterfaceEntity.FUEL_OUTPUT_SLOT, ReactorItems.EMPTY_FUEL_CONTAINER.get());
            ReactorConsumableService.damageAndRecycle(cooling, this.coolingCellCount, level.getRandom(),
                inventory, FissionReactorInterfaceEntity.COOLING_OUTPUT_SLOT, ReactorItems.EMPTY_FUEL_CONTAINER.get());
        } else {
            this.heat = ReactorPhysicsEngine.coolDown(this.heat, MAX_HEAT);
        }

        if (this.neutron > MAX_NEUTRON / 2) {
            ReactorPhysicsEngine.EnergyStep step = ReactorPhysicsEngine.convertExcessNeutrons(
                this.neutron, this.energy, MAX_NEUTRON, MAX_ENERGY, ReactorConfig.REACTOR.neutronToEnergyRatio.get());
            this.neutron = step.neutron();
            this.energy = step.energy();
            this.energyGenerationPerWorkTick = step.generatedEnergy();
        }
        reactorInterface.inventoryChanged();
        inventoryChanged();
    }

    private void distributeEnergy() {
        if (this.energy <= 0 || this.level == null) {
            return;
        }
        int remaining = ReactorEnergyDistributor.distribute(this.level, this.worldPosition, this.directionQueue, this.energy, MAX_TRANSFER);
        if (remaining != this.energy) {
            this.energy = remaining;
            inventoryChanged();
        }
    }

    private void neutronBombardment() {
        ItemStack stack = this.invItemStackHandler.getStackInSlot(0);
        if (stack.isEmpty()) {
            this.neutronSlotState = NeutronSlotState.EMPTY;
        } else if (!stack.is(ModTags.Items.NEUTRON_CONTAINER)) {
            this.neutronSlotState = NeutronSlotState.INVALID_ITEM;
        } else if (NeutronContainerUpdater.isFull(stack)) {
            this.neutronSlotState = NeutronSlotState.FULL;
        } else if (this.neutron <= 0) {
            this.neutronSlotState = NeutronSlotState.WAITING_FOR_NEUTRONS;
        } else {
            NeutronContainerUpdater.UpdateResult result = NeutronContainerUpdater.absorbOne(stack);
            if (result.absorbed()) {
                this.neutron--;
            }
            this.neutronSlotState = NeutronContainerUpdater.isFull(stack) ? NeutronSlotState.FULL : NeutronSlotState.ABSORBING;
            if (result.changed()) {
                inventoryChanged();
            }
        }
    }

    @Override
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        if (!isRemoved() && capability == PlatformCapabilities.ENERGY) {
            return energyStorageHandler.get().cast();
        }
        if (!isRemoved() && capability == PlatformCapabilities.ITEM_HANDLER) {
            return handler.get().cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        this.invItemStackHandler.deserializeNBT(PlatformNbt.getCompound(tag, "inv"));
        this.heat = PlatformNbt.getDouble(tag, "heat");
        this.energy = PlatformNbt.getInt(tag, "energy");
        this.neutron = PlatformNbt.getInt(tag, "neutron");
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.put("inv", this.invItemStackHandler.serializeNBT());
        tag.putDouble("heat", this.heat);
        tag.putInt("energy", this.energy);
        tag.putInt("neutron", this.neutron);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("screen.dustandash.fission_reactor_controller");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new FissionReactorControllerContainerMenu(id, playerInventory, this, dataAccess);
    }
}
