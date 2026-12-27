package com.tonywww.dustandash.content.illumiarm.part;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonywww.dustandash.api.IllumiarmApi;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.data.PlatformData;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * All parts there are, as the data packs describe them: {@code data/<namespace>/illumiarm/<kind>/<path>.json}. The server reads them
 * when they are first needed after the data packs were loaded, and sends them to the players, who read the same text.
 */
public final class Parts {
    private static final String FOLDER = "illumiarm/";
    private static final Parts NONE = new Parts(Map.of(), problem -> { });

    private static Object version;
    private static Parts loaded = NONE;
    private static Parts received = NONE;
    private static Runnable watcher = () -> { };

    private final Map<String, JsonObject> files = new TreeMap<>();
    private final Map<String, Body> bodies;
    private final Map<String, Form> forms;
    private final Map<String, Mirror> mirrors;
    private final Map<String, Mark> marks;
    private final Map<String, Core> cores;
    private final Map<String, Petal> petals;
    private final Map<String, Reaction> reactions;
    private final Map<Item, Optional<Part>> byItem = new IdentityHashMap<>();

    /** The files are named {@code <kind>/<id>}, and each has the one that counts first. */
    private Parts(Map<String, List<JsonElement>> all, Consumer<String> problems) {
        bodies = read(Part.Kind.BODY, all, problems, Body::read);
        forms = read(Part.Kind.FORM, all, problems, (id, in) -> known(Form.read(id, in)));
        mirrors = read(Part.Kind.MIRROR, all, problems, Mirror::read);
        marks = read(Part.Kind.MARK, all, problems, Mark::read);
        cores = read(Part.Kind.CORE, all, problems, (id, in) -> known(Core.read(id, in)));
        petals = read(Part.Kind.PETAL, all, problems, (id, in) -> known(Petal.read(id, in), in));
        reactions = read(Part.Kind.REACTION, all, problems, (id, in) -> known(Reaction.read(id, in), in));
    }

    private <P extends Part> Map<String, P> read(Part.Kind kind, Map<String, List<JsonElement>> all, Consumer<String> problems, BiFunction<String, PartReader, P> reader) {
        Map<String, P> parts = new TreeMap<>();
        String folder = kind.folder() + "/";
        all.forEach((name, versions) -> {
            if (!name.startsWith(folder)) {
                return;
            }
            String id = name.substring(folder.length());
            for (JsonElement version : versions) {
                try {
                    PartReader in = PartReader.of(version, problem -> problems.accept(name + ": " + problem));
                    if (!isWanted(in.json())) {
                        return;
                    }
                    P part = reader.apply(id, in);
                    check(part.item().isEmpty() || part.item().startsWith("#") || PlatformItems.byId(part.item()) != null, "there is no item \"" + part.item() + "\"");
                    parts.put(id, part);
                    files.put(name, in.json());
                    return;
                } catch (RuntimeException wrong) {
                    problems.accept(name + " cannot be used: " + wrong.getMessage());
                }
            }
        });
        return parts;
    }

    /** A file may ask for other mods: {@code "mods": ["botania"]}. */
    private static boolean isWanted(JsonObject json) {
        return !json.has("mods") || StreamSupport.stream(json.getAsJsonArray("mods").spliterator(), false).allMatch(mod -> Platform.isModLoaded(mod.getAsString()));
    }

    private Form known(Form form) {
        check(IllumiarmApi.action(form.action()) != null, "there is no action \"" + form.action() + "\"");
        return form;
    }

    private Core known(Core core) {
        check(marks.containsKey(core.attack()) && marks.containsKey(core.skill()), "there is no mark \"" + core.attack() + "\" or \"" + core.skill() + "\"");
        check(core.source().isEmpty() || IllumiarmApi.source(core.source()) != null, "there is no source of light \"" + core.source() + "\"");
        return core;
    }

    private static Petal known(Petal petal, PartReader in) {
        IllumiarmApi.Trigger trigger = IllumiarmApi.trigger(petal.trigger().type());
        check(trigger != null, "there is no trigger \"" + petal.trigger().type() + "\"");
        trigger.check(petal.trigger().options(), in.in("when")::report);
        known(petal.effects(), in);
        return petal;
    }

    private Reaction known(Reaction reaction, PartReader in) {
        check(marks.containsKey(reaction.first()) && marks.containsKey(reaction.second()),
            "there is no mark \"" + reaction.first() + "\" or \"" + reaction.second() + "\"");
        known(reaction.effects(), in);
        return reaction;
    }

    private static void known(List<Deed> effects, PartReader in) {
        List<PartReader> places = in.all("effects");
        for (int index = 0; index < effects.size(); index++) {
            Deed deed = effects.get(index);
            IllumiarmApi.Effect effect = IllumiarmApi.effect(deed.type());
            check(effect != null, "there is no effect \"" + deed.type() + "\"");
            effect.check(deed.options(), places.get(index)::report);
        }
    }

    private static void check(boolean condition, String wrong) {
        if (!condition) {
            throw new IllegalArgumentException(wrong);
        }
    }

