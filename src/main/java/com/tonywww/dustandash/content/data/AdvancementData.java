package com.tonywww.dustandash.content.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.content.boss.Chapter;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.illumiarm.IllumiarmItems;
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

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/** Writes the advancements: a tree in which each one is named after the item it takes, but for those of the {@link Chapter}. */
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
        advancements.illumiarm();
        advancements.chapter();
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

    /** The code gives them. */
    private void illumiarm() {
        shown("ash_steel_ingot", "illumiarm_assembled", IllumiarmItems.ASH_STEEL_ILLUMIARM, GOAL, "assembled");
        shown("illumiarm_assembled", "illumiarm_reaction", IllumiarmItems.SMELT_CORE, TASK, "reaction");
    }

    private void shown(String parent, String name, Supplier<? extends ItemLike> icon, String frame, String criterion) {
        save(name, below(parent, display(name, icon, frame)), List.of(criterion), "minecraft:impossible", new JsonObject());
    }

    /** The code gives the later ones. */
    private void chapter() {
        String book = item("centrifuge", Chapter.BOOK, GOAL);
        given(book, Chapter.ALL_READ, Chapter.BOOK, IntStream.rangeClosed(1, Chapter.LEAVES).mapToObj(String::valueOf).toList());
        given(Chapter.ALL_READ, Chapter.NAME_WRITTEN, MaterialItems.BLOODY_FLINT, List.of(Chapter.REQUIREMENT));
        given(Chapter.NAME_WRITTEN, Chapter.AVATAR_SLAIN, ElementItems.VOID_CRYSTAL, List.of(Chapter.REQUIREMENT));
    }

    /** Every player gets the first one at once. */
    private void root() {
        JsonObject json = new JsonObject();
        JsonObject display = display(ROOT, MaterialItems.ASH, GOAL);
        display.addProperty("background", ModInfo.MOD_ID + ":textures/gui/advancements/backgrounds/dust_and_ash.png");
        json.add("display", display);
        save(ROOT, json, List.of(Chapter.REQUIREMENT), "minecraft:tick", new JsonObject());
    }

    private String item(String parent, Supplier<? extends ItemLike> item, String frame) {
        String name = PlatformRegistry.name(item);
        JsonArray ids = new JsonArray();
        ids.add(RecipeJson.id(item.get()));
        JsonObject predicate = new JsonObject();
        predicate.add("items", ids);
        JsonArray items = new JsonArray();
        items.add(predicate);
        JsonObject conditions = new JsonObject();
        conditions.add("items", items);
        save(name, below(parent, display(name, item, frame)), List.of(Chapter.REQUIREMENT), "minecraft:inventory_changed", conditions);
        return name;
    }

    /** One that nobody sees before they have it, unless it can be got bit by bit. */
    private void given(String parent, String name, Supplier<? extends ItemLike> icon, List<String> criteria) {
        JsonObject display = display(name, icon, CHALLENGE);
        display.addProperty("hidden", criteria.size() == 1);
        save(name, below(parent, display), criteria, "minecraft:impossible", new JsonObject());
    }

    private static JsonObject below(String parent, JsonObject display) {
        JsonObject json = new JsonObject();
        json.addProperty("parent", ModInfo.MOD_ID + ":" + parent);
        json.add("display", display);
        JsonObject rewards = new JsonObject();
        rewards.addProperty("experience", EXPERIENCE);
        json.add("rewards", rewards);
        return json;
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

    /** All of the criteria have to be met, and each of them with the same trigger. */
    private void save(String name, JsonObject json, List<String> names, String trigger, JsonObject conditions) {
        JsonObject criteria = new JsonObject();
        JsonArray requirements = new JsonArray();
        for (String criterion : names) {
            JsonObject requirement = new JsonObject();
            requirement.addProperty("trigger", trigger);
            requirement.add("conditions", conditions);
            criteria.add(criterion, requirement);
            JsonArray anyOf = new JsonArray();
            anyOf.add(criterion);
            requirements.add(anyOf);
        }
        json.add("criteria", criteria);
        json.add("requirements", requirements);
        json.addProperty("sends_telemetry_event", true);
        out.write(PlatformDatagen.Kind.ADVANCEMENT, ModInfo.MOD_ID + ":" + name, json);
    }
}
