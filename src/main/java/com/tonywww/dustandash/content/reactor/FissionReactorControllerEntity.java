package com.tonywww.dustandash.content.reactor;

import com.google.common.collect.Queues;
import com.tonywww.dustandash.content.reactor.beam.NeutronBeam;
import com.tonywww.dustandash.content.reactor.beam.NeutronPort;
import com.tonywww.dustandash.content.reactor.item.FissionReactorCoolingUnit;
import com.tonywww.dustandash.content.reactor.item.FissionReactorFuelUnit;
import com.tonywww.dustandash.content.reactor.rules.CoreForm;
import com.tonywww.dustandash.content.reactor.rules.ReactorBalance;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore;
import com.tonywww.dustandash.content.reactor.simulation.ReactorConsumableService;
import com.tonywww.dustandash.content.reactor.simulation.ReactorEnergyDistributor;
import com.tonywww.dustandash.content.reactor.simulation.ReactorOperatingState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureDiagnostic;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureIssue;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureScanner;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureSnapshot;
import com.tonywww.dustandash.content.reactor.simulator.ReactorDesign;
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
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Queue;
import java.util.function.Supplier;

/**
 * The state of a fission reactor. Every fourth tick it checks the structure below and lets the reaction go on by the rules of
 * {@link ReactorBalance}: it changes the temperature, sets neutrons free and turns the heat that the cooling cells carry away
 * into energy. Every tick it gives energy to its neighbours and lets the neutrons out through the ports in the wall.
 */
public class FissionReactorControllerEntity extends BasicMachineEntity implements MenuProvider, DroppableInventory {
    public static final int MAX_ENERGY = 2000000000;
    public static final int MAX_RADIUS = 3;
    public static final int MAX_HEIGHT = 7;
    public static final int MAX_TRANSFER = 400000000;
    /** Work cycles between two looks at the whole structure. In between the reactor goes on with what it has seen. */
    public static final int CYCLES_PER_SCAN = 5;

    /** See {@link #ejectOldItem}. */
    private final ItemStackHandler oldSlot = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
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
    private final ManagedCapability<IEnergyStorage> energyStorageHandler = managedCapability(() -> energyStorage);
    /** The side that gets energy first; it changes every tick. */
    private final Queue<Direction> directionQueue = Queues.newArrayDeque(Direction.Plane.HORIZONTAL);

    /** In degrees. */
    private double temperature;
    private int energy;
    private int radius;
    private int height;
    /** How deep the player has set the control rods, and how deep the redstone signal pushes them. The deeper one counts. */
    private int setRods;
    private int signalRods;
    /** Wear that is not yet a whole point of durability. */
    private double fuelWear;
    private double coolantWear;
    /** What the last look at the structure found, or {@code null} without a reactor. */
    @Nullable
    private ReactorStructureSnapshot structure;
    @Nullable
    private ReactorCore core;
    private CoreForm form = CoreForm.EMPTY;
    private boolean scanned;
    private int cyclesUntilScan;
    private double idealTemperature = ReactorBalance.IDEAL_DEGREES;
    private int efficiency;
    private int neutronRate;
    private int energyRate;
    /** How many of the neutrons somebody took in the last tick. */
    private int neutronsTaken;
    /** The core as it was when its cooling cells were lit. */
    @Nullable
    private ReactorCore glowingCore;
    /** The shell whose cooling cells glow, or 0. */
    private int glowRadius;
    private int glowHeight;
    private int comparatorSignal;
    private ReactorOperatingState operatingState = ReactorOperatingState.SCANNING;
    private ReactorStructureIssue structureIssue = ReactorStructureIssue.NONE;
    private BlockPos problemPos = BlockPos.ZERO;

    protected final ContainerData dataAccess = ReactorReading.send(reading -> switch (reading) {
        case TEMPERATURE -> (int) Math.round(temperature);
        case IDEAL_TEMPERATURE -> (int) Math.round(idealTemperature);
        case EFFICIENCY -> efficiency;
        case RADIUS -> radius;
        case HEIGHT -> height;
        case NEUTRON_RATE -> neutronRate;
        case FUEL_CELL_COUNT -> form.fuelCells();
        case COOLING_CELL_COUNT -> form.coolingCells();
        case WORKING_CELL_COUNT -> form.workingCells();
        case SET_RODS -> setRods;
        case SIGNAL_RODS -> signalRods;
        case ENERGY -> energy;
        case OPERATING_STATE -> operatingState.getId();
        case STRUCTURE_ISSUE -> structureIssue.getId();
        case PROBLEM_X -> problemPos.getX();
        case PROBLEM_Y -> problemPos.getY();
        case PROBLEM_Z -> problemPos.getZ();
        case PORTS -> structure == null ? 0 : structure.ports().size();
        case NEUTRONS_TAKEN -> neutronsTaken;
        case ENERGY_RATE -> energyRate;
    });

