package com.tonywww.dustandash.content.reactor.chamber;

import com.tonywww.dustandash.content.reactor.ReactorBlockEntities;
import com.tonywww.dustandash.content.reactor.beam.NeutronBeam;
import com.tonywww.dustandash.content.reactor.beam.NeutronReceiver;
import com.tonywww.dustandash.content.reactor.item.ItemNeutrons;
import com.tonywww.dustandash.core.gui.WideNumbers;
import com.tonywww.dustandash.core.machine.DroppableInventory;
import com.tonywww.dustandash.core.machine.MachineBlock;
import com.tonywww.dustandash.core.machine.RestrictedItemHandler;
import com.tonywww.dustandash.core.machine.SyncedBlockEntity;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.machine.IItemHandler;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import com.tonywww.dustandash.platform.machine.PlatformCapability;
import com.tonywww.dustandash.platform.machine.PlatformOptional;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes.Loaded;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The material in the beam and what becomes of it. All items take in neutrons at the same time, so a full stack is as fast as a
 * single item if the beam is strong enough. The chamber keeps to its recipe until something lies in it that the recipe has no
 * use for, so a hopper that is late does not turn the material into something else.
 */
public class BombardmentChamberEntity extends SyncedBlockEntity implements MenuProvider, DroppableInventory, NeutronReceiver {
    public static final int MATERIAL_SLOT = 0;
    public static final int FIRST_ADDITION_SLOT = 1;
    public static final int FIRST_OUTPUT_SLOT = 10;
    public static final int SLOT_COUNT = 19;
    /** How many slots the same addition may fill, so that there is room for the others. */
    public static final int MOST_SLOTS_PER_ADDITION = 6;
    /** How many neutrons an item absorbs in a tick at most. */
    public static final int NEUTRONS_PER_ITEM = 8;
    /** How many neutrons an item that keeps them takes in a tick at most: as many as a whole stack of others. */
    public static final int CHARGE_RATE = 64 * NEUTRONS_PER_ITEM;
    public static final int DIAL_STEP = 160;
    public static final int LARGE_DIAL_STEP = 1600;
    public static final int MAX_DIAL = 40_960;
    private static final int TICKS_PER_SECOND = 20;

    public final ItemStackHandler itemStackHandler = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            outdated = true;
            inventoryChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == MATERIAL_SLOT ? isMaterial(stack)
                : slot < FIRST_OUTPUT_SLOT && isAddition(stack) && hasRoomBesides(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> itemStackHandler);
    private final ManagedCapability<IItemHandler> automation = managedCapability(
        () -> new RestrictedItemHandler(itemStackHandler, slot -> slot < FIRST_OUTPUT_SLOT, slot -> slot >= FIRST_OUTPUT_SLOT));

    private int dial = ItemNeutrons.MOST;
    /** The recipe the chamber keeps to, or an empty text. */
    private String recipeId = "";
    /** The items that take in neutrons at the moment, and how many they have absorbed together. */
    private int batch;
    private int absorbed;

    /** What the last look at the slots found. */
    @Nullable
    private BombardmentRecipe recipe;
    @Nullable
    private BombardmentRecipe.Step step;
    private int crafts;
    private int needed;
    private ChamberState state = ChamberState.EMPTY;
    private boolean outdated = true;
    /** Whether the material is an item that keeps the neutrons, and those that are not yet in it. */
    private boolean charging;
    private int charge;
    /** What the chamber still takes in this tick. */
    private int demand;
    private int received;
    private int rate;

    protected final ContainerData dataAccess = WideNumbers.send(() -> dial, () -> absorbed, () -> needed, () -> batch, () -> rate, () -> state.ordinal());

    public BombardmentChamberEntity(BlockPos pos, BlockState state) {
        super(ReactorBlockEntities.BOMBARDMENT_CHAMBER_ENTITY.get(), pos, state);
    }

