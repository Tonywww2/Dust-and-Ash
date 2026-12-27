package com.tonywww.dustandash.content.illumiarm.part;

import com.google.gson.JsonParser;
import com.tonywww.dustandash.content.illumiarm.IllumiarmConfig;
import com.tonywww.dustandash.platform.network.PlatformNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.TreeMap;

/**
 * Tells a client all parts and the options it needs, so that what is shown and explained there is what holds on the server.
 *
 * @param files  see {@link Parts#files}
 * @param shared see {@link IllumiarmConfig.Shared}, as text
 */
public record PartsPacket(Map<String, String> files, String shared) {
    public static final PlatformNetwork.Message<PartsPacket> MESSAGE = PlatformNetwork.toClient(
        "illumiarm", PartsPacket.class, PartsPacket::write, PartsPacket::read);
    private static final int LONGEST = 1 << 18;

    public static void bootstrap() {
    }

    public static void send(ServerPlayer player, IllumiarmConfig.Shared shared) {
        MESSAGE.sendToPlayer(player, new PartsPacket(Parts.of(player.level()).files(), shared.write().toString()));
    }

    public IllumiarmConfig.Shared options() {
        return IllumiarmConfig.Shared.read(JsonParser.parseString(shared).getAsJsonObject());
    }

    public static PartsPacket read(FriendlyByteBuf buffer) {
        Map<String, String> files = new TreeMap<>();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            files.put(buffer.readUtf(), buffer.readUtf(LONGEST));
        }
        return new PartsPacket(files, buffer.readUtf());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(files.size());
        files.forEach((name, text) -> {
            buffer.writeUtf(name);
            buffer.writeUtf(text, LONGEST);
        });
        buffer.writeUtf(shared);
    }
}
