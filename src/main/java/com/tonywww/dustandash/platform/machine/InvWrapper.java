package com.tonywww.dustandash.platform.machine;

//? if <26.1 {
import net.minecraft.world.Container;
//?}

/** A vanilla container seen as item slots. Only up to 1.21.1: from 26.1 on menus use the container's own slots. */
//? if forge {
public class InvWrapper extends net.minecraftforge.items.wrapper.InvWrapper implements IItemHandler {
//?}
//? if neoforge && <26.1 {
/*public class InvWrapper extends net.neoforged.neoforge.items.wrapper.InvWrapper implements IItemHandler {
*///?}
//? if <26.1 {
    public InvWrapper(Container inventory) {
        super(inventory);
    }
}
//?}