    static void tick(Level level, BlockPos pos, BlockState state, BombardmentChamberEntity chamber) {
        boolean second = Math.floorMod(level.getGameTime() + pos.hashCode(), TICKS_PER_SECOND) == 0;
        if (second) {
            chamber.rate = chamber.received / TICKS_PER_SECOND;
            chamber.received = 0;
        }
        if (chamber.outdated || second) {
            chamber.plan(level);
        }
        if (chamber.charging) {
            chamber.charge(level);
        }
        if (chamber.crafts > 0 && chamber.absorbed >= chamber.needed) {
            chamber.finish();
            chamber.plan(level);
        }
        if (chamber.crafts > 0) {
            chamber.demand = Math.min(chamber.batch * NEUTRONS_PER_ITEM, chamber.needed - chamber.absorbed);
            chamber.state = chamber.rate > 0 || chamber.received > 0 ? ChamberState.WORKING : ChamberState.WAITING_FOR_NEUTRONS;
        } else if (chamber.charging) {
            chamber.demand = Math.min(CHARGE_RATE, chamber.needed - chamber.absorbed);
            chamber.state = chamber.rate > 0 || chamber.received > 0 ? ChamberState.CHARGING : ChamberState.WAITING_FOR_NEUTRONS;
        } else {
            chamber.demand = 0;
        }
        boolean lit = chamber.state == ChamberState.WORKING || chamber.state == ChamberState.CHARGING;
        if (state.getValue(BombardmentChamber.LIT) != lit) {
            level.setBlock(pos, state.setValue(BombardmentChamber.LIT, lit), Block.UPDATE_CLIENTS);
        }
    }

    /** Finds out what can be made and how many neutrons that takes. */
    private void plan(Level level) {
        outdated = false;
        crafts = 0;
        needed = 0;
        ItemStack material = itemStackHandler.getStackInSlot(MATERIAL_SLOT);
        charging = material.getItem() instanceof NeutronStore;
        if (charging) {
            keepTo(null);
            batch = 1;
            return;
        }
        List<ItemStack> additions = additions();
        Loaded<BombardmentRecipe> chosen = remembered(level, material, additions);
        if (chosen == null) {
            chosen = choose(Aim.find(level, material, additions));
        }
        keepTo(chosen);
        if (material.isEmpty()) {
            batch = 0;
            absorbed = 0;
            state = ChamberState.EMPTY;
            return;
        }
        if (recipe == null) {
            state = ChamberState.NO_RECIPE;
            return;
        }
        if (step == null) {
            state = ChamberState.DOSE_TOO_LOW;
            return;
        }
        int possible = material.getCount() / recipe.material().count();
        int[] counts = new int[recipe.additions().size()];
        for (ItemStack stack : additions) {
            counts[recipe.additionOf(stack)] += stack.getCount();
        }
        for (int index = 0; index < counts.length; index++) {
            possible = Math.min(possible, counts[index] / recipe.additions().get(index).count());
        }
        if (possible == 0) {
            state = ChamberState.MISSING_ADDITIONS;
            return;
        }
        crafts = roomFor(step.results(), possible);
        if (crafts == 0) {
            state = ChamberState.OUTPUT_FULL;
            return;
        }
        int items = crafts * recipe.material().count();
        if (items < batch) {
            absorbed = (int) ((long) absorbed * items / batch);
        }
        batch = items;
        needed = items * Math.max(0, step.dose() - ItemNeutrons.get(material));
    }

    /** Fills an item that keeps neutrons. A full one goes to the products if there is room, otherwise it is kept full. */
    private void charge(Level level) {
        ItemStack stack = itemStackHandler.getStackInSlot(MATERIAL_SLOT).copy();
        NeutronStore store = (NeutronStore) stack.getItem();
        needed = store.neutronCapacity(stack);
        absorbed = Math.min(needed, store.neutrons(stack, level.getGameTime()) + charge);
        charge = 0;
        store.setNeutrons(stack, absorbed, level.getGameTime());
        List<ItemStack> outputs = outputs();
        if (absorbed >= needed && put(outputs, stack, stack.getCount())) {
            setOutputs(outputs);
            itemStackHandler.setStackInSlot(MATERIAL_SLOT, ItemStack.EMPTY);
            plan(level);
        } else {
            itemStackHandler.setStackInSlot(MATERIAL_SLOT, stack);
            outdated = false;
        }
    }

    /** The recipe the chamber keeps to, unless something lies in it that the recipe has no use for. */
    @Nullable
    private Loaded<BombardmentRecipe> remembered(Level level, ItemStack material, List<ItemStack> additions) {
        if (recipeId.isEmpty()) {
            return null;
        }
        for (Loaded<BombardmentRecipe> loaded : BombardmentRecipe.KIND.all(level)) {
            if (loaded.id().equals(recipeId)) {
                boolean fits = (material.isEmpty() || loaded.recipe().material().ingredient().test(material)) && loaded.recipe().allows(additions);
                return fits ? loaded : null;
            }
        }
        return null;
    }

