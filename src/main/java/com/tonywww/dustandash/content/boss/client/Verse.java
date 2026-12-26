package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/** A text that is not certain yet: each of its letters could be another one until somebody has looked at it. */
final class Verse {
    static final int WIDTH = 117;
    static final int LINE = 10;
    static final int LIGHT = 0xFFECE8DD;
    static final int DIM = 0xFF8D93BD;
    private static final int GAP = 5;
    /** Letters this close to the mouse become certain. */
    private static final double NEAR = 21;
    /** After so many seconds the text also does that by itself, so many letters in each. */
    private static final double PATIENCE = 25;
    private static final double SLOWLY = 12;
    /** The whole text is certain as soon as this part of it is. */
    private static final double ENOUGH = 0.9;
    /** Words, single characters of languages without spaces, and marks that never begin a line. */
    private static final Pattern WORDS = Pattern.compile("[—…]+|[\u2e80-\uffff]|[!-\u2e7f&&[^—…]]+\\s*|\\s+");
    private static final String CLOSING = "，。、；：」）！？";

    /** A line of a text, which is {@code y} below its beginning. */
    record Row(String text, int y) {
    }

    private final String page;
    /** How certain each letter is, from 0 to 1. */
    private double[] certain = {};
    private Component[] wrong = {};
    private long beat = -1;
    private long seen;
    private double watched;
    private boolean settled;
    private long settledAt;

    Verse(String page) {
        this.page = page;
    }

    static String text(String key) {
        return Component.translatable("dustandash.unwritten." + key).getString();
    }

    /** Breaks a text into lines. A character may not go to the next line without the mark behind it. */
    static List<Row> rows(Canvas canvas, String text, int gap) {
        List<Row> rows = new ArrayList<>();
        int y = 0;
        for (String paragraph : text.split("\n")) {
            String row = "";
            for (String word : WORDS.matcher(paragraph).results().map(result -> result.group()).toList()) {
                if (!row.isEmpty() && canvas.width(Canvas.small(row + word.stripTrailing())) > WIDTH) {
                    boolean closes = CLOSING.contains(word) || word.startsWith("—") || word.startsWith("…");
                    int end = row.length() - (closes && row.charAt(row.length() - 1) >= '\u2e80' ? 1 : 0);
                    rows.add(new Row(row.substring(0, end), y));
                    row = row.substring(end);
                    y += LINE;
                }
                row += word;
            }
            rows.add(new Row(row, y));
            y += LINE + gap;
        }
        return rows;
    }

    boolean isSettled() {
        return settled;
    }

    /** For how many beats it has been certain. */
    double sinceSettled() {
        return (ChapterClient.now() - settledAt) / (double) ChapterClient.BEAT;
    }

    void settle() {
        if (!settled) {
            settled = true;
            settledAt = ChapterClient.now();
        }
    }

    /** @param own how many letters are certain by now although nobody has looked at them */
    void draw(Canvas canvas, int x, int y, int mouseX, int mouseY, double own) {
        List<Row> rows = rows(canvas, text(page), GAP);
        if (settled) {
            rows.forEach(row -> canvas.text(Canvas.small(row.text()), x, y + row.y(), LIGHT));
            return;
        }
        prepare(rows.stream().mapToInt(row -> row.text().length()).sum());
        long now = ChapterClient.now();
        double seconds = Math.min(0.1, (now - seen) / 1000.0);
        seen = now;
        watched += seconds;
        double reach = Math.max(own, (watched - PATIENCE) * SLOWLY);
        int index = 0;
        int done = 0;
        for (Row row : rows) {
            int at = x;
            for (int letter = 0; letter < row.text().length(); letter++, index++) {
                Component right = Canvas.small(row.text().substring(letter, letter + 1));
                double far = Math.hypot(at + 4 - mouseX, y + row.y() + 4 - mouseY);
                double change = far < NEAR ? 5 * (1.15 - far / NEAR) : index < reach ? 3 : -0.15;
                certain[index] = Math.max(0, Math.min(1, certain[index] + change * seconds));
                done += certain[index] == 1 ? 1 : 0;
                if (!Character.isWhitespace(row.text().charAt(letter))) {
                    draw(canvas, right, index, at, y + row.y(), now);
                }
                at += canvas.width(right);
            }
        }
        if (done >= ENOUGH * index) {
            settle();
            ChapterClient.read(page);
        }
    }

    /** With each beat there are other wrong letters. */
    private void prepare(int letters) {
        if (certain.length != letters) {
            certain = new double[letters];
            beat = -1;
        }
        long next = ChapterClient.now() / ChapterClient.BEAT;
        if (beat != next) {
            beat = next;
            StringBuilder text = new StringBuilder();
            while (text.length() < letters) {
                text.append(babble().replace(" ", ""));
            }
            wrong = text.chars().limit(letters).mapToObj(letter -> Canvas.small(Character.toString(letter))).toArray(Component[]::new);
        }
    }

    private void draw(Canvas canvas, Component right, int index, int x, int y, long now) {
        double sure = certain[index];
        double loose = 1 - sure;
        double angle = 2 * Math.PI * chance(index, beat * 3);
        double shiftX = loose * (3.5 * Math.cos(angle) + 1.2 * Math.sin(now / 700.0 + index));
        double shiftY = loose * (3.5 * Math.sin(angle) + 1.2 * Math.cos(now / 900.0 + index * 2));
        int alpha = (int) (255 * (0.46 + 0.54 * sure));
        canvas.text(sure == 1 || chance(index, beat) < sure * 0.9 ? right : wrong[index], x + (int) Math.round(shiftX), y + (int) Math.round(shiftY),
            alpha << 24 | (sure > 0.5 ? LIGHT : DIM) & 0xFFFFFF);
    }

    /** Always the same number from 0 to 1 for the same two. */
    static double chance(long a, long b) {
        long mixed = (a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL) * 0x165667B19E3779F9L;
        return (mixed >>> 40) / (double) (1 << 24);
    }

    /** What it says itself: words of the guide book that it has heard somewhere, and in no order that means anything. */
    static String babble() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Object[] words = new Object[4];
        String[] kinds = {"things", "acts", "things", "where"};
        for (int index = 0; index < words.length; index++) {
            String[] choice = text("idiot." + kinds[index]).split("\\|");
            words[index] = choice[random.nextInt(choice.length)];
        }
        return Component.translatable("dustandash.unwritten.idiot." + (random.nextInt(7) == 0 ? 1 : 2 + random.nextInt(2)), words).getString();
    }
}
