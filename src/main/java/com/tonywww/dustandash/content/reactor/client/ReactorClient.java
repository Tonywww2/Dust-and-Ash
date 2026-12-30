package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.ReactorConfig;
import com.tonywww.dustandash.content.reactor.ReactorEntities;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.reactor.ReactorMenus;
import com.tonywww.dustandash.content.reactor.beam.NeutronBeam;
import com.tonywww.dustandash.content.reactor.beam.NeutronContainer;
import com.tonywww.dustandash.content.reactor.beam.NeutronContainerEntity;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentChamberEntity;
import com.tonywww.dustandash.content.reactor.ray.DeathRay;
import com.tonywww.dustandash.content.reactor.ray.DeathRayEntity;
import com.tonywww.dustandash.content.reactor.ray.GunPlugin;
import com.tonywww.dustandash.content.reactor.ray.NeutronRayGun;
import com.tonywww.dustandash.content.reactor.ray.RayPower;
import com.tonywww.dustandash.content.reactor.ray.RayStrike;
import com.tonywww.dustandash.content.reactor.simulator.OpenSimulatorPacket;
import com.tonywww.dustandash.core.text.client.TooltipApi;
import com.tonywww.dustandash.platform.client.PlatformClient;
import net.minecraft.world.level.block.Block;

import java.util.Locale;
import java.util.function.Supplier;

import static com.tonywww.dustandash.core.text.ExactValues.blocks;
import static com.tonywww.dustandash.core.text.ExactValues.literal;
import static com.tonywww.dustandash.core.text.ExactValues.minutes;
import static com.tonywww.dustandash.core.text.ExactValues.number;
import static com.tonywww.dustandash.core.text.ExactValues.percent;
import static com.tonywww.dustandash.core.text.ExactValues.seconds;

/** The client half of the module: screens, the simulator, rays, the neutron bar in tooltips and the mark on full items. */
public final class ReactorClient {
    private ReactorClient() {
    }

    public static void bootstrap() {
        PlatformClient.screen(ReactorMenus.FISSION_REACTOR_CONTROLLER_CONTAINER, FissionReactorControllerScreen::new);
        PlatformClient.screen(ReactorMenus.FISSION_REACTOR_INTERFACE_CONTAINER, FissionReactorInterfaceScreen::new);
        PlatformClient.screen(ReactorMenus.NEUTRON_CONTAINER, NeutronContainerScreen::new);
        PlatformClient.screen(ReactorMenus.BOMBARDMENT_CHAMBER, BombardmentChamberScreen::new);
        OpenSimulatorPacket.MESSAGE.handleOnClient(ReactorSimulatorScreen::open);
        PlatformClient.shape(ReactorEntities.NEUTRON_RAY, NeutronRayShape::of);
        PlatformClient.onItemTooltip(NeutronTooltip::removeLegacyLore);
        PlatformClient.onTooltipPart(NeutronTooltip::of);
        PlatformClient.itemMark(NeutronMark::draw);
        PlatformClient.onSetup(ReactorClient::describeItems);
        PlatformClient.onSetup(ReactorClient::describeBlocks);
    }

    private static void describeItems() {
        TooltipApi.plain(ReactorItems.REACTOR_SIMULATOR.get(), "reactor_simulator", 2);
        TooltipApi.exact(ReactorItems.NEUTRON_RAY_GUN.get(), "neutron_ray_gun", 4, new int[]{1, 2, 3}, stack -> new Object[]{
            seconds(NeutronRayGun.INTERVAL), number(ReactorConfig.RAYS.gunDamage()), percent(ReactorConfig.RAYS.gunHealth()), number(NeutronRayGun.cost(stack)),
            number(NeutronRayGun.RANGE), percent(1 - RayStrike.SHARE_BEHIND_TARGET), number(ReactorConfig.RAYS.gunCapacity()), percent(RayStrike.DRY_SHARE)});
        for (GunPlugin.Kind kind : GunPlugin.Kind.values()) {
            TooltipApi.plain(ReactorItems.plugin(kind), "gun_plugin." + kind.name().toLowerCase(Locale.ROOT), 1);
        }
    }

    private static void describeBlocks() {
        TooltipApi.plain(ReactorBlocks.NEUTRON_PORT.get().asItem(), "neutron_port", 2);
        TooltipApi.exact(ReactorBlocks.NEUTRON_GUIDE.get().asItem(), "neutron_guide", 3, new int[]{1, 2}, stack -> new Object[]{
            blocks(NeutronBeam.REACH), percent(1 - NeutronBeam.GAP_SHARE), blocks(NeutronBeam.WIDEST_GAP)});
        TooltipApi.exact(ReactorBlocks.CRYSTAL_BEND.get().asItem(), "crystal_bend", 3, new int[]{1}, stack -> new Object[]{percent(1 - NeutronBeam.BEND_SHARE)});
        describeContainer(ReactorBlocks.NEUTRON_CONTAINER, "neutron_container", 4, 1, 3);
        describeContainer(ReactorBlocks.LIGHT_NEUTRON_CONTAINER, "light_neutron_container", 4, 1, 2, 3);
        describeContainer(ReactorBlocks.VOID_NEUTRON_CONTAINER, "void_neutron_container", 3, 2);
        TooltipApi.exact(ReactorBlocks.BOMBARDMENT_CHAMBER.get().asItem(), "bombardment_chamber", 4, new int[]{1}, stack -> new Object[]{
            number(BombardmentChamberEntity.NEUTRONS_PER_ITEM * 20)});
        TooltipApi.exact(ReactorBlocks.DEATH_RAY.get().asItem(), "death_ray", 4, new int[]{1, 2, 3, 4}, stack -> {
            RayPower most = RayPower.ofDeathRay(DeathRayEntity.MOST * DeathRayEntity.INTERVAL, DeathRayEntity.INTERVAL);
            return new Object[]{
                blocks(DeathRay.RANGE), seconds(DeathRayEntity.INTERVAL), number(DeathRayEntity.MOST * 20), number(most.damage()), percent(most.healthShare()),
                percent(1 - RayStrike.SHARE_BEHIND_TARGET), percent(RayStrike.DRY_SHARE)};
        });
    }

    private static void describeContainer(Supplier<Block> container, String key, int detailLines, int... exactLines) {
        TooltipApi.exact(container.get().asItem(), key, detailLines, exactLines, stack -> {
            double halfLife = ((NeutronContainer) container.get()).getGrade().halfLife();
            return new Object[]{
                number(NeutronContainerEntity.CAPACITY), halfLife > 0 ? minutes(halfLife) : literal("∞"), number(NeutronContainerEntity.DECAYS_PER_ITEM)};
        });
    }
}
