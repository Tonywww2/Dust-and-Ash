package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.machine.ionizer.IonizerRecipe;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.beam.NeutronContainerEntity;
import com.tonywww.dustandash.content.reactor.chamber.Aim;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentChamberEntity;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentChamberMenu;
import com.tonywww.dustandash.content.reactor.chamber.ChamberState;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.reactor.item.ItemNeutrons;
import com.tonywww.dustandash.content.reactor.ray.NeutronRayGun;
import com.tonywww.dustandash.core.machine.MachineBlock;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import com.tonywww.dustandash.platform.machine.IItemHandler;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.TreeMap;
import java.util.function.Supplier;

/** What the bombardment chamber makes of items, how long it takes, and what it does when something is missing. */
final class ChamberTests {
    /** More neutrons than any chamber takes in a tick. */
    private static final int STRONG_BEAM = 100_000;
    /** The chamber always takes its neutrons within this time. */
    private static final int LONG = 10_000;

    private ChamberTests() {
    }

    static void register() {
        PlatformGameTests.register("chamber/makes", 20, ChamberTests::makes);
        PlatformGameTests.register("chamber/capture", 20, ChamberTests::capture);
        PlatformGameTests.register("chamber/keeps_recipe", 20, ChamberTests::keepsRecipe);
        PlatformGameTests.register("chamber/old_items", 20, ChamberTests::oldItems);
        PlatformGameTests.register("chamber/automation", 20, ChamberTests::automation);
        PlatformGameTests.register("chamber/passes_on", 20, ChamberTests::passesOn);
        PlatformGameTests.register("chamber/buttons", 20, ChamberTests::buttons);
        PlatformGameTests.register("chamber/crystals", 20, ChamberTests::crystals);
        PlatformGameTests.register("chamber/charges", 20, ChamberTests::charges);
    }

    private static BombardmentChamberEntity place(GameTestContext context, BlockPos pos, Direction direction) {
        BombardmentChamberEntity chamber = MachineTests.place(context, pos, ReactorBlocks.BOMBARDMENT_CHAMBER, BombardmentChamberEntity.class);
        context.level().setBlockAndUpdate(pos, ReactorBlocks.BOMBARDMENT_CHAMBER.get().defaultBlockState().setValue(MachineBlock.FACING, direction));
        return chamber;
    }

    /** A chamber that takes as many neutrons as one can. */
    static void busy(GameTestContext context, BlockPos pos, Direction direction) {
        put(place(context, pos, direction), new ItemStack(Items.COAL_BLOCK, 64), new ItemStack(MaterialItems.ELECTRON.get(), 64));
    }

    private static void put(BombardmentChamberEntity chamber, ItemStack material, ItemStack... additions) {
        ItemStackHandler slots = chamber.getInventory();
        slots.setStackInSlot(BombardmentChamberEntity.MATERIAL_SLOT, material);
        for (int index = 0; index < additions.length; index++) {
            slots.setStackInSlot(BombardmentChamberEntity.FIRST_ADDITION_SLOT + index, additions[index]);
        }
    }

    /** Lets a strong beam shine until the chamber takes nothing any more. Returns how many neutrons it took and in how many ticks. */
    private static String shine(GameTestContext context, BombardmentChamberEntity chamber) {
        int total = 0;
        for (int tick = 0; tick < LONG; tick++) {
            MachineTests.tick(chamber, 1);
            int taken = chamber.receiveNeutrons(Direction.NORTH, STRONG_BEAM, true);
            if (taken == 0) {
                return total + " " + tick;
            }
            total += taken;
        }
        context.check(false, "The chamber never finishes");
        return "";
    }

