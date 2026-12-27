package com.tonywww.dustandash.content.illumiarm.combat;

import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

/**
 * Tells a player how much light and so on they have.
 *
 * @param blocked   ticks without skills
 * @param charge    from 0 to 1
 * @param isBlooming whether a bloom is going on
 */
public record StatePacket(float light, float maximum, float radiance, int bloom, int combo, int blocked, float charge, boolean isBlooming) {
    public static final PlatformNetwork.Message<StatePacket> MESSAGE = PlatformNetwork.toClient(
        "illumiarm_state", StatePacket.class, StatePacket::write, StatePacket::read);
    /** So little is not worth a message. */
    private static final float LITTLE = 0.2F;
    private static final int BLOCKED_EVERY = 10;

    public static void bootstrap() {
    }

    /** Whether nobody would see a difference. The client counts the ticks without skills down by itself. */
    boolean looksLike(@Nullable StatePacket other) {
        return other != null && Math.abs(light - other.light) < LITTLE && maximum == other.maximum && Math.abs(radiance - other.radiance) < LITTLE
            && bloom == other.bloom && combo == other.combo && blocked <= other.blocked && blocked / BLOCKED_EVERY == other.blocked / BLOCKED_EVERY
            && charge == other.charge && isBlooming == other.isBlooming;
    }

    private static StatePacket read(FriendlyByteBuf buffer) {
        return new StatePacket(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
            buffer.readFloat(), buffer.readBoolean());
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeFloat(light);
        buffer.writeFloat(maximum);
        buffer.writeFloat(radiance);
        buffer.writeVarInt(bloom);
        buffer.writeVarInt(combo);
        buffer.writeVarInt(blocked);
        buffer.writeFloat(charge);
        buffer.writeBoolean(isBlooming);
    }
}