    /** The furthest that the dose gets, or the nearest if it gets nowhere. */
    @Nullable
    private Loaded<BombardmentRecipe> choose(List<Aim> aims) {
        Loaded<BombardmentRecipe> chosen = aims.isEmpty() ? null : aims.get(0).source();
        int reached = 0;
        for (Aim aim : aims) {
            if (aim.step().dose() <= dial && aim.step().dose() > reached) {
                reached = aim.step().dose();
                chosen = aim.source();
            }
        }
        return chosen;
    }

    private void keepTo(@Nullable Loaded<BombardmentRecipe> chosen) {
        String id = chosen == null ? "" : chosen.id();
        recipe = chosen == null ? null : chosen.recipe();
        int reached = recipe == null ? -1 : recipe.stepAt(dial);
        step = reached < 0 ? null : recipe.steps().get(reached);
        if (!id.equals(recipeId)) {
            recipeId = id;
            batch = 0;
            absorbed = 0;
            syncToClient();
        }
    }

    /** The material has all its neutrons: takes out what the recipe needs and puts in what it gives. */
    private void finish() {
        BombardmentRecipe recipe = this.recipe;
        List<ItemStack> results = step.results();
        take(MATERIAL_SLOT, recipe.material().count() * crafts);
        for (int index = 0; index < recipe.additions().size(); index++) {
            int left = recipe.additions().get(index).count() * crafts;
            for (int slot = FIRST_ADDITION_SLOT; slot < FIRST_OUTPUT_SLOT && left > 0; slot++) {
                ItemStack stack = itemStackHandler.getStackInSlot(slot);
                if (!stack.isEmpty() && recipe.additionOf(stack) == index) {
                    int taken = Math.min(left, stack.getCount());
                    take(slot, taken);
                    left -= taken;
                }
            }
        }
        List<ItemStack> outputs = outputs();
        results.forEach(result -> put(outputs, result, result.getCount() * crafts));
        setOutputs(outputs);
        batch = 0;
        absorbed = 0;
    }

    private void setOutputs(List<ItemStack> outputs) {
        for (int index = 0; index < outputs.size(); index++) {
            itemStackHandler.setStackInSlot(FIRST_OUTPUT_SLOT + index, outputs.get(index));
        }
    }

    private void take(int slot, int count) {
        ItemStack rest = itemStackHandler.getStackInSlot(slot).copy();
        rest.shrink(count);
        itemStackHandler.setStackInSlot(slot, rest);
    }

    /** How many times {@code results} fit into the output slots, at most {@code most} times. */
    private int roomFor(List<ItemStack> results, int most) {
        int fits = 0;
        int tooMany = most + 1;
        while (tooMany - fits > 1) {
            int times = (fits + tooMany) / 2;
            List<ItemStack> outputs = outputs();
            if (results.stream().allMatch(result -> put(outputs, result, result.getCount() * times))) {
                fits = times;
            } else {
                tooMany = times;
            }
        }
        return fits;
    }

    /** Copies of what lies in the output slots. */
    private List<ItemStack> outputs() {
        List<ItemStack> outputs = new ArrayList<>();
        for (int slot = FIRST_OUTPUT_SLOT; slot < SLOT_COUNT; slot++) {
            outputs.add(itemStackHandler.getStackInSlot(slot).copy());
        }
        return outputs;
    }

    /** Adds {@code count} of an item to {@code slots}. Returns whether all of them fit. */
    private static boolean put(List<ItemStack> slots, ItemStack item, int count) {
        for (int pass = 0; pass < 2 && count > 0; pass++) {
            for (int index = 0; index < slots.size() && count > 0; index++) {
                ItemStack held = slots.get(index);
                if (pass == 0 ? !held.isEmpty() && PlatformItems.sameStack(held, item) : held.isEmpty()) {
                    int moved = Math.min(count, item.getMaxStackSize() - held.getCount());
                    if (moved > 0) {
                        ItemStack stack = item.copy();
                        stack.setCount(held.getCount() + moved);
                        slots.set(index, stack);
                        count -= moved;
                    }
                }
            }
        }
        return count == 0;
    }

