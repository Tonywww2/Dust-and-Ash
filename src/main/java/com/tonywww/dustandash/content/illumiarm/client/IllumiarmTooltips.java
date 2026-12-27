package com.tonywww.dustandash.content.illumiarm.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.api.IllumiarmApi.Installed;
import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.part.Body;
import com.tonywww.dustandash.content.illumiarm.part.Core;
import com.tonywww.dustandash.content.illumiarm.part.Form;
import com.tonywww.dustandash.content.illumiarm.part.Mark;
import com.tonywww.dustandash.content.illumiarm.part.Part;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.content.illumiarm.part.Petal;
import com.tonywww.dustandash.content.illumiarm.part.Reaction;
import com.tonywww.dustandash.platform.client.ClientHooks;
import com.tonywww.dustandash.platform.client.PlatformClient;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Explains Illumiarms and their parts. The texts are the translations {@code illumiarm.<namespace>.<folder>.<path>.summary} and
 * {@code ….detail.<number>}. A detail names the numbers it wants of the part's file, so that it always says what holds on the server:
 * {@code {effects.0.radius}} is one, {@code {lasts|s}} makes seconds of ticks, {@code {armor|%}} a percentage, {@code {damage|d}} counts
 * the options for damage in, and {@code *} before one of these letters the strength of a core.
 */
public final class IllumiarmTooltips {
    private static final String KEY = "illumiarm.dustandash.";
    private static final Pattern VALUE = Pattern.compile("\\{([a-z0-9_.]+)(?:\\|([^}]*))?}");
    private static final int TICKS = 20;

    private IllumiarmTooltips() {
    }

    static void bootstrap() {
        PlatformClient.onItemTooltip(IllumiarmTooltips::apply);
    }

    private static void apply(ItemStack stack, List<Component> tooltip) {
        Parts parts = Parts.received();
        Loadout loadout = Loadout.of(stack, parts);
        Part part = loadout == null ? parts.of(stack.getItem()) : null;
        if (loadout == null && part == null) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        boolean detailed = ClientHooks.isAltDown();
        if (loadout != null) {
            lines.addAll(describe(parts, loadout, detailed));
        } else {
            lines.addAll(describe(parts, part, detailed));
        }
        if (!detailed) {
            lines.add(Component.translatable("tooltip.dustandash.system.hold_alt", Component.literal("Alt").withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY));
        }
        tooltip.addAll(Math.min(1, tooltip.size()), lines);
    }

