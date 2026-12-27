package com.tonywww.dustandash.content;

import com.tonywww.dustandash.content.boss.Boss;
import com.tonywww.dustandash.content.equipment.Equipment;
import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.utility.SharpenFlint;
import com.tonywww.dustandash.content.illumiarm.Illumiarm;
import com.tonywww.dustandash.content.machine.Machines;
import com.tonywww.dustandash.content.material.Materials;
import com.tonywww.dustandash.content.reactor.Reactor;
import com.tonywww.dustandash.content.world.World;
import com.tonywww.dustandash.content.world.WorldBlocks;

/**
 * The content's catalogue: starts every content module. The order counts for block entities, menus, recipe types, network
 * messages and config options, which are registered as they are declared; blocks and items follow {@link RegistrationOrder}.
 */
public final class Content {
    private Content() {
    }

    /** Called once by {@code DustAndAsh.init()}, after the framework. */
    public static void bootstrap() {
        RegistrationOrder.apply();
        Materials.bootstrap();
        World.bootstrap();
        Machines.bootstrap();
        Reactor.bootstrap();
        Equipment.bootstrap();
        Boss.bootstrap(EquipmentItems.SHARPEN_FLINT);
        SharpenFlint.onCut(Boss::bleed);
        Illumiarm.bootstrap(() -> EquipmentConfig.IMBA_MODE.get());
        CreativeTabs.bootstrap();
    }
}
