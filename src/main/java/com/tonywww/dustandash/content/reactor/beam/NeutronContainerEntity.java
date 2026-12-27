package com.tonywww.dustandash.content.reactor.beam;

import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.reactor.ReactorBlockEntities;
import com.tonywww.dustandash.core.gui.WideNumbers;
import com.tonywww.dustandash.core.machine.DroppableInventory;
import com.tonywww.dustandash.core.machine.MachineBlock;
import com.tonywww.dustandash.core.machine.SyncedBlockEntity;
import com.tonywww.dustandash.platform.data.PlatformNbt;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/** The neutrons in a container. They decay into electrons and hydrogen, also while nobody is near. */
public class NeutronContainerEntity extends SyncedBlockEntity implements MenuProvider, DroppableInventory, NeutronReceiver {
    public static final int CAPACITY = 1 << 26;
    /** How many neutrons have to decay for one electron and one hydrogen. */
    public static final int DECAYS_PER_ITEM = 51_200;
    public static final int ELECTRON_SLOT = 0;
    public static final int HYDROGEN_SLOT = 1;
    public static final int SLOT_COUNT = 2;
    private static final int MOST_COMPARATOR_SIGNAL = 15;
    /** Over how many ticks the rates on the screen are averaged. */
    private static final int RATE_TICKS = 20;

    public final ItemStackHandler itemStackHandler = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> itemStackHandler);

    private int neutrons;
    /** Less than one neutron. */
    private double decayRest;
    /** Decayed neutrons that are not yet enough for an electron and a hydrogen. */
    private int decayed;
    /** When the container was last at work, or 0. */
    private long lastTick;
    private int comparatorSignal;
    private int received;
    private int sent;
    private int rateTicks;
    private int receivedRate;
    private int sentRate;

    protected final ContainerData dataAccess = WideNumbers.send(this::getNeutrons, () -> receivedRate, () -> sentRate, this::getDecayRate);

    public NeutronContainerEntity(BlockPos pos, BlockState state) {
        super(ReactorBlockEntities.NEUTRON_CONTAINER_ENTITY.get(), pos, state);
    }

    public ContainerGrade getGrade() {
        return getBlockState().getBlock() instanceof NeutronContainer container ? container.getGrade() : ContainerGrade.PLAIN;
    }

    public int getNeutrons() {
        return neutrons;
    }

    public void setNeutrons(int neutrons) {
        this.neutrons = Math.max(0, Math.min(CAPACITY, neutrons));
        showLevel();
        inventoryChanged();
    }

    private int getDecayRate() {
        return (int) Math.round(neutrons * getGrade().decay(1));
    }

    public int getComparatorSignal() {
        return neutrons == 0 ? 0 : 1 + (int) ((long) neutrons * (MOST_COMPARATOR_SIGNAL - 1) / CAPACITY);
    }

    static void tick(Level level, BlockPos pos, BlockState state, NeutronContainerEntity container) {
        long time = level.getGameTime();
        container.decay(container.lastTick == 0 ? 1 : time - container.lastTick);
        container.lastTick = time;

        int gone = NeutronBeam.send(level, pos, state.getValue(MachineBlock.FACING), container.neutrons, false);
        container.neutrons -= gone;
        container.sent += gone;
        if (++container.rateTicks >= RATE_TICKS) {
            container.receivedRate = container.received / container.rateTicks;
            container.sentRate = container.sent / container.rateTicks;
            container.received = 0;
            container.sent = 0;
            container.rateTicks = 0;
        }
        container.showLevel();
        if (container.neutrons > 0 || gone > 0) {
            container.inventoryChanged();
        }
    }

    /** Lets {@code ticks} pass for the neutrons. */
    public void decay(long ticks) {
        decayRest += neutrons * getGrade().decay(ticks);
        int gone = Math.min(neutrons, (int) decayRest);
        decayRest = neutrons == gone ? 0 : decayRest - gone;
        neutrons -= gone;
        decayed += gone;
        int items = decayed / DECAYS_PER_ITEM;
        if (items > 0) {
            decayed %= DECAYS_PER_ITEM;
            collect(ELECTRON_SLOT, MaterialItems.ELECTRON, items);
            collect(HYDROGEN_SLOT, MaterialItems.HYDROGEN, items);
        }
    }

    /** What does not fit in is lost. */
    private void collect(int slot, Supplier<Item> item, int count) {
        ItemStack held = itemStackHandler.getStackInSlot(slot);
        ItemStack stack = new ItemStack(item.get());
        stack.setCount(Math.min(stack.getMaxStackSize(), held.getCount() + count));
        itemStackHandler.setStackInSlot(slot, stack);
    }

    /** Only marks the container for saving. Comparators hear of it in {@link #showLevel}. */
    @Override
    public void inventoryChanged() {
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    /** Shows how full it is: the glow inside and the comparator. */
    private void showLevel() {
        if (level == null) {
            return;
        }
        int highest = NeutronContainer.LEVEL.getPossibleValues().size() - 1;
        int glow = neutrons == 0 ? 0 : 1 + (int) ((long) neutrons * (highest - 1) / CAPACITY);
        BlockState state = getBlockState();
        if (state.getBlock() instanceof NeutronContainer && state.getValue(NeutronContainer.LEVEL) != glow) {
            level.setBlock(worldPosition, state.setValue(NeutronContainer.LEVEL, glow), Block.UPDATE_CLIENTS);
        }
        int signal = getComparatorSignal();
        if (signal != comparatorSignal) {
            comparatorSignal = signal;
            level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    @Override
    public boolean isOpenTo(Direction direction) {
        return direction == getBlockState().getValue(MachineBlock.FACING);
    }

    /** Keeps what a reactor has to spare. What does not fit in, and what comes from another container, flies on. */
    @Override
    public int receiveNeutrons(Direction direction, int amount, boolean surplus) {
        int taken = surplus ? Math.min(amount, CAPACITY - neutrons) : 0;
        neutrons += taken;
        received += taken;
        return taken + (level == null ? 0 : NeutronBeam.send(level, worldPosition, direction, amount - taken, surplus));
    }

    @Override
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        return !isRemoved() && capability == PlatformCapabilities.ITEM_HANDLER ? handler.get().cast() : super.getCapability(capability, side);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        itemStackHandler.deserializeNBT(PlatformNbt.getCompound(tag, "inv"));
        neutrons = PlatformNbt.getInt(tag, "neutrons");
        decayed = PlatformNbt.getInt(tag, "decayed");
        decayRest = PlatformNbt.getDouble(tag, "decay_rest");
        lastTick = PlatformNbt.getLong(tag, "last_tick");
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.put("inv", itemStackHandler.serializeNBT());
        tag.putInt("neutrons", neutrons);
        tag.putInt("decayed", decayed);
        tag.putDouble("decay_rest", decayRest);
        tag.putLong("last_tick", lastTick);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new NeutronContainerMenu(id, playerInventory, this, dataAccess);
    }

    @Override
    public ItemStackHandler getInventory() {
        return itemStackHandler;
    }
}