    /** What is on an Illumiarm. */
    private static List<Component> describe(Parts parts, Loadout loadout, boolean detailed) {
        List<Component> lines = new ArrayList<>();
        Body body = loadout.body();
        if (detailed) {
            lines.addAll(describe(parts, body, true));
            lines.add(Component.translatable(KEY + "keys", key(IllumiarmKeys.SWITCH.label()), key(IllumiarmKeys.BLOOM.label())).withStyle(ChatFormatting.GRAY));
            return lines;
        }
        MutableComponent forms = Component.empty();
        List<Installed> installed = loadout.build().forms();
        for (int index = 0; index < installed.size(); index++) {
            Form form = parts.form(installed.get(index).part());
            MutableComponent name = form == null ? lost() : Parts.name(Part.Kind.FORM, form.id()).copy();
            forms.append(index == 0 ? Component.empty() : Component.literal(" · "))
                .append(form != null && index == loadout.build().form() ? name.withStyle(ChatFormatting.YELLOW) : name);
        }
        lines.add(line(Part.Kind.FORM, installed.isEmpty() ? none() : forms));
        if (loadout.build().mirror() != null) {
            lines.add(line(Part.Kind.MIRROR, name(loadout.build().mirror(), parts.mirror(loadout.build().mirror().part()))));
        }
        if (loadout.build().core() != null) {
            lines.add(line(Part.Kind.CORE, name(loadout.build().core(), parts.core(loadout.build().core().part()))));
        }
        for (Installed petal : loadout.build().petals()) {
            lines.add(line(Part.Kind.PETAL, name(petal, parts.petal(petal.part()))));
        }
        lines.add(Component.translatable(KEY + "assemble").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    private static Component line(Part.Kind kind, Component what) {
        return Component.translatable(KEY + "line", Parts.title(kind), what).withStyle(ChatFormatting.GRAY);
    }

    /** The name of a part that is on an Illumiarm, also if its file is gone. */
    static MutableComponent name(Installed installed, Part part) {
        ItemStack item = Loadout.item(installed);
        MutableComponent name = item.isEmpty() ? Component.literal(installed.part()) : item.getHoverName().copy();
        return part == null ? lost().append(" ").append(name) : name;
    }

    private static MutableComponent lost() {
        return Component.translatable(KEY + "lost").withStyle(ChatFormatting.RED);
    }

    private static MutableComponent none() {
        return Component.translatable(KEY + "none");
    }

    /** What a part does, below its name. */
    public static List<Component> describe(Parts parts, Part part, boolean detailed) {
        List<Component> lines = new ArrayList<>();
        Part.Kind kind = Parts.kind(part);
        lines.add((part instanceof Petal petal ? Component.translatable(KEY + "cost_of", Parts.title(kind), petal.cost()) : Parts.title(kind).copy()).withStyle(ChatFormatting.DARK_AQUA));
        if (part instanceof Core core) {
            describe(parts, core, detailed, lines);
            return lines;
        }
        if (!detailed) {
            texts(part, "summary", parts.json(part), 1, ChatFormatting.WHITE, lines);
            return lines;
        }
        details(parts, part, 1, lines);
        if (part instanceof Petal petal && petal.flower() != null) {
            lines.add(growth(petal.flower()));
        }
        return lines;
    }

    private static void describe(Parts parts, Core core, boolean detailed, List<Component> lines) {
        Mark attack = parts.mark(core.attack());
        Mark skill = parts.mark(core.skill());
        if (attack == null || skill == null) {
            return;
        }
        lines.add((attack == skill ? Component.translatable(KEY + "core.one", name(attack))
            : Component.translatable(KEY + "core.two", name(attack), name(skill))).withStyle(ChatFormatting.WHITE));
        if (detailed) {
            describe(parts, attack, core.strength(), lines);
            if (attack != skill) {
                describe(parts, skill, core.strength(), lines);
            }
        }
        Reaction reaction = parts.reaction(core.attack(), core.skill());
        if (reaction != null) {
            lines.add(Component.translatable(KEY + "core.reaction", Parts.name(Part.Kind.REACTION, reaction.id()).copy().withStyle(ChatFormatting.YELLOW))
                .withStyle(ChatFormatting.WHITE));
            if (detailed) {
                details(parts, reaction, 1, lines);
            }
        }
    }

    /** What a mark does, behind its name. */
    private static void describe(Parts parts, Mark mark, double strength, List<Component> lines) {
        int first = lines.size();
        details(parts, mark, strength, lines);
        Component name = name(mark);
        if (lines.size() == first) {
            lines.add(name);
        } else {
            lines.set(first, Component.empty().append(name).append(Component.literal(" · ").withStyle(ChatFormatting.GRAY)).append(lines.get(first)));
        }
    }

    /** The name of a mark in its colour. */
    public static Component name(Mark mark) {
        return Parts.name(Part.Kind.MARK, mark.id()).copy().withStyle(style -> style.withColor(mark.color()));
    }

    /** When and how fast a flower grows into a petal. */
    public static Component growth(Petal.Flower flower) {
        Component minutes = value(number(4D * flower.stageTicks() / TICKS / 60, 1));
        Component light = value(flower.minimumLight() + "–" + flower.maximumLight());
        List<Item> dust = flower.dust().isEmpty() ? List.of() : PlatformItems.named(flower.dust());
        return (dust.isEmpty() ? Component.translatable(KEY + "flower.alone", value(String.valueOf(flower.alone())), light, minutes)
            : Component.translatable(KEY + "flower.fed", new ItemStack(dust.get(0)).getHoverName(), light, minutes)).withStyle(ChatFormatting.DARK_GREEN);
    }

    private static void details(Parts parts, Part part, double strength, List<Component> lines) {
        int before = lines.size();
        for (int number = 1; texts(part, "detail." + number, parts.json(part), strength, ChatFormatting.GRAY, lines); number++) {
            // All there are.
        }
        if (lines.size() == before) {
            texts(part, "summary", parts.json(part), strength, ChatFormatting.WHITE, lines);
        }
    }

    /** Adds a text of a part if somebody has written it. */
    private static boolean texts(Part part, String which, JsonObject values, double strength, ChatFormatting style, List<Component> lines) {
        int colon = part.id().indexOf(':');
        String key = "illumiarm." + part.id().substring(0, colon) + "." + Parts.kind(part).folder() + "." + part.id().substring(colon + 1).replace('/', '.') + "." + which;
        Language language = Language.getInstance();
        if (!language.has(key)) {
            return false;
        }
        String text = language.getOrDefault(key);
        MutableComponent line = Component.empty().withStyle(style);
        Matcher matcher = VALUE.matcher(text);
        int done = 0;
        while (matcher.find()) {
            line.append(text.substring(done, matcher.start()));
            line.append(value(number(values, matcher.group(1), matcher.group(2) == null ? "" : matcher.group(2), strength)));
            done = matcher.end();
        }
        lines.add(line.append(text.substring(done)));
        return true;
    }

    private static String number(JsonObject values, String path, String format, double strength) {
        JsonElement at = values;
        for (String step : path.split("\\.")) {
            if (at instanceof JsonObject object && object.has(step)) {
                at = object.get(step);
            } else if (at.isJsonArray() && step.matches("\\d+") && Integer.parseInt(step) < at.getAsJsonArray().size()) {
                at = at.getAsJsonArray().get(Integer.parseInt(step));
            } else {
                return "?";
            }
        }
        if (!at.isJsonPrimitive() || !at.getAsJsonPrimitive().isNumber()) {
            return "?";
        }
        double number = at.getAsDouble() * (format.startsWith("*") ? strength : 1);
        return switch (format.replace("*", "")) {
            case "%" -> number(number * 100, 1) + "%";
            case "s" -> number(number / TICKS, 2);
            case "d" -> number(number * ClientLight.options().damage(), 2);
            default -> number(number, 2);
        };
    }

    private static String number(double value, int digits) {
        return BigDecimal.valueOf(value).setScale(digits, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private static Component value(String text) {
        return Component.literal(text).withStyle(ChatFormatting.YELLOW);
    }

    private static Component key(Component label) {
        return Component.empty().append(label).withStyle(ChatFormatting.YELLOW);
    }

    /** The lines of a tooltip about something on the screen, its name first. */
    static List<Component> named(Component name, List<Component> lines) {
        List<Component> all = new ArrayList<>(List.of(name));
        all.addAll(lines);
        return all;
    }

    /** How wide a tooltip may get is up to the game; this only says whether the player wants to know more. */
    static boolean isDetailed() {
        return Minecraft.getInstance().player != null && ClientHooks.isAltDown();
    }
}
