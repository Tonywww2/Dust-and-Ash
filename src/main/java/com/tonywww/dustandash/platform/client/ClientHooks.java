package com.tonywww.dustandash.platform.client;

//? if >=26.1 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
*///?} else {
import net.minecraft.client.gui.screens.Screen;
//?}
//? if neoforge && <26.1 {
/*import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;
*///?}

/** Keyboard state and sending, for client code. */
public final class ClientHooks {
    private ClientHooks() {
    }

    public static boolean isShiftDown() {
        //? if >=26.1 {
        /*return Minecraft.getInstance().hasShiftDown();
        *///?} else {
        return Screen.hasShiftDown();
        //?}
    }

    public static boolean isAltDown() {
        //? if >=26.1 {
        /*return Minecraft.getInstance().hasAltDown();
        *///?} else {
        return Screen.hasAltDown();
        //?}
    }

    //? if neoforge && <26.1 {
    /*public static void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }
    *///?}

    //? if >=26.1 {
    /*public static void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
    }
    *///?}
}