    private List<ItemStack> additions() {
        List<ItemStack> additions = new ArrayList<>();
        for (int slot = FIRST_ADDITION_SLOT; slot < FIRST_OUTPUT_SLOT; slot++) {
            ItemStack stack = itemStackHandler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                additions.add(stack);
            }
        }
        return additions;
    }

    private boolean isMaterial(ItemStack stack) {
        return stack.getItem() instanceof NeutronStore
            || level != null && BombardmentRecipe.KIND.all(level).stream().anyMatch(loaded -> loaded.recipe().material().ingredient().test(stack));
    }

    private boolean isAddition(ItemStack stack) {
        return level != null && BombardmentRecipe.KIND.all(level).stream().anyMatch(loaded -> loaded.recipe().additionOf(stack) >= 0);
    }

    private boolean hasRoomBesides(int slot, ItemStack stack) {
        int used = 0;
        for (int other = FIRST_ADDITION_SLOT; other < FIRST_OUTPUT_SLOT; other++) {
            if (other != slot && PlatformItems.sameStack(itemStackHandler.getStackInSlot(other), stack)) {
                used++;
            }
        }
        return used < MOST_SLOTS_PER_ADDITION;
    }

    /** Everything the player can choose from: what can be made of the contents, and all steps of the recipe the chamber keeps to. */
    public List<Aim> aims() {
        if (level == null) {
            return List.of();
        }
        List<Aim> aims = new ArrayList<>(Aim.find(level, itemStackHandler.getStackInSlot(MATERIAL_SLOT), additions()));
        if (aims.stream().noneMatch(aim -> aim.source().id().equals(recipeId))) {
            BombardmentRecipe.KIND.all(level).stream().filter(loaded -> loaded.id().equals(recipeId)).forEach(loaded -> aims.addAll(Aim.all(loaded)));
            aims.sort(Aim.ORDER);
        }
        return aims;
    }

    public String getRecipeId() {
        return recipeId;
    }

    public int getDial() {
        return dial;
    }

    public ChamberState getState() {
        return state;
    }

    /** Sets the dose. The chamber looks again for a recipe that fits. */
    public void setDial(int dose) {
        dial = Math.max(DIAL_STEP, Math.min(MAX_DIAL, dose));
        if (level != null) {
            List<Aim> aims = Aim.find(level, itemStackHandler.getStackInSlot(MATERIAL_SLOT), additions());
            keepTo(choose(aims));
        }
        outdated = true;
        inventoryChanged();
    }

    /** Sets the dose and the recipe to those of a product. */
    public void aimAt(Aim aim) {
        dial = Math.min(MAX_DIAL, aim.step().dose());
        keepTo(aim.source());
        outdated = true;
        inventoryChanged();
    }

    @Override
    public boolean isOpenTo(Direction direction) {
        return direction == getBlockState().getValue(MachineBlock.FACING);
    }

    /** Takes in what the material can absorb. The rest flies on. */
    @Override
    public int receiveNeutrons(Direction direction, int amount, boolean surplus) {
        int taken = Math.min(amount, demand);
        if (taken > 0) {
            demand -= taken;
            if (charging) {
                charge += taken;
            } else {
                absorbed += taken;
            }
            received += taken;
            inventoryChanged();
        }
        return taken + (level == null ? 0 : NeutronBeam.send(level, worldPosition, direction, amount - taken, surplus));
    }

    /** Only marks the chamber for saving; it has no comparator signal. */
    @Override
    public void inventoryChanged() {
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    @Override
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        if (isRemoved() || capability != PlatformCapabilities.ITEM_HANDLER) {
            return super.getCapability(capability, side);
        }
        return side == null ? handler.get().cast() : automation.get().cast();
    }

    @Override
    protected void loadData(CompoundTag tag) {
        itemStackHandler.deserializeNBT(PlatformNbt.getCompound(tag, "inv"));
        dial = Math.max(DIAL_STEP, Math.min(MAX_DIAL, PlatformNbt.getInt(tag, "dial")));
        recipeId = PlatformNbt.getString(tag, "recipe");
        batch = PlatformNbt.getInt(tag, "batch");
        absorbed = PlatformNbt.getInt(tag, "absorbed");
        outdated = true;
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.put("inv", itemStackHandler.serializeNBT());
        tag.putInt("dial", dial);
        tag.putString("recipe", recipeId);
        tag.putInt("batch", batch);
        tag.putInt("absorbed", absorbed);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new BombardmentChamberMenu(id, playerInventory, this, dataAccess);
    }

    @Override
    public ItemStackHandler getInventory() {
        return itemStackHandler;
    }
}
