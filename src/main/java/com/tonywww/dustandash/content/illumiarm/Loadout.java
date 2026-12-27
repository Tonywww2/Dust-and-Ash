package com.tonywww.dustandash.content.illumiarm;

import com.tonywww.dustandash.api.IllumiarmApi.Build;
import com.tonywww.dustandash.api.IllumiarmApi.Installed;
import com.tonywww.dustandash.content.illumiarm.part.Body;
import com.tonywww.dustandash.content.illumiarm.part.Core;
import com.tonywww.dustandash.content.illumiarm.part.Form;
import com.tonywww.dustandash.content.illumiarm.part.Mark;
import com.tonywww.dustandash.content.illumiarm.part.Mirror;
import com.tonywww.dustandash.content.illumiarm.part.Part;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.content.illumiarm.part.Petal;
import com.tonywww.dustandash.content.illumiarm.rules.LoadoutRules;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An Illumiarm with what is on it, as far as there are files for it.
 *
 * @param form   the one that is used, or null if there is none
 * @param mirror {@link Mirror#NONE} without one
 */
public record Loadout(Body body, Build build, @Nullable Form form, Mirror mirror, @Nullable Core core, List<Petal> petals) {
    /** Light without an element. */
    public static final int PLAIN_LIGHT = 0xFFD98A;
    private static final String KEY = "illumiarm";
    private static final String FORMS = "forms";
    private static final String MIRROR = "mirror";
    private static final String CORE = "core";
    private static final String PETALS = "petals";
    private static final String FORM = "form";
    private static final String PART = "part";
    private static final String ITEM = "item";

    /** Null if the stack is no Illumiarm, or its body has no file. */
    @Nullable
    public static Loadout of(ItemStack stack, Parts parts) {
        Body body = stack.getItem() instanceof IllumiarmItem ? parts.body(stack) : null;
        if (body == null) {
            return null;
        }
        Build build = read(stack);
        Form form = build.form() < build.forms().size() ? parts.form(build.forms().get(build.form()).part()) : null;
        Mirror mirror = build.mirror() == null ? null : parts.mirror(build.mirror().part());
        return new Loadout(body, build, form, mirror == null ? Mirror.NONE : mirror, build.core() == null ? null : parts.core(build.core().part()),
            build.petals().stream().map(petal -> parts.petal(petal.part())).filter(Objects::nonNull).toList());
    }

    /** The colour of the light, 0xRRGGBB: that of skills or that of attacks. */
    public int color(Parts parts, boolean ofSkills) {
        Mark mark = core == null ? null : parts.mark(ofSkills ? core.skill() : core.attack());
        return mark == null ? PLAIN_LIGHT : mark.color();
    }

    /** What the petals cost together. */
    public int cost() {
        return petals.stream().mapToInt(Petal::cost).sum();
    }

    public static Build read(ItemStack stack) {
        CompoundTag data = PlatformItemData.read(stack);
        if (data == null || !PlatformNbt.hasCompound(data, KEY)) {
            return Build.EMPTY;
        }
        CompoundTag tag = PlatformNbt.getCompound(data, KEY);
        return new Build(list(tag, FORMS), one(tag, MIRROR), one(tag, CORE), list(tag, PETALS), Math.max(0, PlatformNbt.getInt(tag, FORM)));
    }

    private static List<Installed> list(CompoundTag tag, String key) {
        ListTag list = PlatformNbt.getList(tag, key);
        List<Installed> all = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            all.add(installed(PlatformNbt.getCompound(list, index)));
        }
        return all;
    }

    @Nullable
    private static Installed one(CompoundTag tag, String key) {
        return PlatformNbt.hasCompound(tag, key) ? installed(PlatformNbt.getCompound(tag, key)) : null;
    }

    private static Installed installed(CompoundTag tag) {
        return new Installed(PlatformNbt.getString(tag, PART), PlatformNbt.getString(tag, ITEM));
    }

    public static void write(ItemStack stack, Build build) {
        CompoundTag tag = new CompoundTag();
        tag.put(FORMS, list(build.forms()));
        if (build.mirror() != null) {
            tag.put(MIRROR, tag(build.mirror()));
        }
        if (build.core() != null) {
            tag.put(CORE, tag(build.core()));
        }
        tag.put(PETALS, list(build.petals()));
        tag.putInt(FORM, build.form());
        CompoundTag data = PlatformItemData.getOrCreate(stack);
        data.put(KEY, tag);
        PlatformItemData.write(stack, data);
    }

    private static ListTag list(List<Installed> all) {
        ListTag list = new ListTag();
        all.forEach(one -> list.add(tag(one)));
        return list;
    }

    private static CompoundTag tag(Installed installed) {
        CompoundTag tag = new CompoundTag();
        tag.putString(PART, installed.part());
        tag.putString(ITEM, installed.item());
        return tag;
    }

    /** The item that a part on an Illumiarm was; empty if there is no such item any more. */
    public static ItemStack item(@Nullable Installed installed) {
        Item item = installed == null ? null : PlatformItems.byId(installed.item());
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** What the change of a part comes to. */
    public record Change(Build build, @Nullable Installed removed, @Nullable LoadoutRules.Problem problem) {
        private static Change no(LoadoutRules.Problem problem) {
            return new Change(Build.EMPTY, null, problem);
        }
    }

    /** Puts a part on. A mirror or core takes the place of the one before; if there is only one place for a form, so does a form. */
    public Change with(Part part, Item item, Parts parts) {
        Installed added = new Installed(part.id(), PlatformItems.id(item));
        switch (Parts.kind(part)) {
            case FORM -> {
                List<Installed> forms = new ArrayList<>(build.forms());
                Installed removed = body.formSlots() == 1 && forms.size() == 1 ? forms.remove(0) : null;
                forms.add(added);
                LoadoutRules.Problem problem = LoadoutRules.forms(body.formSlots(), names(forms));
                return problem != null ? Change.no(problem)
                    : new Change(new Build(forms, build.mirror(), build.core(), build.petals(), Math.min(build.form(), forms.size() - 1)), removed, null);
            }
            case MIRROR -> {
                return new Change(new Build(build.forms(), added, build.core(), build.petals(), build.form()), build.mirror(), null);
            }
            case CORE -> {
                return new Change(new Build(build.forms(), build.mirror(), added, build.petals(), build.form()), build.core(), null);
            }
            case PETAL -> {
                List<Installed> petals = new ArrayList<>(build.petals());
                petals.add(added);
                int cost = cost(petals, parts);
                LoadoutRules.Problem problem = LoadoutRules.petals(body.cost(), names(petals), cost);
                return problem != null ? Change.no(problem)
                    : new Change(new Build(build.forms(), build.mirror(), build.core(), petals, build.form()), null, null);
            }
            default -> {
                return Change.no(LoadoutRules.Problem.NO_SLOT);
            }
        }
    }

    /** Takes off what is in a place, or null if there is nothing. {@code index} counts the forms and petals from 0 on. */
    @Nullable
    public Change without(Part.Kind kind, int index) {
        switch (kind) {
            case FORM -> {
                if (index < 0 || index >= build.forms().size()) {
                    return null;
                }
                List<Installed> forms = new ArrayList<>(build.forms());
                Installed removed = forms.remove(index);
                int used = build.form() > index ? build.form() - 1 : build.form();
                return new Change(new Build(forms, build.mirror(), build.core(), build.petals(), Math.max(0, Math.min(used, forms.size() - 1))), removed, null);
            }
            case MIRROR -> {
                return build.mirror() == null ? null
                    : new Change(new Build(build.forms(), null, build.core(), build.petals(), build.form()), build.mirror(), null);
            }
            case CORE -> {
                return build.core() == null ? null
                    : new Change(new Build(build.forms(), build.mirror(), null, build.petals(), build.form()), build.core(), null);
            }
            case PETAL -> {
                if (index < 0 || index >= build.petals().size()) {
                    return null;
                }
                List<Installed> petals = new ArrayList<>(build.petals());
                Installed removed = petals.remove(index);
                return new Change(new Build(build.forms(), build.mirror(), build.core(), petals, build.form()), removed, null);
            }
            default -> {
                return null;
            }
        }
    }

    private static List<String> names(List<Installed> all) {
        return all.stream().map(Installed::part).toList();
    }

    private static int cost(List<Installed> petals, Parts parts) {
        return petals.stream().map(petal -> parts.petal(petal.part())).filter(Objects::nonNull).mapToInt(Petal::cost).sum();
    }
}
