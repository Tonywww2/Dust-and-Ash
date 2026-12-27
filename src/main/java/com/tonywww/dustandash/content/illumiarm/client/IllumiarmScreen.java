package com.tonywww.dustandash.content.illumiarm.client;

import com.tonywww.dustandash.api.IllumiarmApi.Build;
import com.tonywww.dustandash.api.IllumiarmApi.Installed;
import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.combat.AssemblyPacket;
import com.tonywww.dustandash.content.illumiarm.part.Part;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.platform.client.PlatformClient;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformPlainScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Where parts are put on the Illumiarm in the hand and taken off again. Above is what is on it, below are the parts that the player
 * carries; a click moves one to the other side.
 */
final class IllumiarmScreen extends PlatformPlainScreen {
    private static final String TEXTURE = "textures/gui/illumiarm.png";
    private static final String KEY = "illumiarm.dustandash.";
    private static final int WIDTH = 196;
    private static final int HEIGHT = 194;
    private static final int SLOT = 18;
    private static final int STEP = 20;
    private static final int COLUMNS = 9;
    private static final int LEFT = 9;
    private static final int RIGHT = 70;
    private static final int FORMS_Y = 29;
    private static final int ONES_Y = 61;
    private static final int CORE_X = RIGHT + 60;
    private static final int PETALS_Y = 95;
    private static final int BAG_Y = 129;
    private static final int BAG_ROWS = 3;
    /** Where the pictures of slots are in the texture: normal, under the mouse, and one for each kind while it is empty. */
    private static final int SLOT_U = 200;
    private static final int TEXT = 0xFF4A3F35;
    private static final int TEXT_LIGHT = 0xFF8A7A68;
    private static final int TEXT_WRONG = 0xFFB03A2E;
    /** How long a problem is shown, in milliseconds. */
    private static final long SHOWS = 2500;

    /** A place on the screen: something on the Illumiarm, an empty place for it, or a part in the inventory. */
    private record Place(int x, int y, Part.Kind kind, @Nullable Installed installed, int index, ItemStack icon) {
        private boolean isBag() {
            return installed == null && !icon.isEmpty();
        }

        private boolean holds(int mouseX, int mouseY) {
            return mouseX >= x && mouseX < x + SLOT && mouseY >= y && mouseY < y + SLOT;
        }
    }

    /** The first row of petals and that of parts in the inventory which are shown. */
    private int petalRow;
    private int bagRow;
    private boolean wheelMovesBag = true;
    @Nullable
    private Component problem;
    private long problemUntil;

    IllumiarmScreen() {
        super(Component.translatable(KEY + "title"));
    }

    @Nullable
    private static Loadout loadout() {
        var player = Minecraft.getInstance().player;
        return player == null ? null : Loadout.of(player.getMainHandItem(), Parts.received());
    }