    /** Those of the data packs as they are now. */
    public static Parts of(MinecraftServer server) {
        if (PlatformData.version(server) != version) {
            Map<String, List<JsonElement>> files = new TreeMap<>();
            for (Part.Kind kind : Part.Kind.values()) {
                PlatformData.readAll(server, FOLDER + kind.folder()).forEach((id, versions) -> files.put(kind.folder() + "/" + id, versions));
            }
            loaded = new Parts(files, problem -> ModInfo.LOGGER.error("Illumiarm: {}", problem));
            version = PlatformData.version(server);
        }
        return loaded;
    }

    /** Those that count in a world: on a client the ones that the server has sent. */
    public static Parts of(Level level) {
        return level.isClientSide() || level.getServer() == null ? received : of(level.getServer());
    }

    /** Those that the server has sent. */
    public static Parts received() {
        return received;
    }

    /** What the server has sent, as {@link #files}. */
    public static void receive(Map<String, String> files) {
        Map<String, List<JsonElement>> all = new TreeMap<>();
        files.forEach((name, text) -> all.put(name, List.of(JsonParser.parseString(text))));
        received = new Parts(all, problem -> { });
        watcher.run();
    }

    /** Runs {@code watcher} whenever the server has sent other ones. There is only one. */
    public static void onReceive(Runnable watcher) {
        Parts.watcher = watcher;
    }

    /** The text of everything that can be used, by the name of its file. */
    public Map<String, String> files() {
        Map<String, String> texts = new TreeMap<>();
        files.forEach((name, json) -> texts.put(name, json.toString()));
        return texts;
    }

    /** The file of a part. */
    public JsonObject json(Part part) {
        return files.getOrDefault(kind(part).folder() + "/" + part.id(), new JsonObject());
    }

    /** For tests: those of some files, and what is wrong with them. */
    public static Parts read(Map<String, List<JsonElement>> files, Consumer<String> problems) {
        return new Parts(files, problems);
    }

    @Nullable
    public Body body(ItemStack illumiarm) {
        return of(illumiarm.getItem()) instanceof Body body ? body : null;
    }

    @Nullable
    public Form form(String id) {
        return forms.get(id);
    }

    @Nullable
    public Mirror mirror(String id) {
        return mirrors.get(id);
    }

    @Nullable
    public Core core(String id) {
        return cores.get(id);
    }

    @Nullable
    public Mark mark(String id) {
        return marks.get(id);
    }

    @Nullable
    public Petal petal(String id) {
        return petals.get(id);
    }

    /** What happens when a target with one mark is hit with another element, or null. */
    @Nullable
    public Reaction reaction(String first, String second) {
        return reactions.values().stream().filter(reaction -> reaction.first().equals(first) && reaction.second().equals(second)).findFirst().orElse(null);
    }

    /** All of a kind, in the order of their names. */
    public Collection<? extends Part> all(Part.Kind kind) {
        return switch (kind) {
            case BODY -> bodies.values();
            case FORM -> forms.values();
            case MIRROR -> mirrors.values();
            case CORE -> cores.values();
            case MARK -> marks.values();
            case PETAL -> petals.values();
            case REACTION -> reactions.values();
        };
    }

    public Collection<Petal> petals() {
        return petals.values();
    }

    public Collection<Reaction> reactions() {
        return reactions.values();
    }

    /** What kind of part it is. */
    public static Part.Kind kind(Part part) {
        return part instanceof Body ? Part.Kind.BODY : part instanceof Form ? Part.Kind.FORM : part instanceof Mirror ? Part.Kind.MIRROR
            : part instanceof Core ? Part.Kind.CORE : part instanceof Mark ? Part.Kind.MARK : part instanceof Petal ? Part.Kind.PETAL : Part.Kind.REACTION;
    }

    /** What a kind itself is called. */
    public static Component title(Part.Kind kind) {
        return Component.translatable("illumiarm.dustandash.kind." + kind.name().toLowerCase(Locale.ROOT));
    }

    /** The name of something without an item, such as a mark: {@code illumiarm.<namespace>.<folder>.<path>}, or its path if nobody has translated that. */
    public static Component name(Part.Kind kind, String id) {
        int colon = id.indexOf(':');
        String path = id.substring(colon + 1);
        return Component.translatableWithFallback("illumiarm." + id.substring(0, colon) + "." + kind.folder() + "." + path.replace('/', '.'), path);
    }

    /** The part that an item is, or null. */
    @Nullable
    public Part of(Item item) {
        return byItem.computeIfAbsent(item, key -> Stream.of(bodies, forms, mirrors, cores, petals)
            .flatMap(parts -> parts.values().stream()).map(Part.class::cast)
            .filter(part -> PlatformItems.named(part.item()).contains(key)).findFirst()).orElse(null);
    }

    /** What a part looks like: its item, the first one of a tag. */
    public static ItemStack icon(Part part) {
        List<Item> items = part.item().isEmpty() ? List.of() : PlatformItems.named(part.item());
        return items.isEmpty() ? ItemStack.EMPTY : new ItemStack(items.get(0));
    }
}