    private static String outputs(BombardmentChamberEntity chamber) {
        TreeMap<String, Integer> counts = new TreeMap<>();
        for (int slot = BombardmentChamberEntity.FIRST_OUTPUT_SLOT; slot < BombardmentChamberEntity.SLOT_COUNT; slot++) {
            ItemStack stack = chamber.getInventory().getStackInSlot(slot);
            if (!stack.isEmpty()) {
                counts.merge(stack.getItem().toString().replaceAll(".*:", ""), stack.getCount(), Integer::sum);
            }
        }
        return counts.toString();
    }

    private static ItemStack slot(BombardmentChamberEntity chamber, int slot) {
        return chamber.getInventory().getStackInSlot(slot);
    }

    /** A full stack takes as long as one item, which is eight seconds. */
    private static void makes(GameTestContext context) {
        BombardmentChamberEntity chamber = place(context, context.center(), Direction.NORTH);
        MachineTests.tick(chamber, 1);
        context.checkEqual(ChamberState.EMPTY, chamber.getState(), "State without material");
        put(chamber, new ItemStack(Items.COAL_BLOCK), new ItemStack(MaterialItems.ELECTRON.get()));
        MachineTests.tick(chamber, 1);
        context.checkEqual(ChamberState.WAITING_FOR_NEUTRONS, chamber.getState(), "State without neutrons");
        context.checkEqual("1280 160 {diamond_block=1}", shine(context, chamber) + " " + outputs(chamber), "Neutrons, ticks and result of one item");
        put(chamber, new ItemStack(Items.COAL_BLOCK, 64), new ItemStack(MaterialItems.ELECTRON.get(), 63));
        context.checkEqual("80640 160 {diamond_block=64}", shine(context, chamber) + " " + outputs(chamber), "Neutrons, ticks and result of a stack");
        context.checkEqual(1, slot(chamber, BombardmentChamberEntity.MATERIAL_SLOT).getCount(), "Coal without an electron");
        context.checkEqual(ChamberState.MISSING_ADDITIONS, chamber.getState(), "State without electrons");

        put(chamber, new ItemStack(Items.COAL_BLOCK, 64), new ItemStack(MaterialItems.ELECTRON.get(), 64));
        for (int slot = BombardmentChamberEntity.FIRST_OUTPUT_SLOT; slot < BombardmentChamberEntity.SLOT_COUNT; slot++) {
            chamber.getInventory().setStackInSlot(slot, new ItemStack(Items.DIAMOND_BLOCK, 64));
        }
        context.checkEqual("0 0 OUTPUT_FULL", shine(context, chamber) + " " + chamber.getState(), "With full slots for the results");
        chamber.getInventory().setStackInSlot(BombardmentChamberEntity.FIRST_OUTPUT_SLOT, new ItemStack(Items.DIAMOND_BLOCK, 54));
        context.checkEqual("12800 160 54", shine(context, chamber) + " " + slot(chamber, BombardmentChamberEntity.MATERIAL_SLOT).getCount(), "With room for ten results");
        put(chamber, new ItemStack(Items.DIRT));
        MachineTests.tick(chamber, 1);
        context.checkEqual(ChamberState.NO_RECIPE, chamber.getState(), "State with dirt");
    }

    /** The more neutrons a metal captures, the heavier it gets. The dose decides where it stops. */
    private static void capture(GameTestContext context) {
        String[][] steps = {{"320", "0 0 {}"}, {"480", "480 60 {electron=1, nickel_ingot=1}"}, {"1280", "1280 160 {copper_ingot=1, electron=1}"},
            {"8000", "1280 160 {copper_ingot=1, electron=1}"}, {"8320", "8320 1040 {electron=1, silver_ingot=1}"},
            {"22560", "22560 2820 {electron=1, gold_ingot=1}"}, {"24160", "24160 3020 {electron=1, lead_ingot=1}"}};
        for (String[] step : steps) {
            BombardmentChamberEntity chamber = place(context, context.center(), Direction.NORTH);
            chamber.setDial(Integer.parseInt(step[0]));
            put(chamber, new ItemStack(Items.IRON_INGOT));
            context.checkEqual(step[1], shine(context, chamber) + " " + outputs(chamber), "Neutrons, ticks and result with the dose " + step[0]);
            if (step[1].startsWith("0")) {
                context.checkEqual(ChamberState.DOSE_TOO_LOW, chamber.getState(), "State with the dose " + step[0]);
            }
            context.level().removeBlock(context.center(), false);
        }
    }