    @Override
    public void tick() {
        super.tick();
        if (loadout() == null) {
            PlatformClient.show(null);
        }
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    private List<Place> places(Loadout loadout) {
        int x = left();
        int y = top();
        Build build = loadout.build();
        List<Place> places = new ArrayList<>();
        for (int index = 0; index < Math.max(loadout.body().formSlots(), build.forms().size()); index++) {
            places.add(place(x + RIGHT + index * STEP, y + FORMS_Y, Part.Kind.FORM, index < build.forms().size() ? build.forms().get(index) : null, index));
        }
        places.add(place(x + RIGHT, y + ONES_Y, Part.Kind.MIRROR, build.mirror(), 0));
        places.add(place(x + CORE_X, y + ONES_Y, Part.Kind.CORE, build.core(), 0));
        petalRow = Math.max(0, Math.min(petalRow, build.petals().size() / COLUMNS));
        for (int column = 0; column < COLUMNS; column++) {
            int index = petalRow * COLUMNS + column;
            if (index <= build.petals().size()) {
                places.add(place(x + LEFT + column * STEP, y + PETALS_Y, Part.Kind.PETAL, index < build.petals().size() ? build.petals().get(index) : null, index));
            }
        }
        List<Place> bag = bag(x + LEFT, y + BAG_Y);
        places.addAll(bag);
        return places;
    }

    private static Place place(int x, int y, Part.Kind kind, @Nullable Installed installed, int index) {
        return new Place(x, y, kind, installed, index, Loadout.item(installed));
    }

    private List<Place> bag(int x, int y) {
        Parts parts = Parts.received();
        Inventory inventory = Minecraft.getInstance().player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (AssemblyPacket.part(inventory.getItem(slot), parts) != null) {
                slots.add(slot);
            }
        }
        bagRow = Math.max(0, Math.min(bagRow, (slots.size() - 1) / COLUMNS - BAG_ROWS + 1));
        List<Place> places = new ArrayList<>();
        for (int index = bagRow * COLUMNS; index < Math.min(slots.size(), (bagRow + BAG_ROWS) * COLUMNS); index++) {
            int slot = slots.get(index);
            int shown = index - bagRow * COLUMNS;
            ItemStack stack = inventory.getItem(slot);
            places.add(new Place(x + shown % COLUMNS * STEP, y + shown / COLUMNS * STEP, Parts.kind(AssemblyPacket.part(stack, parts)), null, slot, stack));
        }
        return places;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY) {
        Loadout loadout = loadout();
        if (loadout == null) {
            return;
        }
        int x = left();
        int y = top();
        wheelMovesBag = mouseY >= y + BAG_Y - 12;
        canvas.blit(TEXTURE, x, y, 0, 0, WIDTH, HEIGHT);
        ItemStack stack = Minecraft.getInstance().player.getMainHandItem();
        canvas.text(stack.getHoverName(), x + LEFT, y + 7, TEXT);
        canvas.scaled(x + LEFT + 2, y + 20, 3.25F, () -> canvas.item(stack, 0, 0));
        canvas.text(Parts.title(Part.Kind.FORM), x + RIGHT, y + FORMS_Y - 10, TEXT);
        canvas.text(Parts.title(Part.Kind.MIRROR), x + RIGHT, y + ONES_Y - 10, TEXT);
        canvas.text(Parts.title(Part.Kind.CORE), x + CORE_X, y + ONES_Y - 10, TEXT);
        canvas.text(Parts.title(Part.Kind.PETAL), x + LEFT, y + PETALS_Y - 10, TEXT);
        Component cost = Component.translatable(KEY + "cost", loadout.cost(), loadout.body().cost());
        canvas.text(cost, x + WIDTH - LEFT - canvas.width(cost), y + PETALS_Y - 10, loadout.cost() > loadout.body().cost() ? TEXT_WRONG : TEXT);
        if (problem != null && System.currentTimeMillis() < problemUntil) {
            canvas.text(problem, x + LEFT, y + BAG_Y - 11, TEXT_WRONG);
        } else {
            canvas.text(Component.translatable(KEY + "bag"), x + LEFT, y + BAG_Y - 11, TEXT);
        }
        List<Place> places = places(loadout);
        Place under = null;
        for (Place place : places) {
            boolean isUnder = place.holds(mouseX, mouseY);
            under = isUnder ? place : under;
            canvas.blit(TEXTURE, place.x(), place.y(), SLOT_U, isUnder ? SLOT : 0, SLOT, SLOT);
            if (!place.icon().isEmpty()) {
                canvas.item(place.icon(), place.x() + 1, place.y() + 1);
            } else if (place.installed() == null) {
                canvas.blit(TEXTURE, place.x() + 1, place.y() + 1, SLOT_U, 2 * SLOT + 16 * empty(place.kind()), 16, 16);
            }
        }
        if (places.stream().noneMatch(Place::isBag)) {
            canvas.wrappedText(Component.translatable(KEY + "bag.empty"), x + LEFT + 2, y + BAG_Y + 4, WIDTH - 2 * LEFT - 4, TEXT_LIGHT);
        }
        if (under != null) {
            canvas.tooltip(about(under), mouseX, mouseY);
        }
    }

    /** Which picture an empty place has. */
    private static int empty(Part.Kind kind) {
        return switch (kind) {
            case MIRROR -> 1;
            case CORE -> 2;
            case PETAL -> 3;
            default -> 0;
        };
    }

    private static List<Component> about(Place place) {
        Parts parts = Parts.received();
        if (place.isBag()) {
            Part part = AssemblyPacket.part(place.icon(), parts);
            Component name = place.icon().getHoverName().copy().append(" ×" + place.icon().getCount());
            return part == null ? List.of(name) : about(name, parts, part, "put_on");
        }
        if (place.installed() == null) {
            return List.of(Component.translatable(KEY + "empty", Parts.title(place.kind())).withStyle(ChatFormatting.GRAY));
        }
        String id = place.installed().part();
        Part part = switch (place.kind()) {
            case FORM -> parts.form(id);
            case MIRROR -> parts.mirror(id);
            case CORE -> parts.core(id);
            default -> parts.petal(id);
        };
        Component name = IllumiarmTooltips.name(place.installed(), part);
        return part == null ? List.of(name, Component.translatable(KEY + "lost.why").withStyle(ChatFormatting.GRAY)) : about(name, parts, part, "take_off");
    }

    private static List<Component> about(Component name, Parts parts, Part part, String click) {
        List<Component> lines = IllumiarmTooltips.named(name, IllumiarmTooltips.describe(parts, part, IllumiarmTooltips.isDetailed()));
        lines.add(Component.translatable(KEY + click).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    @Override
    protected void click(int mouseX, int mouseY) {
        Loadout loadout = loadout();
        if (loadout == null) {
            return;
        }
        for (Place place : places(loadout)) {
            if (!place.holds(mouseX, mouseY)) {
                continue;
            }
            if (place.isBag()) {
                putOn(loadout, place);
            } else if (place.installed() != null) {
                AssemblyPacket.MESSAGE.sendToServer(new AssemblyPacket(place.kind(), place.index()));
            }
            return;
        }
    }

    private void putOn(Loadout loadout, Place place) {
        Parts parts = Parts.received();
        Part part = AssemblyPacket.part(place.icon(), parts);
        if (part == null) {
            return;
        }
        Loadout.Change change = loadout.with(part, place.icon().getItem(), parts);
        if (change.problem() == null) {
            AssemblyPacket.MESSAGE.sendToServer(new AssemblyPacket(null, place.index()));
        } else {
            problem = Component.translatable(KEY + "problem." + change.problem().key());
            problemUntil = System.currentTimeMillis() + SHOWS;
        }
    }

    @Override
    protected void turn(int direction) {
        if (wheelMovesBag) {
            bagRow += direction;
        } else {
            petalRow += direction;
        }
    }
}
