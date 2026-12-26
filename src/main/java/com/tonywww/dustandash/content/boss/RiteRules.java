package com.tonywww.dustandash.content.boss;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.api.RiteApi;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.content.boss.rules.RiteState.Needs;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.data.PlatformData;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.StreamSupport;

/**
 * What a ritual consists of and what it takes, as a data pack says it. A ritual keeps those it has begun with, whatever happens to the
 * data packs. Blocks and items are written as {@code "namespace:path"}, or {@code "#namespace:path"} for all of a tag.
 *
 * @param json     what all of this was read from
 * @param after    what the altar has become once the name was written; empty if it stays the same
 * @param gems     by their elements
 * @param crystals light and dark, or none
 * @param tool     what the name is carved with
 * @param others   the steps for which there is nothing on the ground
 */
public record RiteRules(JsonObject json, String altar, String after, String source, boolean clears, int blocks, List<String> gems, List<String> crystals,
                        boolean bleeds, String tool, List<Other> others) {
    private static final String FILE = "rites/avatar_of_azathoth.json";
    public static final String CLEAR = "clear";
    public static final String BUILD = "build";
    public static final String GEMS = "gems";
    public static final String CRYSTALS = "crystals";
    public static final String BLOOD = "blood";
    public static final String NAME = "name";
    /** Something that the altar takes. There may be more than one of these. */
    public static final String OFFER = "offer";
    private static final int MOST_BLOCKS = 64;
    private static final int MOST_ITEMS = 64;

    private static Object version;
    @Nullable
    private static RiteRules loaded;

    /** Something for the altar, or the step of another mod, which has no {@code item}. */
    public record Other(String type, JsonObject options, String item, int count) {
    }

    /**
     * Those of the data packs as they are now. If the file of a data pack cannot be used that of the one below it counts; without any
     * file, null, there are no rituals.
     */
    @Nullable
    public static RiteRules of(MinecraftServer server) {
        if (PlatformData.version(server) != version) {
            version = PlatformData.version(server);
            loaded = null;
            for (JsonElement file : PlatformData.read(server, FILE)) {
                try {
                    loaded = usable(file);
                    break;
                } catch (RuntimeException wrong) {
                    ModInfo.LOGGER.error("The ritual in data/{}/{} cannot be used: {}", ModInfo.MOD_ID, FILE, wrong.getMessage());
                }
            }
        }
        return loaded;
    }

    /** The same as {@link #parse}, but fails if this server does not know one of the steps. */
    public static RiteRules usable(JsonElement file) {
        RiteRules rules = parse(file);
        rules.others.forEach(other -> check(!other.item.isEmpty() || RiteApi.step(other.type) != null, "there are no steps \"" + other.type + "\""));
        return rules;
    }

    /** Fails if it cannot be read, with the reason. */
    public static RiteRules parse(JsonElement element) {
        JsonObject json = GsonHelper.convertToJsonObject(element, "ritual");
        List<JsonObject> steps = StreamSupport.stream(GsonHelper.getAsJsonArray(json, "steps").spliterator(), false)
            .map(step -> GsonHelper.convertToJsonObject(step, "step")).toList();
        Set<String> types = new HashSet<>();
        int blocks = 0;
        List<String> gems = List.of();
        List<String> crystals = List.of();
        String tool = "";
        List<Other> others = new ArrayList<>();
        for (JsonObject step : steps) {
            String type = GsonHelper.getAsString(step, "type");
            check(types.add(type) || type.equals(OFFER), "there is more than one step \"" + type + "\"");
            switch (type) {
                case CLEAR, BLOOD -> {
                }
                case BUILD -> {
                    blocks = GsonHelper.getAsInt(step, "blocks");
                    check(blocks > 0 && blocks <= MOST_BLOCKS, "\"blocks\" has to be from 1 to " + MOST_BLOCKS);
                }
                case GEMS -> {
                    gems = StreamSupport.stream(GsonHelper.getAsJsonArray(step, "items").spliterator(), false).map(item -> item(GsonHelper.convertToString(item, "item"))).toList();
                    check(!gems.isEmpty() && gems.size() <= RiteState.CIRCLES.size(), "there have to be 1 to " + RiteState.CIRCLES.size() + " gems");
                }
                case CRYSTALS -> crystals = List.of(item(GsonHelper.getAsString(step, "light")), item(GsonHelper.getAsString(step, "dark")));
                case NAME -> tool = item(GsonHelper.getAsString(step, "tool"));
                case OFFER -> {
                    int count = GsonHelper.getAsInt(step, "count", 1);
                    check(count > 0 && count <= MOST_ITEMS, "\"count\" has to be from 1 to " + MOST_ITEMS);
                    others.add(new Other(type, step, item(GsonHelper.getAsString(step, "item")), count));
                }
                default -> others.add(new Other(type, step, "", 1));
            }
        }
        check(!steps.isEmpty() && GsonHelper.getAsString(steps.get(steps.size() - 1), "type").equals(NAME), "the last step has to be \"" + NAME + "\"");
        check(!types.contains(CLEAR) || GsonHelper.getAsString(steps.get(0), "type").equals(CLEAR), "\"" + CLEAR + "\" has to be the first step");
        check(others.size() <= RiteState.MOST_OTHERS, "there are more than " + RiteState.MOST_OTHERS + " other steps");
        return new RiteRules(json, block(GsonHelper.getAsString(json, "altar")), GsonHelper.getAsString(json, "altar_after", ""), block(GsonHelper.getAsString(json, "source")),
            types.contains(CLEAR), blocks, gems, crystals, types.contains(BLOOD), tool, List.copyOf(others));
    }

    private static void check(boolean condition, String wrong) {
        if (!condition) {
            throw new IllegalArgumentException(wrong);
        }
    }

    private static String item(String name) {
        check(!PlatformItems.named(name).isEmpty(), "there is no item \"" + name + "\"");
        return name;
    }

    private static String block(String name) {
        check(!PlatformItems.blocksNamed(name).isEmpty(), "there is no block \"" + name + "\"");
        return name;
    }

    static boolean is(ItemStack stack, String name) {
        return PlatformItems.named(name).contains(stack.getItem());
    }

    static boolean is(BlockState block, String name) {
        return PlatformItems.blocksNamed(name).contains(block.getBlock());
    }

    /** What is left of the altar. */
    BlockState after(BlockState altar) {
        List<Block> blocks = after.isEmpty() ? List.of() : PlatformItems.blocksNamed(after);
        return blocks.isEmpty() ? altar : blocks.get(0).defaultBlockState();
    }

    /** For the {@link RiteState}. */
    public Needs needs() {
        return new Needs(clears, blocks, gems.size(), !crystals.isEmpty(), bleeds, others.stream().map(Other::count).toList());
    }

    /** Whether there is a step of this type. */
    public boolean has(String type) {
        return StreamSupport.stream(GsonHelper.getAsJsonArray(json, "steps").spliterator(), false)
            .anyMatch(step -> GsonHelper.getAsString(step.getAsJsonObject(), "type").equals(type));
    }
}
