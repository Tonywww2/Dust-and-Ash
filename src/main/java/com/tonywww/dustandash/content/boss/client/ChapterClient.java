package com.tonywww.dustandash.content.boss.client;

import com.google.gson.JsonParser;
import com.tonywww.dustandash.content.boss.BossSounds;
import com.tonywww.dustandash.content.boss.Chapter;
import com.tonywww.dustandash.content.boss.RiteRules;
import com.tonywww.dustandash.platform.client.PlatformClient;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** What this client knows of the {@link Chapter}, and the four beats that are heard when something happens to it. */
public final class ChapterClient {
    /** As long as one of the fight, in milliseconds. */
    static final int BEAT = 600;
    private static final int DRUMS = 4;
    /** Before the server has answered. */
    private static final int NOTHING = -1;
    private static final int HOLE = 42;
    private static final int RINGS = 0xFFFFFF;

    private static final Map<String, Verse> VERSES = new HashMap<>();
    private static Runnable opener = () -> PlatformClient.show(new ChapterScreen());
    private static int known = NOTHING;
    /** What the ritual takes on this server; null if there is none. */
    @Nullable
    private static RiteRules rules;
    /** When the player signed; 0 if that was before they came into this world. */
    private static long signed;
    /** When the first of the four beats was, and how many of them were heard. They wait until no screen is open. */
    private static long drums;
    private static int heard = DRUMS;
    private static boolean waiting;

    private ChapterClient() {
    }

    public static void bootstrap() {
        Chapter.STATE.handleOnClient(ChapterClient::learn);
        PlatformClient.overlayAboveAll("chapter", ChapterClient::beat);
        PlatformClient.onLogout(() -> {
            VERSES.clear();
            known = NOTHING;
            heard = DRUMS;
            waiting = false;
        });
    }

    /** Opens the chapter in a guide book instead of the screen that the mod has for it. */
    public static void openWith(Runnable opener) {
        ChapterClient.opener = opener;
    }

    public static void open() {
        if (known == NOTHING) {
            Chapter.WISH.sendToServer(new Chapter.Wish(Chapter.LOOK));
        }
        opener.run();
    }

    private static void learn(Chapter.State state) {
        boolean first = known == NOTHING;
        boolean signs = !first && !isSigned() && (state.known() & Chapter.SIGNED) != 0;
        known = state.known();
        rules = state.rules().isEmpty() ? null : RiteRules.parse(JsonParser.parseString(state.rules()));
        for (int leaf = 1; leaf <= Chapter.LEAVES; leaf++) {
            if (isRead(leaf)) {
                verse(ChapterPages.VERSE + leaf).settle();
            }
        }
        // The other texts are only remembered as long as the player stays; whoever comes back knows those that they must have read.
        if (first && known != 0) {
            verse(ChapterPages.INTRO).settle();
        }
        if (first && isSigned()) {
            verse(ChapterPages.VERSE + Chapter.SIGN).settle();
            verse(ChapterPages.SIGNS).settle();
        }
        if (first && isSlain()) {
            verse(ChapterPages.WON).settle();
        }
        if (signs) {
            signed = now();
        }
        if (state.drums()) {
            waiting = true;
        }
        if (signs) {
            start();
        }
    }

    public static boolean isRead(int leaf) {
        return known != NOTHING && (known >> leaf - 1 & 1) != 0;
    }

    static int unread() {
        return Chapter.LEAVES - (known == NOTHING ? 0 : Integer.bitCount(known & Chapter.SIGNED - 1));
    }

    static boolean isSigned() {
        return known != NOTHING && (known & Chapter.SIGNED) != 0;
    }

    static boolean isSlain() {
        return known != NOTHING && (known & Chapter.SLAIN) != 0;
    }

    @Nullable
    static RiteRules rules() {
        return rules;
    }

    /** How many beats ago the player signed. */
    static double sinceSigned() {
        return isSigned() ? (now() - signed) / (double) BEAT : -1;
    }

    static Verse verse(String page) {
        return VERSES.computeIfAbsent(page, Verse::new);
    }

    /** Someone has looked at a text until it was certain. */
    static void read(String page) {
        drum(1);
        if (page.startsWith(ChapterPages.VERSE)) {
            int leaf = Integer.parseInt(page.substring(ChapterPages.VERSE.length()));
            if (leaf <= Chapter.LEAVES) {
                Chapter.WISH.sendToServer(new Chapter.Wish(leaf));
            }
        }
    }

    static long now() {
        return System.nanoTime() / 1_000_000;
    }

    static void drum(double volume) {
        PlatformClient.playSound(BossSounds.DRUM.get(), volume, 1);
    }

    /** Nothing answers. */
    static void hollow() {
        PlatformClient.playSound(BossSounds.HOLLOW.get(), 1, 1);
    }

    private static void start() {
        waiting = false;
        drums = now();
        heard = 0;
    }

    /** The outside opens a little further with each beat, and closes when all of them are over. */
    private static void beat(Canvas canvas, int width, int height) {
        if (waiting && !PlatformClient.isScreenOpen()) {
            start();
        }
        double beats = (now() - drums) / (double) BEAT;
        if (heard < DRUMS && beats >= heard) {
            heard++;
            drum(0.4 + 0.15 * heard);
        }
        double open = Math.min(beats / DRUMS, (DRUMS + 0.6 - beats) * 3);
        if (open > 0) {
            canvas.hole(Canvas.Hole.AIR, width / 2, height / 2, (int) (HOLE * open * open), 4);
        }
        for (int ring = 0; ring < DRUMS; ring++) {
            double age = beats - ring;
            if (age > 0 && age < 1.6) {
                int side = (int) (age * Math.min(width, height) / 3);
                ChapterPages.frame(canvas, width / 2 - side, height / 2 - side, 2 * side, (int) ((0.8 - age / 2) * 255) << 24 | RINGS);
            }
        }
    }
}
