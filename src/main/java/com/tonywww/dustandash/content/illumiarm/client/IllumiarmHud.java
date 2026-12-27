package com.tonywww.dustandash.content.illumiarm.client;

import com.tonywww.dustandash.api.IllumiarmApi.Installed;
import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.combat.StatePacket;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * What a player with an Illumiarm in the hand sees above the hotbar: the forms, the bar of light in ten pieces, which gets white from
 * radiance, the cells for a bloom, and the combo.
 */
final class IllumiarmHud {
    /** From the lower edge of the screen, clear of the name of an item and of the messages above it. */
    private static final int ABOVE = 84;
    private static final int PIECES = 10;
    private static final int PIECE = 8;
    private static final int BAR = PIECES * PIECE - 1;
    private static final int BAR_HEIGHT = 5;
    private static final int CELL = 5;
    private static final int LARGE = 16;
    private static final int SMALL = 10;
    private static final int GAP = 4;
    private static final int GOLD = 0xFFC845;
    private static final int FRAME = 0xC0141018;
    private static final int EMPTY = 0xC02A2430;
    private static final int BLOCKED = 0xB0453A;
    private static final int CHARGE = 0xFFFFF4D0;
    private static final int COMBO = 0xFFF1D9;
    private static final int LEAST_COMBO = 2;

    private IllumiarmHud() {
    }

    static void draw(Canvas canvas, int width, int height) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) {
            return;
        }
        Parts parts = Parts.received();
        Loadout loadout = Loadout.of(player.getMainHandItem(), parts);
        if (loadout == null) {
            return;
        }
        List<Installed> forms = loadout.build().forms();
        int iconsWidth = forms.isEmpty() ? 0 : LARGE + (forms.size() - 1) * (SMALL + 1) + GAP;
        int left = (width - iconsWidth - BAR) / 2;
        int top = height - ABOVE;
        int x = left;
        for (int index = 0; index < forms.size(); index++) {
            boolean isUsed = index == loadout.build().form();
            ItemStack icon = Loadout.item(forms.get(index));
            int size = isUsed ? LARGE : SMALL;
            canvas.scaled(x, top + 2 - size / 2, size / 16F, () -> canvas.item(icon, 0, 0));
            x += size + 1;
        }
        bar(canvas, left + iconsWidth, top);
        StatePacket state = ClientLight.state();
        if (state.combo() >= LEAST_COMBO) {
            canvas.shadowedText(Component.literal("×" + state.combo()), left + iconsWidth + BAR + GAP, top - 2, COMBO);
        }
    }

    private static void bar(Canvas canvas, int left, int top) {
        StatePacket state = ClientLight.state();
        double radiance = ClientLight.radiance();
        boolean blocked = ClientLight.blocked() > 0;
        int color = blocked ? BLOCKED : ClientLight.mixed(GOLD, 0xFFFFFF, radiance);
        canvas.fill(left - 1, top - 1, left + BAR + 1, top + BAR_HEIGHT + 1, FRAME);
        double full = ClientLight.fullness() * BAR;
        for (int piece = 0; piece < PIECES; piece++) {
            int start = piece * PIECE;
            int end = start + PIECE - 1;
            canvas.fill(left + start, top, left + end, top + BAR_HEIGHT, EMPTY);
            int filled = (int) Math.round(Math.min(end, full));
            if (filled > start) {
                canvas.fillGradient(left + start, top, left + filled, top + BAR_HEIGHT, 0xFF000000 | color, 0xFF000000 | ClientLight.scaled(color, 0.72));
            }
        }
        if (state.charge() > 0) {
            canvas.fill(left, top + BAR_HEIGHT + 2, left + (int) Math.round(BAR * state.charge()), top + BAR_HEIGHT + 3, CHARGE);
        }
        cells(canvas, left, top - CELL - 2, state);
    }

    /** Small lozenges, all alight once there are enough. */
    private static void cells(Canvas canvas, int left, int top, StatePacket state) {
        int all = ClientLight.options().cells();
        boolean ready = state.bloom() >= all;
        long time = System.currentTimeMillis();
        double pulse = ready ? 0.75 + 0.25 * Math.sin(time / 120D) : 1;
        int first = left + BAR - all * (CELL + 1) + 1;
        for (int cell = 0; cell < all; cell++) {
            boolean isFull = cell < state.bloom() || state.isBlooming();
            int color = isFull ? 0xFF000000 | ClientLight.scaled(ready || state.isBlooming() ? 0xFFF3C0 : GOLD, pulse) : EMPTY;
            lozenge(canvas, first + cell * (CELL + 1), top, color);
        }
    }

    private static void lozenge(Canvas canvas, int x, int y, int color) {
        canvas.fill(x + 2, y, x + 3, y + 5, color);
        canvas.fill(x + 1, y + 1, x + 2, y + 4, color);
        canvas.fill(x + 3, y + 1, x + 4, y + 4, color);
        canvas.fill(x, y + 2, x + 1, y + 3, color);
        canvas.fill(x + 4, y + 2, x + 5, y + 3, color);
    }
}