    /** When the additions run out, the chamber waits for more instead of turning the rest of the material into something else. */
    private static void keepsRecipe(GameTestContext context) {
        BombardmentChamberEntity chamber = place(context, context.center(), Direction.NORTH);
        put(chamber, new ItemStack(Items.IRON_INGOT, 10), new ItemStack(MaterialItems.ELECTRON.get(), 3));
        context.checkEqual("6400 160 {titanium_ingot=6}", shine(context, chamber) + " " + outputs(chamber), "Neutrons, ticks and result");
        context.checkEqual(ChamberState.MISSING_ADDITIONS, chamber.getState(), "State without electrons");
        BombardmentChamberEntity loaded = (BombardmentChamberEntity) context.reload(chamber);
        MachineTests.tick(loaded, 1);
        context.checkEqual(ChamberState.MISSING_ADDITIONS, loaded.getState(), "State without electrons after the world was saved");

        chamber.setDial(chamber.getDial());
        context.checkEqual("6400 160 {copper_ingot=5, electron=5, titanium_ingot=6}", shine(context, chamber) + " " + outputs(chamber), "After the player set the dose");
    }

    /** Neutrons that an item absorbed in an older version count. */
    private static void oldItems(GameTestContext context) {
        BombardmentChamberEntity chamber = place(context, context.center(), Direction.NORTH);
        for (int neutrons : new int[]{ItemNeutrons.MOST, 640}) {
            ItemStack coal = new ItemStack(Items.COAL_BLOCK);
            CompoundTag tag = new CompoundTag();
            tag.putInt(ItemNeutrons.TAG, neutrons);
            PlatformItemData.write(coal, tag);
            put(chamber, coal, new ItemStack(MaterialItems.ELECTRON.get()));
            int left = ItemNeutrons.MOST - neutrons;
            context.checkEqual(left + " " + left / BombardmentChamberEntity.NEUTRONS_PER_ITEM, shine(context, chamber), "Neutrons and ticks for coal with " + neutrons);
            context.check(slot(chamber, BombardmentChamberEntity.MATERIAL_SLOT).isEmpty(), "The coal is still there");
        }
        context.checkEqual("{diamond_block=2}", outputs(chamber), "Results");
    }

    /** Hoppers put things where they belong and leave room for the other additions. */
    private static void automation(GameTestContext context) {
        BombardmentChamberEntity chamber = place(context, context.center(), Direction.NORTH);
        IItemHandler side = MachineTests.items(chamber, Direction.UP);
        ItemStack electrons = new ItemStack(MaterialItems.ELECTRON.get(), 64);
        int filled = 0;
        for (int slot = BombardmentChamberEntity.FIRST_ADDITION_SLOT; slot < BombardmentChamberEntity.FIRST_OUTPUT_SLOT; slot++) {
            filled += side.insertItem(slot, electrons.copy(), false).isEmpty() ? 1 : 0;
        }
        context.checkEqual(BombardmentChamberEntity.MOST_SLOTS_PER_ADDITION, filled, "Slots with electrons");
        context.checkEqual(64, side.insertItem(BombardmentChamberEntity.MATERIAL_SLOT, new ItemStack(Items.DIRT, 64), false).getCount(), "Dirt that does not fit");
        context.check(side.insertItem(BombardmentChamberEntity.MATERIAL_SLOT, new ItemStack(Items.COAL_BLOCK, 64), false).isEmpty(), "Coal does not fit");
        context.checkEqual(1, side.insertItem(BombardmentChamberEntity.FIRST_OUTPUT_SLOT, new ItemStack(Items.COAL_BLOCK), false).getCount(), "Coal among the results");
        context.check(side.extractItem(BombardmentChamberEntity.MATERIAL_SLOT, 1, false).isEmpty(), "Material came out");
        shine(context, chamber);
        context.checkEqual(64, side.extractItem(BombardmentChamberEntity.FIRST_OUTPUT_SLOT, 64, false).getCount(), "Results that come out");
    }