    public FissionReactorControllerEntity(BlockPos pos, BlockState state) {
        super(ReactorBlockEntities.FISSION_REACTOR_CONTROLLER_ENTITY.get(), pos, state);
    }

    @Override
    public ItemStackHandler getInventory() {
        return oldSlot;
    }

    static void tick(Level level, BlockPos pos, BlockState state, FissionReactorControllerEntity controller) {
        if (controller.advanceWorkCycle(1)) {
            controller.updateReactorState(level, pos);
            controller.resetWorkCycle();
        }
        controller.ejectOldItem(level);
        controller.sendNeutrons();
        controller.distributeEnergy();
    }

    private void updateReactorState(Level level, BlockPos pos) {
        if (this.cyclesUntilScan-- <= 0) {
            scan(level, pos);
            // Reactors that were loaded together do not all look in the same tick.
            this.cyclesUntilScan = this.scanned ? CYCLES_PER_SCAN - 1 : Math.floorMod(pos.hashCode(), CYCLES_PER_SCAN);
            this.scanned = true;
        }
        this.signalRods = signal(level, pos);
        if (this.structure == null || this.core == null) {
            this.operatingState = ReactorOperatingState.MALFORMED;
            idle();
            return;
        }
        if (this.structure.interfacePos() == null
                || !(level.getBlockEntity(this.structure.interfacePos()) instanceof FissionReactorInterfaceEntity reactorInterface)) {
            this.problemPos = ReactorStructureScanner.getSuggestedInterfacePos(pos, this.radius, this.height);
            this.operatingState = ReactorOperatingState.MISSING_INTERFACE;
            idle();
            return;
        }
        react(level, this.structure, this.core, reactorInterface);
    }

    /** Looks at every block of the reactor. This is the only expensive thing the controller does. */
    private void scan(Level level, BlockPos pos) {
        ReactorStructureDiagnostic diagnostic = ReactorStructureScanner.diagnose(level, pos, MAX_RADIUS, MAX_HEIGHT);
        this.structureIssue = diagnostic.issue();
        this.problemPos = diagnostic.problemPos() == null ? BlockPos.ZERO : diagnostic.problemPos();
        this.structure = diagnostic.structure();
        this.radius = this.structure == null ? 0 : this.structure.radius();
        this.height = this.structure == null ? 0 : this.structure.height();
        ReactorCore core = this.structure == null ? null : ReactorStructureScanner.scanCore(level, pos, this.structure);
        if (core == null) {
            this.form = CoreForm.EMPTY;
        } else if (!core.equals(this.core)) {
            this.form = CoreForm.of(core);
        }
        this.core = core;
        // A cell may have been taken out and put back since the last look.
        this.glowingCore = null;
    }

    /** The redstone signal, but not from the wall below, which may be a block of redstone. */
    private static int signal(Level level, BlockPos pos) {
        int signal = 0;
        for (Direction side : Direction.values()) {
            if (side != Direction.DOWN) {
                signal = Math.max(signal, level.getSignal(pos.relative(side), side));
            }
        }
        return signal;
    }

    /** Nothing reacts and no coolant flows; the reactor only gets colder. */
    private void idle() {
        extinguish();
        settle(new ReactorBalance(CoreForm.EMPTY, null, 0, 0, ReactorConfig.REACTOR.rates()));
        inventoryChanged();
    }

    private void react(Level level, ReactorStructureSnapshot structure, ReactorCore core, FissionReactorInterfaceEntity reactorInterface) {
        ItemStackHandler inventory = reactorInterface.itemStackHandler;
        ItemStack fuel = inventory.getStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT);
        ItemStack coolant = inventory.getStackInSlot(FissionReactorInterfaceEntity.COOLING_INPUT_SLOT);
        ReactorBalance balance = new ReactorBalance(this.form,
            fuel.getItem() instanceof FissionReactorFuelUnit unit ? unit.getTraits() : null,
            coolant.getItem() instanceof FissionReactorCoolingUnit unit ? unit.getStrength() : 0,
            ReactorBalance.reaction(getRods()), ReactorConfig.REACTOR.rates());

        double temperature = settle(balance);
        this.operatingState = operatingState(balance);
        this.energy = (int) Math.min(MAX_ENERGY, (long) this.energy + (long) this.energyRate * this.tickPerOperation);

