package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.curio.CurioCooldownManager.CooldownSnapshot;
import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** All running curio cooldowns of a player, for the overlay on the client. */
public record CurioCooldownSyncPacket(List<CooldownSnapshot> cooldowns) {
    public static final PlatformNetwork.Message<CurioCooldownSyncPacket> MESSAGE = PlatformNetwork.toClient(
        "state", CurioCooldownSyncPacket.class, CurioCooldownSyncPacket::write, CurioCooldownSyncPacket::read);
    private static final int MAX_COOLDOWNS = 64;

    public CurioCooldownSyncPacket {
        cooldowns = List.copyOf(cooldowns);
    }

    /** Declares the message. The order in which the modules do this is part of the network format. */
    public static void bootstrap() {
    }

    private static CurioCooldownSyncPacket read(FriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        if (size < 0 || size > MAX_COOLDOWNS) {
            throw new IllegalArgumentException("Invalid curio cooldown count: " + size);
        }
        List<CooldownSnapshot> cooldowns = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            cooldowns.add(new CooldownSnapshot(buffer.readUtf(), buffer.readVarInt(), buffer.readVarInt()));
        }
        return new CurioCooldownSyncPacket(cooldowns);
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(cooldowns.size());
        for (CooldownSnapshot cooldown : cooldowns) {
            buffer.writeUtf(cooldown.id());
            buffer.writeVarInt(cooldown.remainingTicks());
            buffer.writeVarInt(cooldown.durationTicks());
        }
    }

    public static void send(ServerPlayer player, List<CooldownSnapshot> cooldowns) {
        MESSAGE.sendToPlayer(player, new CurioCooldownSyncPacket(cooldowns));
    }
}
