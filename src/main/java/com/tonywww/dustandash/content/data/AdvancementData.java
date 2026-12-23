package com.tonywww.dustandash.content.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.world.WorldBlocks;
import com.tonywww.dustandash.content.world.WorldItems;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.core.datagen.RecipeJson;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** Writes the advancements: a tree in which each one is named after the item it takes. */
public final class AdvancementData {
    private static final String ROOT = "entry";
    private static final String TASK = "task";
    private static final String GOAL = "goal";
    private static final String CHALLENGE = "challenge";
    private static final int EXPERIENCE = 10;

    private final PlatformDatagen.Output out;

    private AdvancementData(PlatformDatagen.Output out) {
        this.out = out;
    }

    public static void write(PlatformDatagen.Output out) {
        AdvancementData advancements = new AdvancementData(out);
        advancements.root();
        advancements.dust();
        advancements.machines();
    }

    private void dust() {
        String dustSource = item(ROOT, WorldBlocks.DUST_SOURCE, TASK);
        item(dustSource, MaterialItems.MANTLE_MIXTURE, TASK);
        String sharpenFlint = item(ROOT, EquipmentItems.SHARPEN_FLINT, TASK);
        String bloodyFlint = item(sharpenFlint, MaterialItems.BLOODY_FLINT, TASK);
        item(bloodyFlint, EquipmentItems.FLINT_PICKAXE, CHALLENGE);
    }

    private void machines() {
        String handVacuum = item("bloody_flint", WorldItems.HAND_VACUUM, TASK);
        String energizedCobblestone = item(handVacuum, MaterialBlocks.ENERGIZED_COBBLESTONE, TASK);
        item(handVacuum, WorldItems.IRON_VACUUM, CHALLENGE);
        String integratedBlock = item(energizedCobblestone, MachineBlocks.INTEGRATED_BLOCK, GOAL);
        item(integratedBlock, MachineBlocks.ASH_COLLECTOR, GOAL);
        item(integratedBlock, MachineBlocks.MILLING_MACHINE, CHALLENGE);
        String integratedFrame1 = item(integratedBlock, MachineBlocks.INTEGRATED_FRAME_1, CHALLENGE);
        String ashSteelIngot = item(integratedFrame1, MaterialItems.ASH_STEEL_INGOT, TASK);
        item(integratedFrame1, ElementItems.REPRODUCE_DUST, TASK);
        item(ashSteelIngot, MachineBlocks.CENTRIFUGE, CHALLENGE);
        String darkEnergyCollapser = item(ashSteelIngot, MaterialItems.DARK_ENERGY_COLLAPSER, TASK);
        item(ashSteelIngot, MachineBlocks.INTEGRATED_FRAME_2, CHALLENGE);
        item(darkEnergyCollapser, MachineBlocks.INTEGRATED_FRAME_3, CHALLENGE);
        String ionizer = item(darkEnergyCollapser, MachineBlocks.IONIZER, TASK);
        String titaniumScrap = item(ionizer, MaterialItems.TITANIUM_SCRAP, CHALLENGE);
        item(titaniumScrap, MaterialBlocks.NETHERITE_MUD, TASK);
        item(titaniumScrap, MaterialItems.TITANIUM_ALUMINUM_ALLOY, TASK);
        item(titaniumScrap, MaterialItems.TITANIUM_TUNGSTEN_ALLOY, TASK);
    }

    /** Every player gets the first one at once. */
    private void root() {
        JsonObject json = new JsonObject();
        JsonObject display = display(ROOT, MaterialItems.ASH, GOAL);
        display.addProperty("background", ModInfo.MOD_ID + ":textures/gui/advancements/backgrounds/dust_and_ash.png");
        json.add("display", display);
        save(ROOT, json, "minecraft:tick", new JsonObject());
    }

    private String item(String parent, Supplier<? extends ItemLike> item, String frame) {
        String name = PlatformRegistry.name(item);
        JsonObject json = new JsonObject();
        json.addProperty("parent", ModInfo.MOD_ID + ":" + parent);
        json.add("display", display(name, item, frame));
        JsonObject rewards = new JsonObject();
        rewards.addProperty("experience", EXPERIENCE);
        json.add("rewards", rewards);

        JsonArray ids = new JsonArray();
        ids.add(RecipeJson.id(item.get()));
        JsonObject predicate = new JsonObject();
        predicate.add("items", ids);
        JsonArray items = new JsonArray();
        items.add(predicate);
        JsonObject conditions = new JsonObject();
        conditions.add("items", items);
        save(name, json, "minecraft:inventory_changed", conditions);
        return name;
    }

    private static JsonObject display(String name, Supplier<? extends ItemLike> item, String frame) {
        JsonObject icon = RecipeJson.item(item);
        if (new ItemStack(item.get()).isDamageableItem()) {
            // The game gives every new tool this data.
            icon.addProperty("nbt", "{Damage:0}");
        }
        JsonObject display = new JsonObject();
        display.add("icon", icon);
        display.add("title", translation(name + ".title"));
        display.add("description", translation(name + ".description"));
        display.addProperty("frame", frame);
        display.addProperty("show_toast", true);
        display.addProperty("announce_to_chat", true);
        display.addProperty("hidden", false);
        return display;
    }

    private static JsonObject translation(String key) {
        JsonObject text = new JsonObject();
        text.addProperty("translate", "dustandash.advancements." + key);
        return text;
    }

    private void save(String name, JsonObject json, String trigger, JsonObject conditions) {
        JsonObject requirement = new JsonObject();
        requirement.addProperty("trigger", trigger);
        requirement.add("conditions", conditions);
        JsonObject criteria = new JsonObject();
        criteria.add("requirement", requirement);
        json.add("criteria", criteria);

        JsonArray anyOf = new JsonArray();
        anyOf.add("requirement");
        JsonArray requirements = new JsonArray();
        requirements.add(anyOf);
        json.add("requirements", requirements);
        json.addProperty("sends_telemetry_event", true);
        out.write(PlatformDatagen.Kind.ADVANCEMENT, ModInfo.MOD_ID + ":" + name, json);
    }
}
