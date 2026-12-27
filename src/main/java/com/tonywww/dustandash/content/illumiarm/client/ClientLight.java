package com.tonywww.dustandash.content.illumiarm.client;

import com.tonywww.dustandash.content.illumiarm.IllumiarmConfig;
import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.combat.StatePacket;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.platform.illumiarm.PlatformIllumiarm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/** What the server has told this client about its player's light, and how that makes an Illumiarm shine. */
public final class ClientLight {
    private static final StatePacket NOTHING = new StatePacket(0, 1, 0, 0, 0, 0, 0, false);
    private static final int WHITE = 0xFFFFFF;
    /** So bright are those of whom nobody knows how much light they have. */
    private static final double USUAL = 0.85;
    private static final double DARKEST = 0.35;
    /** How white the light is at most. */
    private static final double WHITEST = 0.8;
    /** So much of a difference is made up for in a tick. */
    private static final double HURRY = 0.35;

    private static StatePacket state = NOTHING;
    private static IllumiarmConfig.Shared options = IllumiarmConfig.Shared.USUAL;
    /** From 0 to 1; both follow the truth a little late. */
    private static double fullness;
    private static double radiance;
    private static int blocked;

    private ClientLight() {
    }

    static void receive(StatePacket packet) {
        state = packet;
        blocked = packet.blocked();
    }

    static void receive(IllumiarmConfig.Shared shared) {
        options = shared;
    }

    static void clear() {
        state = NOTHING;
        options = IllumiarmConfig.Shared.USUAL;
        fullness = 0;
        radiance = 0;
        blocked = 0;
    }

    static void tick() {
        fullness += (state.light() / Math.max(1, state.maximum()) - fullness) * HURRY;
        radiance += (state.radiance() / Math.max(1, options.top()) - radiance) * HURRY;
        blocked = Math.max(0, blocked - 1);
    }

    static StatePacket state() {
        return state;
    }

    /** What the server's options say. */
    public static IllumiarmConfig.Shared options() {
        return options;
    }

    static double fullness() {
        return Math.min(1, fullness);
    }

    static double radiance() {
        return Math.min(1, radiance);
    }

    /** Ticks without skills. */
    static int blocked() {
        return blocked;
    }

    /** The light of an Illumiarm: in the colours of its core, as bright as there is light, and whiter the more radiance there is. */
    public static PlatformIllumiarm.Glow glow(ItemStack stack) {
        Parts parts = Parts.received();
        Loadout loadout = Loadout.of(stack, parts);
        int first = loadout == null ? Loadout.PLAIN_LIGHT : loadout.color(parts, false);
        int second = loadout == null ? Loadout.PLAIN_LIGHT : loadout.color(parts, true);
        LocalPlayer player = Minecraft.getInstance().player;
        boolean isMine = player != null && player.getMainHandItem() == stack;
        double white = isMine ? radiance() * WHITEST : 0;
        double bright = isMine ? DARKEST + (1 - DARKEST) * fullness() : USUAL;
        return new PlatformIllumiarm.Glow(0xFF000000 | scaled(mixed(first, WHITE, white), bright), 0xFF000000 | scaled(mixed(second, WHITE, white), bright));
    }

    /** Between two colours, 0xRRGGBB: the first at 0 and the second at 1. */
    static int mixed(int first, int second, double part) {
        int color = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = first >> shift & 0xFF;
            color |= (int) Math.round(from + ((second >> shift & 0xFF) - from) * part) << shift;
        }
        return color;
    }

    static int scaled(int color, double bright) {
        return mixed(0, color, bright);
    }
}
