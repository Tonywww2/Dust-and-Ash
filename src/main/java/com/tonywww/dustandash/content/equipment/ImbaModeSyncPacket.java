package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** Tells a client whether the server plays with {@link ImbaRules}' stronger numbers, for tooltips and overlays. */
public record ImbaModeSyncPacket(boolean enabled) {
    public static final PlatformNetwork.Message<ImbaModeSyncPacket> MESSAGE = PlatformNetwork.toClient(
        "state", ImbaModeSyncPacket.class, ImbaModeSyncPacket::write, ImbaModeSyncPacket::read);

    /** Declares the message. The order in which the modules do this is part of the network format. */
    static void bootstrap() {
    }

    private static ImbaModeSyncPacket read(FriendlyByteBuf buffer) {
        return new ImbaModeSyncPacket(buffer.readBoolean());
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(enabled);
    }

    public static void send(ServerPlayer player) {
        MESSAGE.sendToPlayer(player, new ImbaModeSyncPacket(EquipmentConfig.IMBA_MODE.get()));
    }
}
