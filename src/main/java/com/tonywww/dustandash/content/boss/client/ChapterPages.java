package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.Chapter;
import com.tonywww.dustandash.content.boss.RiteRules;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.Canvas.Hole;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The black pages of the {@link Chapter}. The guide book's files call each by its name, which may end with the number of a leaf, and
 * whoever shows one gives it the {@link #WIDTH} × {@link #HEIGHT} pixels of a page.
 */
public final class ChapterPages {
    public static final int WIDTH = 127;
    public static final int HEIGHT = 165;
    static final String INTRO = "intro";
    static final String INDEX = "index";
    static final String VERSE = "verse";
    static final String DOING = "doing";
    static final String SIGN = "sign";
    static final String SIGNS = "signs";
    static final String WON = "won";
    static final String END = "end";
    /** A page of paper that is falling to pieces, where a leaf needs one before it to begin on the left. */
    private static final String GAP = "gap";

    private static final int WHITE = 0xFFFFFFFF;
    private static final int FAINT = 0xCC6A6F96;
    private static final int FRAME = 0xFF4A4D66;
    private static final int BLOOD = 0xFFA3201A;
    private static final int LEFT = 5;
    private static final int MIDDLE = WIDTH / 2;
    private static final int OPENING = 700;
    private static final int INDEX_ROWS = 67;
    private static final int INDEX_ROW = 14;
    /** Of the four signs in their frames, and of the place for the blade below them. */
    private static final int SIGN_X = 15;
    private static final int SIGN_STEP = 25;
    private static final int SIGN_SIDE = 22;
    private static final int SIGNS_Y = 59;
    private static final int BLADE_Y = 109;
    private static final int DROPS = 26;
    /** For so many milliseconds an item is named. */
    private static final int NAMED = 2400;

    private static long footBeat;
    private static String footText = "";

    private ChapterPages() {
    }

    /**
     * @param opened when the page came into view, in {@link System#nanoTime()}
     * @param right  whether it is on the right side of the book
     */
    public static void draw(Canvas canvas, String page, int x, int y, int mouseX, int mouseY, boolean right, long opened) {
        String kind = page.replaceAll("\\d", "");
        int leaf = kind.equals(page) ? 0 : Integer.parseInt(page.substring(kind.length()));
        if (kind.equals(GAP)) {
            if (!ChapterClient.isRead(leaf)) {
                canvas.hole(Hole.PAGE, x, y, 0.52, right ? 3 : 2);
            }
            return;
        }
        double open = (System.nanoTime() - opened) / 1e6 / OPENING;
        canvas.hole(Hole.PAGE, x, y, Math.min(1, open), right ? 3 : 2);
        if (open < 1 || kind.equals(END) && !(ChapterClient.isSigned() && ChapterClient.rules() != null && !ChapterClient.rules().others().isEmpty())) {
            return;
        }
        if (!isThere(kind, leaf)) {
            centred(canvas, Verse.text("empty"), x + MIDDLE, y + 71, Verse.DIM);
            return;
        }
        switch (kind) {
            case INDEX -> index(canvas, x, y);
            case SIGN -> sign(canvas, x, y);
            case DOING -> doing(canvas, leaf, x, y);
            case END -> others(canvas, ChapterClient.rules(), x, y);
            default -> verse(canvas, page, leaf, x, y, mouseX, mouseY);
        }
    }

    /** Whether there is something on the page yet. */
    private static boolean isThere(String kind, int leaf) {
        return switch (kind) {
            case VERSE, DOING -> leaf <= Chapter.LEAVES || ChapterClient.isSigned();
            case INDEX -> ChapterClient.verse(INTRO).isSettled();
            case SIGNS -> ChapterClient.isSigned();
            case WON -> ChapterClient.isSlain();
            default -> true;
        };
    }

    private static void verse(Canvas canvas, String page, int leaf, int x, int y, int mouseX, int mouseY) {
        String title = leaf > 0 || page.equals(SIGNS) ? Verse.text(page + ".title") : "";
        centred(canvas, title, x + MIDDLE, y + 9, ChapterClient.verse(page).isSettled() ? WHITE : 0x8CFFFFFF);
        // The last leaf shows itself, once all four signs are there.
        double own = leaf == Chapter.SIGN ? (ChapterClient.sinceSigned() - 4) * 14 : 0;
        ChapterClient.verse(page).draw(canvas, x + LEFT, y + (title.isEmpty() ? 17 : 25), mouseX, mouseY, own);
        centred(canvas, foot(canvas), x + MIDDLE, y + 151, FAINT);
    }

    /** The line at the foot of a page says something else with each beat. */
    private static String foot(Canvas canvas) {
        long beat = ChapterClient.now() / ChapterClient.BEAT;
        if (beat != footBeat) {
            footBeat = beat;
            do {
                footText = Verse.babble();
            } while (canvas.width(Canvas.small(footText)) > Verse.WIDTH);
        }
        return footText;
    }

    private static void doing(Canvas canvas, int leaf, int x, int y) {
        Verse verse = ChapterClient.verse(VERSE + leaf);
        if (!verse.isSettled()) {
            return;
        }
        double beats = verse.sinceSettled();
        if (leaf == Chapter.SIGN) {
            for (int sign = 0; sign < Signs.COUNT; sign++) {
                frame(canvas, x + 9 + sign * 28, y + 25, 26, FRAME);
                sign(canvas, sign, x + 11 + sign * 28, y + 27, (beats - 1) % 10 - sign * 1.2, WHITE);
            }
        } else {
            ChapterFigures.draw(canvas, leaf, x + LEFT, y + 5, beats);
        }
        if (beats > 1.5) {
            centred(canvas, Verse.text(DOING + leaf + ".title"), x + MIDDLE, y + 73, WHITE);
        }
        int before = 0;
        for (Verse.Row row : Verse.rows(canvas, step(leaf, ChapterClient.rules()), 4)) {
            int letters = (int) Math.max(0, Math.min(row.text().length(), (beats - 2) * 26 - before));
            canvas.text(Canvas.small(row.text().substring(0, letters)), x + LEFT, y + 87 + row.y(), Verse.LIGHT);
            before += row.text().length();
        }
    }

    /** What has to be done for a leaf, with the blocks and items that a data pack wants. */
    private static String step(int leaf, @Nullable RiteRules rules) {
        String[] types = {"", "", RiteRules.CLEAR, RiteRules.BUILD, RiteRules.GEMS, RiteRules.CRYSTALS, RiteRules.BLOOD, RiteRules.NAME};
        if (rules == null || !types[leaf].isEmpty() && !rules.has(types[leaf])) {
            return Verse.text("needless");
        }
        Object[] what = switch (leaf) {
            case 1 -> new Object[] {name(PlatformItems.blocksNamed(rules.altar()), Block::getDescriptionId), name(PlatformItems.blocksNamed(rules.source()), Block::getDescriptionId)};
            case 3 -> new Object[] {rules.blocks()};
            case 4 -> new Object[] {rules.gems().stream().map(ChapterPages::item).collect(Collectors.joining(Verse.text("and")))};
            case 5 -> rules.crystals().stream().map(ChapterPages::item).toArray();
            case Chapter.SIGN -> new Object[] {item(rules.tool())};
            default -> new Object[0];
        };
        return Component.translatable("dustandash.unwritten." + DOING + leaf, what).getString();
    }

    private static String item(String name) {
        return name(PlatformItems.named(name), Item::getDescriptionId);
    }

    /** If there is more than one that will do, each is named for a while. */
    private static <T> String name(List<T> all, Function<T, String> key) {
        return all.isEmpty() ? "" : ChatFormatting.stripFormatting(Component.translatable(key.apply(all.get((int) (ChapterClient.now() / NAMED % all.size())))).getString());
    }

    /** The steps that a data pack has added. */
    private static void others(Canvas canvas, RiteRules rules, int x, int y) {
        centred(canvas, Verse.text("others.title"), x + MIDDLE, y + 9, WHITE);
        String steps = rules.others().stream().map(other -> other.item().isEmpty()
            ? Component.translatable("dustandash.rite_step." + other.type().replace(':', '.').replace('/', '.')).getString()
            : Component.translatable("dustandash.unwritten.others.offer", item(other.item()), other.count()).getString()).collect(Collectors.joining("\n"));
        Verse.rows(canvas, Verse.text("others") + "\n" + steps, 4).forEach(row -> canvas.text(Canvas.small(row.text()), x + LEFT, y + 25 + row.y(), Verse.LIGHT));
    }

    private static void index(Canvas canvas, int x, int y) {
        Verse.rows(canvas, Verse.text(INDEX), 3).forEach(row -> canvas.text(Canvas.small(row.text()), x + LEFT, y + 9 + row.y(), Verse.LIGHT));
        for (int leaf = 1; leaf <= Chapter.LEAVES; leaf++) {
            boolean read = ChapterClient.isRead(leaf);
            int row = y + INDEX_ROWS + (leaf - 1) * INDEX_ROW;
            if (read) {
                canvas.fill(x + 9, row + 3, x + 12, row + 6, WHITE);
            } else {
                canvas.hole(Hole.SPOT, x + 10, row + 4, 5, leaf);
            }
            canvas.text(Canvas.small(Verse.text("where" + leaf)), x + 20, row, Verse.DIM);
            Component step = Canvas.small(read ? Verse.text(DOING + leaf + ".title") : "—");
            canvas.text(step, x + WIDTH - 6 - canvas.width(step), row, read ? WHITE : FAINT);
        }
    }

    private static void sign(Canvas canvas, int x, int y) {
        int unread = ChapterClient.unread();
        double beats = ChapterClient.sinceSigned();
        centred(canvas, unread > 0 ? Component.translatable("dustandash.unwritten.unread", unread).getString() : Verse.text("offer"), x + MIDDLE, y + 37,
            unread > 0 ? Verse.DIM : Verse.LIGHT);
        for (int sign = 0; sign < Signs.COUNT; sign++) {
            if (beats < sign + 0.2) {
                frame(canvas, x + SIGN_X + sign * SIGN_STEP, y + SIGNS_Y, SIGN_SIDE, FRAME);
            }
            sign(canvas, sign, x + SIGN_X + sign * SIGN_STEP, y + SIGNS_Y, (beats - sign) * 1.6, WHITE);
        }
        if (unread > 0) {
            return;
        }
        if (beats < 0) {
            // A slot like those of the inventory.
            int slot = x + MIDDLE - SIGN_SIDE / 2;
            canvas.fill(slot, y + BLADE_Y, slot + SIGN_SIDE, y + BLADE_Y + SIGN_SIDE, 0xFF8B8B8B);
            canvas.fill(slot, y + BLADE_Y, slot + SIGN_SIDE - 1, y + BLADE_Y + SIGN_SIDE - 1, 0xFF373737);
            canvas.fill(slot + 1, y + BLADE_Y + 1, slot + SIGN_SIDE - 1, y + BLADE_Y + SIGN_SIDE - 1, 0xFF5C5C5C);
            canvas.item(new ItemStack(Chapter.blade()), slot + 3, y + BLADE_Y + 3);
            centred(canvas, Component.translatable(Chapter.blade().getDescriptionId()).getString(), x + MIDDLE, y + BLADE_Y + 26, hasBlade() ? Verse.LIGHT : FAINT);
            return;
        }
        // The blood goes up to the signs.
        for (int drop = 0; drop < DROPS; drop++) {
            double way = 2 * Math.max(0, Math.min(0.5, beats / 4 - Verse.chance(drop, 5) * 0.5));
            if (way > 0 && way < 1) {
                int dropX = (int) (x + MIDDLE + (drop % 4 * SIGN_STEP + SIGN_X + SIGN_SIDE / 2 - MIDDLE) * way + 4 * Math.sin(way * 6 + drop));
                int dropY = (int) (y + BLADE_Y + 10 - 50 * way - 14 * Math.sin(way * Math.PI));
                canvas.fill(dropX, dropY, dropX + 2, dropY + 2, BLOOD);
            }
        }
    }

    private static boolean hasBlade() {
        return !Chapter.findBlade(Minecraft.getInstance().player.getInventory()).isEmpty();
    }

    /**
     * Where the player clicks counts from the corner of the page.
     *
     * @return the leaf that they want to see, or 0
     */
    public static int click(String page, int x, int y) {
        if (page.equals(SIGN) && ChapterClient.unread() == 0 && !ChapterClient.isSigned() && Math.abs(x - MIDDLE) < 25 && y > BLADE_Y - 8 && y < BLADE_Y + 38) {
            if (hasBlade()) {
                Chapter.WISH.sendToServer(new Chapter.Wish(Chapter.SIGN));
            } else {
                ChapterClient.hollow();
            }
        }
        int row = (y - INDEX_ROWS + 3) / INDEX_ROW + 1;
        return page.equals(INDEX) && isThere(INDEX, 0) && y >= INDEX_ROWS - 3 && ChapterClient.isRead(row) && row <= Chapter.LEAVES ? row : 0;
    }

    private static void centred(Canvas canvas, String text, int x, int y, int color) {
        Component small = Canvas.small(text);
        canvas.text(small, x - canvas.width(small) / 2, y, color);
    }

    static void frame(Canvas canvas, int x, int y, int side, int color) {
        canvas.fill(x, y, x + side, y + 1, color);
        canvas.fill(x, y + side - 1, x + side, y + side, color);
        canvas.fill(x, y + 1, x + 1, y + side - 1, color);
        canvas.fill(x + side - 1, y + 1, x + side, y + side - 1, color);
    }

    /** Its pixels, each as large as two, come one after another until {@code part} is 1. */
    private static void sign(Canvas canvas, int sign, int x, int y, double part, int color) {
        Signs.draw(sign, (from, to, row) -> {
            for (int column = from; column < to; column++) {
                if (Verse.chance(column + sign * 20L, row) < part) {
                    canvas.fill(x + column * 2, y + row * 2, x + column * 2 + 2, y + row * 2 + 2, color);
                }
            }
        });
    }
}
