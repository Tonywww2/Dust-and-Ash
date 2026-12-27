package com.tonywww.dustandash.platform.client;

import com.tonywww.dustandash.core.ModInfo;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
//? if forge {
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
*///?}
//? if >=26.1 {
/*import com.tonywww.dustandash.platform.PlatformIdentifier;
*///?}

/**
 * Keys of the mod's own, which the player can change in the controls, and the attack key for items that do something else with it.
 * Call the methods from client code while the mod is constructed.
 */
public final class PlatformKeys {
    private static final List<Key> KEYS = new ArrayList<>();
    private static final List<Predicate<ItemStack>> OWN_ATTACK = new ArrayList<>();
    private static final List<Runnable> TICK_END = new ArrayList<>();
    //? if >=26.1 {
    /*private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(PlatformIdentifier.id("keys"));
    *///?}

    /** The attack key was pressed since the last tick, if only for a moment. */
    private static boolean clicked;

    private PlatformKeys() {
    }

    /** One key. */
    public static final class Key {
        private final KeyMapping mapping;

        private Key(KeyMapping mapping) {
            this.mapping = mapping;
        }

        /** Whether it was pressed since this was asked last, once for every time. */
        public boolean wasPressed() {
            return mapping.consumeClick();
        }

        /** What is written on it. */
        public Component label() {
            return mapping.getTranslatedKeyMessage();
        }
    }

    /** {@code code} is one of {@code InputConstants}; the name of the key is {@code key.dustandash.<name>}. */
    public static Key add(String name, int code) {
        String title = "key." + ModInfo.MOD_ID + "." + name;
        //? if >=26.1 {
        /*Key key = new Key(new KeyMapping(title, code, CATEGORY));
        *///?} else {
        Key key = new Key(new KeyMapping(title, code, "key.categories." + ModInfo.MOD_ID));
        //?}
        KEYS.add(key);
        return key;
    }

    /** With such an item in the main hand the attack key neither hits nor digs, and the arm stays still. */
    public static void takeAttack(Predicate<ItemStack> items) {
        OWN_ATTACK.add(items);
    }

    /** After every tick of the client, also without a world. */
    public static void onTickEnd(Runnable task) {
        TICK_END.add(task);
    }

    /** Whether the player holds the attack key, or has pressed it since the last tick, and not in a screen. */
    public static boolean isAttackDown() {
        return (clicked || Minecraft.getInstance().options.keyAttack.isDown()) && !PlatformClient.isScreenOpen();
    }

    public static boolean isUseDown() {
        return Minecraft.getInstance().options.keyUse.isDown() && !PlatformClient.isScreenOpen();
    }

    /** Called by the loader entrypoint on the physical client. */
    public static void bind(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            //? if >=26.1 {
            /*event.registerCategory(CATEGORY);
            *///?}
            KEYS.forEach(key -> event.register(key.mapping));
        });
        //? if forge {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                endTick();
            }
        });
        MinecraftForge.EVENT_BUS.addListener(PlatformKeys::click);
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> endTick());
        NeoForge.EVENT_BUS.addListener(PlatformKeys::click);
        *///?}
    }

    private static void endTick() {
        TICK_END.forEach(Runnable::run);
        clicked = false;
    }

    private static void click(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.isAttack() && player != null && OWN_ATTACK.stream().anyMatch(items -> items.test(player.getMainHandItem()))) {
            event.setSwingHand(false);
            event.setCanceled(true);
            clicked = true;
        }
    }
}
