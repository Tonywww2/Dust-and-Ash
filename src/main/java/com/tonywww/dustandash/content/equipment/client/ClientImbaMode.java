package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import net.minecraft.client.Minecraft;

/** Whether the server plays with the stronger numbers of {@code ImbaRules}, as far as this client knows. */
public final class ClientImbaMode {
    private static boolean synchronizedWithServer;
    private static boolean enabled;

    private ClientImbaMode() {
    }

    /** What the server sent; before that the own config counts, but only in a single player world. */
    public static boolean enabled() {
        if (synchronizedWithServer) {
            return enabled;
        }
        return Minecraft.getInstance().getSingleplayerServer() != null && EquipmentConfig.IMBA_MODE.get();
    }

    static void update(boolean enabled) {
        ClientImbaMode.enabled = enabled;
        synchronizedWithServer = true;
    }

    static void clear() {
        enabled = false;
        synchronizedWithServer = false;
    }
}
