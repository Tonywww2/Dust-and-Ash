package com.tonywww.dustandash.content.illumiarm.client;

import com.tonywww.dustandash.content.illumiarm.IllumiarmBlocks;
import com.tonywww.dustandash.content.illumiarm.IllumiarmEntities;
import com.tonywww.dustandash.content.illumiarm.combat.StatePacket;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.content.illumiarm.part.PartsPacket;
import com.tonywww.dustandash.core.text.client.TooltipApi;
import com.tonywww.dustandash.platform.client.PlatformClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.Map;

/** The client half of the module: what the server sends, the keys, what is on the screen, and the looks of light. */
public final class IllumiarmClient {
    private IllumiarmClient() {
    }

    public static void bootstrap() {
        PartsPacket.MESSAGE.handleOnClient(packet -> {
            Parts.receive(packet.files());
            ClientLight.receive(packet.options());
        });
        StatePacket.MESSAGE.handleOnClient(ClientLight::receive);
        PlatformClient.onLogout(() -> {
            Parts.receive(Map.of());
            ClientLight.clear();
        });
        IllumiarmKeys.bootstrap();
        IllumiarmTooltips.bootstrap();
        PlatformClient.onSetup(() -> TooltipApi.plain(IllumiarmBlocks.LAMP_FLOWER.get().asItem(), "lamp_flower", 3));
        PlatformClient.overlayBelowAll("illumiarm", IllumiarmHud::draw);
        PlatformClient.shape(IllumiarmEntities.BEAM, BeamShape::of);
        PlatformClient.shape(IllumiarmEntities.SLASH, SlashShape::of);
        PlatformClient.shape(IllumiarmEntities.LIGHT_FIELD, LightFieldShape::of);
        PlatformClient.shape(IllumiarmEntities.LIGHT_MOTE, LightMoteShape::of);
    }

    /** The use key with an Illumiarm in the main hand. */
    public static void press(Player player) {
        if (player != Minecraft.getInstance().player) {
            return;
        }
        if (player.isShiftKeyDown()) {
            if (!PlatformClient.isScreenOpen()) {
                PlatformClient.show(new IllumiarmScreen());
            }
        } else {
            IllumiarmKeys.useSkill();
        }
    }
}
