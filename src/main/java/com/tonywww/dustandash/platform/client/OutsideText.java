package com.tonywww.dustandash.platform.client;

import com.tonywww.dustandash.platform.OutsideWord;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
//? if forge {
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.NeoForge;
*///?}
//? if neoforge && <26.1 {
/*import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
*///?}
//? if >=26.1 {
/*import net.minecraft.network.chat.FontDescription;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
*///?}

/**
 * Behind each {@link OutsideWord} the outside is seen. The language of the game turns every text into letters to be drawn; here those of the
 * word get others in front of them, from the font {@code dustandash:outside_behind}, and one that goes back to where the word began. So
 * neither the text itself nor its width is changed, and whatever else draws texts can draw these.
 */
final class OutsideText {
    /** The font has pieces for so many moments, one after another, each so long. */
    private static final int MOMENTS = 32;
    private static final long MOMENT = 150;
    /** Of each moment there are the left end, pieces for between, and the right end. */
    private static final int PIECES = 6;
    private static final int WIDE = 8;
    private static final char FIRST = '\uE000';
    /** Goes back by one, the next by two, then by four … */
    private static final char BACK = '\uE100';
    private static final int BACKS = 7;
    /** The word itself, bright enough to be read there. */
    private static final int LETTERS = 0xD4D8F0;
    //? if >=26.1 {
    /*private static final FontDescription FONT = new FontDescription.Resource(PlatformIdentifier.id("outside_behind"));
    *///?} else {
    private static final net.minecraft.resources.ResourceLocation FONT = PlatformIdentifier.id("outside_behind");
    //?}

    private OutsideText() {
    }

    static void bind(IEventBus modBus) {
        // The game has just made a new language, and nobody has asked it for a text.
        ResourceManagerReloadListener reloaded = manager -> Language.inject(new Seen(Language.getInstance()));
        //? if >=26.1 {
        /*modBus.addListener((AddClientReloadListenersEvent event) -> event.addListener(PlatformIdentifier.id("outside_text"), reloaded));
        *///?} else {
        modBus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(reloaded));
        //?}
        if (Platform.isModLoaded("modernui")) {
            //? if forge {
            MinecraftForge.EVENT_BUS.addListener((RenderNameTagEvent event) -> event.setContent(filled(event.getContent())));
            //?} else if <26.1 {
            /*NeoForge.EVENT_BUS.addListener((RenderNameTagEvent event) -> event.setContent(filled(event.getContent())));
            *///?} else {
            /*NeoForge.EVENT_BUS.addListener((RenderNameTagEvent.CanRender event) -> event.setContent(filled(event.getContent())));
            *///?}
        }
    }

    /** Modern UI draws the names over entities without asking the language. In what it gets, what is behind the word is a part of the text. */
    private static Component filled(Component name) {
        if (!(name.getVisualOrderText() instanceof Marked marked)) {
            return name;
        }
        MutableComponent filled = Component.empty();
        marked.accept((index, style, code) -> {
            filled.append(Component.literal(Character.toString(code)).withStyle(style));
            return true;
        });
        return filled;
    }

    private record Letter(Style style, int code) {
    }

    /**
     * Where the word is among the letters.
     *
     * @param end  the first letter after it
     * @param wide how much is seen behind it, in pixels
     */
    private record Place(int start, int end, int wide) {
    }

    private static final class Marked implements FormattedCharSequence {
        private final List<Letter> letters = new ArrayList<>();
        private final List<Place> places = new ArrayList<>();

        private Marked(FormattedCharSequence plain) {
            plain.accept((index, style, code) -> letters.add(new Letter(style, code)));
            int end = 0;
            for (int start = 0; start < letters.size(); start = Math.max(end, start + 1)) {
                for (end = start; end < letters.size() && OutsideWord.isMarked(letters.get(end).style); end++) {
                }
                if (end > start) {
                    places.add(new Place(start, end, wide(start, end)));
                }
            }
        }

        @Override
        public boolean accept(FormattedCharSink sink) {
            int at = 0;
            for (Place place : places) {
                if (!letters(sink, at, place.start, false) || !behind(sink, place) || !letters(sink, place.start, place.end, true)) {
                    return false;
                }
                at = place.end;
            }
            return letters(sink, at, letters.size(), false);
        }

        private boolean letters(FormattedCharSink sink, int from, int to, boolean bright) {
            for (int i = from; i < to; i++) {
                Letter letter = letters.get(i);
                if (!sink.accept(i, bright ? bright(letter.style) : letter.style, letter.code)) {
                    return false;
                }
            }
            return true;
        }

        private static Style bright(Style style) {
            //? if >=26.4 {
            /*// All letters over entities that have the same texture are drawn at once. The font of the word has one of its own, so its letters come
            // after what is behind them.
            return style.withColor(LETTERS);
            *///?} else {
            return OutsideWord.plain(style).withColor(LETTERS);
            //?}
        }

        /** Measures the word at once: while a text is being drawn, others who draw texts may not be asked for the width of another. */
        private int wide(int start, int end) {
            float letters = Minecraft.getInstance().font.getSplitter().stringWidth(sink -> letters(sink, start, end, true));
            return Math.max(WIDE, (int) Math.ceil(letters) + 1);
        }

        /** What is seen behind a word reaches a pixel beyond it on both sides. */
        private boolean behind(FormattedCharSink sink, Place place) {
            int start = place.start;
            Style style = letters.get(start).style.withFont(FONT).withColor(0xFFFFFF).withBold(false).withItalic(false).withUnderlined(false)
                .withStrikethrough(false).withObfuscated(false);
            int piece = FIRST + (int) (System.currentTimeMillis() / MOMENT % MOMENTS) * PIECES;
            int at = back(sink, start, style, 1);
            for (int i = 0; at >= 0 && i * WIDE < place.wide; i++) {
                boolean isLast = (i + 1) * WIDE >= place.wide;
                int next = isLast ? place.wide - WIDE : i * WIDE;
                at = next == at || back(sink, start, style, at - next) >= 0 ? next : -1;
                if (at >= 0) {
                    // Every letter is followed by a pixel of nothing.
                    at = sink.accept(start, style, isLast ? piece + PIECES - 1 : i == 0 ? piece : piece + 1 + (i - 1) % (PIECES - 2)) ? next + WIDE + 1 : -1;
                }
            }
            return at >= 0 && back(sink, start, style, at - 1) >= 0;
        }

        /** Returns 0, or less if the sink wants no more. */
        private static int back(FormattedCharSink sink, int start, Style style, int far) {
            for (int i = 0; i < BACKS; i++) {
                if ((far >> i & 1) != 0 && !sink.accept(start, style, BACK + i)) {
                    return -1;
                }
            }
            return 0;
        }
    }

    /** The language of the game, which otherwise does what it always does. */
    private static final class Seen extends Language {
        private final Language language;

        private Seen(Language language) {
            this.language = language;
        }

        @Override
        public String getOrDefault(String key, String otherwise) {
            return language.getOrDefault(key, otherwise);
        }

        @Override
        public boolean has(String key) {
            return language.has(key);
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return language.isDefaultRightToLeft();
        }

        @Override
        public FormattedCharSequence getVisualOrder(FormattedText text) {
            FormattedCharSequence letters = language.getVisualOrder(text);
            return OutsideWord.isIn(text) ? new Marked(letters) : letters;
        }

        @Override
        public Map<String, String> getLanguageData() {
            return language.getLanguageData();
        }

        //? if neoforge {
        /*@Override
        @Nullable
        public Component getComponent(String key) {
            return language.getComponent(key);
        }
        *///?}
    }
}