    /** What one chamber does not need gets to the next, and what no chamber needs into a container. */
    private static void passesOn(GameTestContext context) {
        BlockPos pos = context.center();
        BombardmentChamberEntity first = place(context, pos, Direction.NORTH);
        BombardmentChamberEntity second = place(context, pos.north(), Direction.NORTH);
        NeutronContainerEntity last = NeutronTests.container(context, pos.north(2), Direction.NORTH);
        put(first, new ItemStack(Items.COAL_BLOCK, 2), new ItemStack(MaterialItems.ELECTRON.get(), 2));
        put(second, new ItemStack(Items.COAL_BLOCK, 4), new ItemStack(MaterialItems.ELECTRON.get(), 4));
        MachineTests.tick(first, 1);
        MachineTests.tick(second, 1);
        context.checkEqual(100, first.receiveNeutrons(Direction.NORTH, 100, true), "Neutrons that are used");
        context.checkEqual(100 - 6 * BombardmentChamberEntity.NEUTRONS_PER_ITEM, last.getNeutrons(), "Neutrons for the container");

        NeutronContainerEntity source = NeutronTests.container(context, pos.south(), Direction.NORTH);
        source.setNeutrons(1000);
        MachineTests.tick(first, 1);
        MachineTests.tick(second, 1);
        MachineTests.tick(source, 1);
        context.checkEqual(1000 - 6 * BombardmentChamberEntity.NEUTRONS_PER_ITEM, source.getNeutrons(), "Neutrons left in the container before the chambers");
    }

    /** An item that keeps neutrons is filled and lands among the products. What it already has is not lost, and an unfinished one can be taken out. */
    private static void charges(GameTestContext context) {
        BombardmentChamberEntity chamber = place(context, context.center(), Direction.NORTH);
        NeutronRayGun gun = (NeutronRayGun) ReactorItems.NEUTRON_RAY_GUN.get();
        long now = context.level().getGameTime();
        ItemStack stack = new ItemStack(gun);
        context.check(chamber.getInventory().isItemValid(BombardmentChamberEntity.MATERIAL_SLOT, stack), "The chamber does not take a gun");
        gun.setNeutrons(stack, 126_464, now);
        put(chamber, stack);
        MachineTests.tick(chamber, 1);
        context.checkEqual(ChamberState.WAITING_FOR_NEUTRONS, chamber.getState(), "State without neutrons");
        context.checkEqual(512, chamber.receiveNeutrons(Direction.NORTH, STRONG_BEAM, true), "Neutrons in a tick");
        MachineTests.tick(chamber, 1);
        context.checkEqual(ChamberState.CHARGING, chamber.getState(), "State with neutrons");
        context.checkEqual(126_976, gun.neutrons(slot(chamber, BombardmentChamberEntity.MATERIAL_SLOT), now), "Neutrons in the gun after a tick");
        context.checkEqual("1024 2", shine(context, chamber), "Neutrons and ticks for the rest");
        context.check(slot(chamber, BombardmentChamberEntity.MATERIAL_SLOT).isEmpty(), "The full gun stays where it is");
        context.checkEqual(128_000, gun.neutrons(slot(chamber, BombardmentChamberEntity.FIRST_OUTPUT_SLOT), now), "Neutrons in the full gun");
        MachineTests.tick(chamber, 1);
        context.checkEqual(ChamberState.EMPTY, chamber.getState(), "State afterwards");
    }

