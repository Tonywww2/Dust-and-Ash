package com.tonywww.dustandash.platform.compat.patchouli;

import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.UnaryOperator;
//? if <26.4 {
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.OutsideWord;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Style;
import vazkii.patchouli.api.BookDrawScreenEvent;
import vazkii.patchouli.api.PatchouliAPI;
import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.client.book.gui.GuiBookEntry;
import vazkii.patchouli.client.book.gui.button.GuiButtonCategory;
import vazkii.patchouli.client.book.gui.button.GuiButtonEntry;
import vazkii.patchouli.client.book.page.PageTemplate;
import vazkii.patchouli.client.book.text.BookTextParser;

import java.util.ArrayList;
import java.util.function.BiConsumer;
//?}
//? if forge {
import net.minecraftforge.common.MinecraftForge;
//?}
//? if neoforge && <26.4 {
/*import net.neoforged.neoforge.common.NeoForge;
*///?}

/** The mod's guide books. Nothing but {@link #EXIST} may be used without Patchouli. */
public final class PlatformBooks {
    /** Whether there is a Patchouli for this version. */
    public static final boolean EXIST = /*? if <26.4 {*/ true /*?} else {*/ /*false *//*?}*/;

    private PlatformBooks() {
    }

    /** What is seen of a book. Its upper left corner is at (x, y). */
    public interface View {
        int x();

        int y();
    }

    /**
     * @param number the place of the left one of the two open pages
     * @param paper  how many pages of the entry are not drawn by a template
     */
    public record Entry(String path, int number, int paper, int x, int y) implements View {
    }

    /** A category or an entry in a list. */
    public record Link(String path, boolean isCategory, int x, int y) implements View {
    }

    public interface Drawing {
        void draw(Canvas canvas, List<View> views);
    }

    //? if <26.4 {
    /** Opens a book where the player last closed it. */
    public static void open(String book) {
        PatchouliAPI.get().openBookGUI(PlatformIdentifier.id(book));
    }

    /** Draws above everything in a book but the tooltips. */
    public static void onDraw(String book, Drawing drawing) {
        var id = PlatformIdentifier.id(book);
        onDraw((event, gui) -> {
            if (event.getBook().equals(id)) {
                drawing.draw(canvas(event), views(gui));
            }
        });
    }

    /** In the texts of the books {@code $(dustandash:outside)} is the {@link OutsideWord}. */
    public static void addOutsideWord() {
        BookTextParser.register((parameter, state) -> {
            state.modifyStyle(OutsideWord::mark);
            return OutsideWord.get().getString();
        }, ModInfo.MOD_ID);
    }

    /** The lists of all books of the mod show {@code name}, made with the {@link OutsideWord}, over that of an entry, which can only be plain text. */
    public static void nameEntry(String path, UnaryOperator<Component> name) {
        var id = PlatformIdentifier.id(path);
        onDraw((event, gui) -> {
            for (GuiEventListener child : gui.children()) {
                if (child instanceof GuiButtonEntry button && button.visible && button.getEntry().getId().equals(id) && !button.getEntry().isLocked()) {
                    Style style = button.getEntry().getBook().getFontStyle();
                    Component word = Component.literal(OutsideWord.get().getString()).withStyle(OutsideWord.mark(style));
                    canvas(event).text(name.apply(word).copy().withStyle(style), button.getX() + 12, button.getY(), button.getEntry().getEntryColor());
                }
            }
        });
    }

    private static void onDraw(BiConsumer<BookDrawScreenEvent, GuiBook> drawing) {
        var bus = /*? if forge {*/ MinecraftForge.EVENT_BUS /*?} else {*/ /*NeoForge.EVENT_BUS *//*?}*/;
        bus.addListener((BookDrawScreenEvent event) -> {
            if (event.getScreen() instanceof GuiBook gui) {
                drawing.accept(event, gui);
            }
        });
    }

    private static Canvas canvas(BookDrawScreenEvent event) {
        return new Canvas(event.getGraphics(), Minecraft.getInstance().font);
    }

    private static List<View> views(GuiBook gui) {
        List<View> views = new ArrayList<>();
        if (gui instanceof GuiBookEntry open) {
            var entry = open.getEntry();
            int paper = (int) entry.getPages().stream().filter(page -> !(page instanceof PageTemplate)).count();
            views.add(new Entry(entry.getId().getPath(), 2 * gui.getSpread(), paper, gui.bookLeft, gui.bookTop));
        }
        for (GuiEventListener child : gui.children()) {
            if (child instanceof GuiButtonCategory button && button.getCategory() != null) {
                views.add(new Link(button.getCategory().getId().getPath(), true, button.getX(), button.getY()));
            } else if (child instanceof GuiButtonEntry button) {
                views.add(new Link(button.getEntry().getId().getPath(), false, button.getX(), button.getY()));
            }
        }
        return views;
    }
    //?}

    //? if >=26.4 {
    /*public static void open(String book) {
        throw new UnsupportedOperationException(book);
    }

    public static void onDraw(String book, Drawing drawing) {
        throw new UnsupportedOperationException(book);
    }

    public static void addOutsideWord() {
        throw new UnsupportedOperationException();
    }

    public static void nameEntry(String path, UnaryOperator<Component> name) {
        throw new UnsupportedOperationException(path);
    }
    *///?}
}