        this.fuelWear += balance.fuelWear();
        this.coolantWear += balance.coolantWear(temperature);
        eject(level, ReactorConsumableService.damageAndRecycle(fuel, (int) this.fuelWear, level.getRandom(),
            inventory, FissionReactorInterfaceEntity.FUEL_OUTPUT_SLOT, ReactorItems.EMPTY_FUEL_CONTAINER.get()));
        eject(level, ReactorConsumableService.damageAndRecycle(coolant, (int) this.coolantWear, level.getRandom(),
            inventory, FissionReactorInterfaceEntity.COOLING_OUTPUT_SLOT, ReactorItems.EMPTY_FUEL_CONTAINER.get()));
        this.fuelWear -= (int) this.fuelWear;
        this.coolantWear -= (int) this.coolantWear;

        if (balance.isReacting() && balance.cooling() > 0) {
            glow(level, structure, core);
        } else {
            extinguish();
        }
        reactorInterface.inventoryChanged();
        inventoryChanged();
    }

    /** Lets the temperature follow and reads the output from it. Returns it in ideal temperatures. */
    private double settle(ReactorBalance balance) {
        double temperature = balance.next(balance.temperature(this.temperature));
        this.temperature = balance.degrees(temperature);
        if (!balance.isReacting() && this.temperature < 1) {
            this.temperature = 0;
        }
        if (balance.fuel() != null) {
            this.idealTemperature = balance.degrees(1);
        }
        this.efficiency = (int) Math.round(balance.efficiency(temperature) * 100);
        this.neutronRate = (int) Math.round(balance.neutrons(temperature));
        this.energyRate = (int) Math.round(balance.energy(temperature));
        int signal = ReactorBalance.comparator(this.temperature / this.idealTemperature);
        if (signal != this.comparatorSignal && this.level != null) {
            this.comparatorSignal = signal;
            this.level.updateNeighbourForOutputSignal(this.worldPosition, getBlockState().getBlock());
        }
        return temperature;
    }

    private ReactorOperatingState operatingState(ReactorBalance balance) {
        if (this.form.fuelCells() == 0) {
            return ReactorOperatingState.MISSING_FUEL_CELL;
        }
        if (balance.fuel() != null) {
            return balance.isReacting() ? ReactorOperatingState.RUNNING : ReactorOperatingState.SHUT_DOWN;
        }
        return this.temperature > 0 ? ReactorOperatingState.COOLING_DOWN : ReactorOperatingState.WAITING_FOR_FUEL;
    }

    /** Lights the cooling cells that carry heat away and puts out the others, unless it has already done so. */
    private void glow(Level level, ReactorStructureSnapshot structure, ReactorCore core) {
        if (core == this.glowingCore) {
            return;
        }
        if (this.glowRadius != structure.radius() || this.glowHeight != structure.height()) {
            extinguish();
        }
        this.glowRadius = structure.radius();
        this.glowHeight = structure.height();
        this.glowingCore = core;
        light(level, structure, core);
    }

    /** Puts out what this controller has lit. */
    void extinguish() {
        if (this.glowRadius > 0 && this.level != null) {
            light(this.level, new ReactorStructureSnapshot(this.glowRadius, this.glowHeight, null, List.of()), null);
            this.glowRadius = 0;
            this.glowHeight = 0;
            this.glowingCore = null;
        }
    }

    private void light(Level level, ReactorStructureSnapshot structure, @Nullable ReactorCore core) {
        for (int y = 0; y < structure.coreHeight(); y++) {
            for (int z = 0; z < structure.coreWidth(); z++) {
                for (int x = 0; x < structure.coreWidth(); x++) {
                    if (core != null && core.at(x, y, z) != ReactorCore.Cell.COOLING) {
                        continue;
                    }
                    BlockPos cell = structure.corePos(this.worldPosition, x, y, z);
                    BlockState state = level.getBlockState(cell);
                    boolean lit = core != null && core.isCooling(x, y, z);
                    if (state.getBlock() instanceof CoolingCell && state.getValue(CoolingCell.LIT) != lit) {
                        level.setBlock(cell, state.setValue(CoolingCell.LIT, lit), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    public int getRods() {
        return Math.max(this.setRods, this.signalRods);
    }

    /** Sets the control rods, from 0 to {@link ReactorBalance#MAX_RODS}. */
    public void setRods(int rods) {
        this.setRods = Math.max(0, Math.min(ReactorBalance.MAX_RODS, rods));
        inventoryChanged();
    }

    public int getSetRods() {
        return this.setRods;
    }

    /** What the simulator shows of this reactor, or {@code null} if it is not formed. Slots without a unit leave what is in {@code old}. */
    @Nullable
    public ReactorDesign design(ReactorDesign old) {
        ReactorStructureSnapshot structure = this.level == null ? null
            : ReactorStructureScanner.diagnose(this.level, this.worldPosition, MAX_RADIUS, MAX_HEIGHT).structure();
        if (structure == null) {
            return null;
        }
        int fuel = -1;
        int coolant = -1;
        if (structure.interfacePos() != null && this.level.getBlockEntity(structure.interfacePos()) instanceof FissionReactorInterfaceEntity reactorInterface) {
            ItemStackHandler inventory = reactorInterface.itemStackHandler;
            fuel = indexOf(ReactorItems.FUELS, inventory.getStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT));
            coolant = indexOf(ReactorItems.COOLANTS, inventory.getStackInSlot(FissionReactorInterfaceEntity.COOLING_INPUT_SLOT));
        }
        return new ReactorDesign(ReactorStructureScanner.scanCore(this.level, this.worldPosition, structure),
            fuel < 0 ? old.fuel() : fuel, coolant < 0 ? old.coolant() : coolant, getRods());
    }

    private static int indexOf(List<Supplier<Item>> units, ItemStack stack) {
        for (int index = 0; index < units.size(); index++) {
            if (stack.is(units.get(index).get())) {
                return index;
            }
        }
        return -1;
    }

    /** What a comparator shows. */
    public int getComparatorSignal() {
        return this.comparatorSignal;
    }

    /** Only marks the reactor for saving. Comparators hear of it in {@link #settle}, since they read nothing but the temperature. */
    @Override
    public void inventoryChanged() {
        if (this.level != null) {
            this.level.blockEntityChanged(this.worldPosition);
        }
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

    /** Shares the neutrons out among the ports. Those that nobody takes are gone, like all of them without a port. */
    private void sendNeutrons() {
        List<BlockPos> ports = this.structure == null ? List.of() : this.structure.ports();
        int taken = 0;
        if (this.neutronRate > 0 && this.level != null) {
            for (int index = 0; index < ports.size(); index++) {
                int share = this.neutronRate / ports.size() + (index < this.neutronRate % ports.size() ? 1 : 0);
                BlockState state = this.level.getBlockState(ports.get(index));
                if (state.getBlock() instanceof NeutronPort) {
                    taken += NeutronBeam.send(this.level, ports.get(index), state.getValue(NeutronPort.FACING), share, true);
                }
            }
        }
        this.neutronsTaken = taken;
    }

    /** Old versions had a slot for an item that absorbs neutrons. It comes out as soon as the reactor is there again. */
    private void ejectOldItem(Level level) {
        ItemStack stack = this.oldSlot.getStackInSlot(0);
        if (!stack.isEmpty()) {
            this.oldSlot.setStackInSlot(0, ItemStack.EMPTY);
            eject(level, stack);
        }
    }

    /** Drops a stack above the controller, unless it is empty. */
    private void eject(Level level, ItemStack stack) {
        Containers.dropItemStack(level, this.worldPosition.getX(), this.worldPosition.getY() + 1, this.worldPosition.getZ(), stack);
    }

    @Override
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        if (!isRemoved() && capability == PlatformCapabilities.ENERGY) {
            return energyStorageHandler.get().cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        if (PlatformNbt.hasCompound(tag, "inv")) {
            this.oldSlot.deserializeNBT(PlatformNbt.getCompound(tag, "inv"));
        }
        this.temperature = PlatformNbt.getDouble(tag, "temperature");
        this.energy = PlatformNbt.getInt(tag, "energy");
        this.setRods = PlatformNbt.getInt(tag, "rods");
        this.fuelWear = PlatformNbt.getDouble(tag, "fuel_wear");
        this.coolantWear = PlatformNbt.getDouble(tag, "coolant_wear");
        this.glowRadius = PlatformNbt.getInt(tag, "glow_radius");
        this.glowHeight = PlatformNbt.getInt(tag, "glow_height");
    }

    @Override
    protected void saveData(CompoundTag tag) {
        if (!this.oldSlot.getStackInSlot(0).isEmpty()) {
            tag.put("inv", this.oldSlot.serializeNBT());
        }
        tag.putDouble("temperature", this.temperature);
        tag.putInt("energy", this.energy);
        tag.putInt("rods", this.setRods);
        tag.putDouble("fuel_wear", this.fuelWear);
        tag.putDouble("coolant_wear", this.coolantWear);
        tag.putInt("glow_radius", this.glowRadius);
        tag.putInt("glow_height", this.glowHeight);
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
