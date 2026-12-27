package com.tonywww.dustandash.content.reactor.chamber;

import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.ReactorMenus;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.core.gui.WideNumbers;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;

import java.util.List;

public class BombardmentChamberMenu extends AbstractMachineMenu<BombardmentChamberEntity> {
    /** What the four buttons beside the dose add to it. */
    public static final List<Integer> DIAL_BUTTONS = List.of(-BombardmentChamberEntity.LARGE_DIAL_STEP, -BombardmentChamberEntity.DIAL_STEP,
        BombardmentChamberEntity.DIAL_STEP, BombardmentChamberEntity.LARGE_DIAL_STEP);
    /** The button of the first product. */
    public static final int FIRST_AIM = DIAL_BUTTONS.size();

    private static final int DIAL = 0;
    private static final int ABSORBED = 1;
    private static final int NEEDED = 2;
    private static final int BATCH = 3;
    private static final int RATE = 4;
    private static final int STATE = 5;
    private static final int NUMBER_COUNT = 6;

    private final ContainerData data;

    public BombardmentChamberMenu(int id, Inventory playerInventory, BombardmentChamberEntity chamber, ContainerData data) {
        super(ReactorMenus.BOMBARDMENT_CHAMBER.get(), id, playerInventory, chamber, ReactorBlocks.BOMBARDMENT_CHAMBER.get(),
            BombardmentChamberEntity.SLOT_COUNT, 17, 130);
        this.data = data;
        chamber.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            addSlot(new SlotItemHandler(handler, BombardmentChamberEntity.MATERIAL_SLOT, 10, 73));
            for (int slot = 0; slot < 9; slot++) {
                addSlot(new SlotItemHandler(handler, BombardmentChamberEntity.FIRST_ADDITION_SLOT + slot, 35 + slot % 3 * 18, 55 + slot / 3 * 18));
            }
            for (int slot = 0; slot < 9; slot++) {
                addSlot(new SlotItemHandler(handler, BombardmentChamberEntity.FIRST_OUTPUT_SLOT + slot, 135 + slot % 3 * 18, 55 + slot / 3 * 18));
            }
        });
        addDataSlots(data);
    }

    public BombardmentChamberMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, BombardmentChamberEntity.class), WideNumbers.receive(NUMBER_COUNT));
    }

    /** The dose at which the chamber is set, for each item. */
    public int getDial() {
        return WideNumbers.read(data, DIAL);
    }

    public int getAbsorbed() {
        return WideNumbers.read(data, ABSORBED);
    }

    public int getNeeded() {
        return WideNumbers.read(data, NEEDED);
    }

    /** How many items take in neutrons at the moment. */
    public int getBatch() {
        return WideNumbers.read(data, BATCH);
    }

    /** Neutrons per tick. */
    public int getRate() {
        return WideNumbers.read(data, RATE);
    }

    public ChamberState getState() {
        return ChamberState.byId(WideNumbers.read(data, STATE));
    }

    public List<Aim> getAims() {
        return tileEntity.aims();
    }

    /** The recipe the chamber keeps to, or an empty text. */
    public String getRecipeId() {
        return tileEntity.getRecipeId();
    }

    /** The buttons for the dose and the products. The game sends the click to the server. */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (player.isSpectator() || !stillValid(player) || button < 0) {
            return false;
        }
        if (button < FIRST_AIM) {
            tileEntity.setDial(tileEntity.getDial() + DIAL_BUTTONS.get(button));
            return true;
        }
        List<Aim> aims = getAims();
        if (button - FIRST_AIM >= aims.size()) {
            return false;
        }
        tileEntity.aimAt(aims.get(button - FIRST_AIM));
        return true;
    }
}
