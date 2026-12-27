package com.tonywww.dustandash.content.illumiarm;

import com.tonywww.dustandash.api.IllumiarmApi;
import com.tonywww.dustandash.api.IllumiarmApi.Build;
import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.client.IllumiarmClient;
import com.tonywww.dustandash.content.illumiarm.combat.AssemblyPacket;
import com.tonywww.dustandash.content.illumiarm.combat.BladeForm;
import com.tonywww.dustandash.content.illumiarm.combat.Combat;
import com.tonywww.dustandash.content.illumiarm.combat.InputPacket;
import com.tonywww.dustandash.content.illumiarm.combat.Marks;
import com.tonywww.dustandash.content.illumiarm.combat.PierceForm;
import com.tonywww.dustandash.content.illumiarm.combat.StatePacket;
import com.tonywww.dustandash.content.illumiarm.part.PartsPacket;
import com.tonywww.dustandash.content.illumiarm.petal.Effects;
import com.tonywww.dustandash.content.illumiarm.petal.Triggers;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.entity.PlatformEntityEvents;
import com.tonywww.dustandash.platform.level.PlatformLevelEvents;
import com.tonywww.dustandash.platform.player.PlatformPlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;

/** The Illumiarm: a weapon that is put together from parts, which data packs describe, and that fights with light. */
public final class Illumiarm {
    private static BooleanSupplier imba = () -> false;

    private Illumiarm() {
    }

    /** {@code imbaMode} says whether the mod's weapons are as strong as they once were. */
    public static void bootstrap(BooleanSupplier imbaMode) {
        imba = imbaMode;
        IllumiarmItems.bootstrap();
        IllumiarmBlocks.bootstrap();
        IllumiarmConfig.bootstrap();
        IllumiarmEntities.bootstrap();
        IllumiarmSounds.bootstrap();
        PartsPacket.bootstrap();
        StatePacket.bootstrap();
        InputPacket.bootstrap();
        AssemblyPacket.bootstrap();
        IllumiarmApi.registerAction("dustandash:pierce", new PierceForm());
        IllumiarmApi.registerAction("dustandash:blade", new BladeForm());
        Triggers.register();
        Effects.register();
        IllumiarmApi.provide(new Provider());
        listen();
        if (Platform.isPhysicalClient()) {
            IllumiarmClient.bootstrap();
        }
    }

    private static void listen() {
        PlatformPlayerEvents.onDataSent(Illumiarm::tell);
        PlatformConfig.onCommonReload(server -> server.getPlayerList().getPlayers().forEach(Illumiarm::tell));
        PlatformPlayerEvents.onTickEnd(Combat::tick);
        PlatformPlayerEvents.onLogout(Combat::leave);
        PlatformPlayerEvents.onRespawn(Combat::respawn);
        PlatformEntityEvents.onAttack(Marks::onAttack);
        PlatformEntityEvents.onDamage(Combat::onDamage);
        PlatformEntityEvents.onDamage(Marks::onDamage);
        PlatformLevelEvents.onTickEnd(Marks::tick);
        PlatformLevelEvents.onUnload(Marks::forget);
    }

    private static void tell(ServerPlayer player) {
        PartsPacket.send(player, IllumiarmConfig.Shared.now());
    }

    static boolean isImba() {
        return imba.getAsBoolean();
    }

    private static final class Provider implements IllumiarmApi.Illumiarms {
        @Override
        public boolean isIllumiarm(ItemStack stack) {
            return stack.getItem() instanceof IllumiarmItem;
        }

        @Override
        public Build read(ItemStack stack) {
            return Loadout.read(stack);
        }

        @Override
        public void write(ItemStack stack, Build build) {
            Loadout.write(stack, build);
        }

        @Override
        public Wielder wielder(ServerPlayer player) {
            return Combat.wielder(player);
        }
    }
}