    /** The buttons change the dose and choose a product. */
    private static void buttons(GameTestContext context) {
        BombardmentChamberEntity chamber = place(context, context.center(), Direction.NORTH);
        put(chamber, new ItemStack(Items.IRON_INGOT));
        ServerPlayer player = context.playerAt(context.center().above());
        try {
            BombardmentChamberMenu menu = (BombardmentChamberMenu) chamber.createMenu(1, player.getInventory(), player);
            StringBuilder dials = new StringBuilder();
            for (int button : new int[]{0, 2, 3, 1}) {
                context.check(menu.clickMenuButton(player, context.sendButton(1, button)), "Button " + button + " does nothing");
                dials.append(menu.getDial()).append(' ');
            }
            context.checkEqual("160 320 1920 1760 ", dials.toString(), "Doses");
            List<Aim> aims = menu.getAims();
            context.checkEqual(9, aims.size(), "Products of iron");
            for (int index = 0; index < aims.size(); index++) {
                context.check(menu.clickMenuButton(player, context.sendButton(1, BombardmentChamberMenu.FIRST_AIM + index)), "No product " + index);
                context.checkEqual(aims.get(index).step().dose(), menu.getDial(), "Dose of " + aims.get(index).step().results());
            }
            context.check(!menu.clickMenuButton(player, BombardmentChamberMenu.FIRST_AIM + aims.size()), "A button without a product");
            context.checkEqual(menu.getDial(), ((BombardmentChamberEntity) context.reload(chamber)).getDial(), "Dose after the world was saved");
        } finally {
            context.removePlayer(player);
        }
    }

    /** The light, dark and void crystals have no other source than neutrons, and the forged halos and the Void Ring need them. */
    private static void crystals(GameTestContext context) {
        ItemStack light = bombard(context, new ItemStack(ElementItems.APOTHEOSIS_CRYSTAL.get()), new ItemStack(MaterialItems.SOUL_OF_LIGHT.get(), 6),
            new ItemStack(MaterialItems.ELECTRON.get(), 2));
        checkMakes(context, light, ElementItems.ETERNAL_LIGHT_CRYSTAL, EquipmentItems.LIGHT_FORGED_HALO);
        ItemStack dark = bombard(context, new ItemStack(ElementItems.DEPRAVITY_CRYSTAL.get()), new ItemStack(MaterialItems.PURE_DARKNESS.get(), 6),
            new ItemStack(MaterialItems.ELECTRON.get(), 2));
        checkMakes(context, dark, ElementItems.FOREVER_DARK_CRYSTAL, EquipmentItems.DARK_FORGED_HALO);
        ItemStack nothing = bombard(context, light, dark, new ItemStack(MaterialItems.PURE_ENERGY.get()), new ItemStack(MaterialItems.ELECTRON.get(), 4));
        checkMakes(context, nothing, ElementItems.VOID_CRYSTAL, EquipmentItems.VOID_RING);
    }

    private static ItemStack bombard(GameTestContext context, ItemStack material, ItemStack... additions) {
        BombardmentChamberEntity chamber = place(context, context.center(), Direction.NORTH);
        put(chamber, material, additions);
        shine(context, chamber);
        ItemStack result = slot(chamber, BombardmentChamberEntity.FIRST_OUTPUT_SLOT).copy();
        context.level().removeBlock(context.center(), false);
        return result;
    }

    private static void checkMakes(GameTestContext context, ItemStack made, Supplier<Item> crystal, Supplier<Item> curio) {
        context.check(made.is(crystal.get()) && made.getCount() == 1, made + " instead of " + crystal.get());
        context.check(IonizerRecipe.KIND.all(context.level()).stream().map(PlatformRecipes.Loaded::recipe)
            .anyMatch(recipe -> recipe.results().stream().anyMatch(result -> result.is(curio.get()))
                && recipe.ingredients().stream().anyMatch(ingredient -> ingredient.test(made))), "The Ionizer makes no " + curio.get() + " of " + made);
    }
}
