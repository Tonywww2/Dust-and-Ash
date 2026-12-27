package com.tonywww.dustandash.content.illumiarm.combat;

import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.network.FriendlyByteBuf;

/** A key that the player has pressed or let go with an Illumiarm in the hand. The use key only comes when it is let go; the item sees it go down. */
public record InputPacket(Kind kind) {
    public static final PlatformNetwork.Message<InputPacket> MESSAGE = PlatformNetwork.toServer("illumiarm_input", InputPacket.class,
        InputPacket::write, InputPacket::read, (packet, player) -> Combat.input(player, packet.kind()));

    /** Which key. */
    public enum Kind {
        ATTACK_DOWN,
        ATTACK_UP,
        SKILL_UP,
        SWITCH,
        BLOOM
    }

    public static void bootstrap() {
    }

    public static void send(Kind kind) {
        MESSAGE.sendToServer(new InputPacket(kind));
    }

    private static InputPacket read(FriendlyByteBuf buffer) {
        return new InputPacket(buffer.readEnum(Kind.class));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(kind);
    }
}
