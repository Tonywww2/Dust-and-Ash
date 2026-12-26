package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.content.equipment.curio.LightStaffEntity;
import com.tonywww.dustandash.content.equipment.curio.OutsideEntity;
import com.tonywww.dustandash.content.equipment.weapon.LightningArcEntity;
import com.tonywww.dustandash.content.equipment.weapon.LightningProjectileEntity;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Supplier;

/** What weapons and curios send into the world. */
public final class EquipmentEntities {
    /** Shot by White Lightning. */
    public static final Supplier<EntityType<LightningProjectileEntity>> LIGHTNING_BULLET = PlatformRegistry.entity(
        "lightning_bullet", LightningProjectileEntity::new, MobCategory.MISC, builder -> builder.sized(0.25F, 0.25F));

    /** Falls on the target of a Light Forged Halo's wearer; updated every tick, so the fall looks smooth. */
    public static final Supplier<EntityType<LightStaffEntity>> LIGHT_STAFF = PlatformRegistry.entity(
        "light_staff", LightStaffEntity::new, MobCategory.MISC, builder -> builder.sized(0.5F, 5F).clientTrackingRange(8).updateInterval(1));

    /** The light on the way of a shot and into the sword; never saved with the world. */
    public static final Supplier<EntityType<LightningArcEntity>> LIGHTNING_ARC = PlatformRegistry.entity(
        "lightning_arc", LightningArcEntity::new, MobCategory.MISC, builder -> builder.sized(0.1F, 0.1F).clientTrackingRange(8).updateInterval(20).noSave().noSummon());

    /** The outside around the target of a Rift to the Outside. */
    public static final Supplier<EntityType<OutsideEntity>> OUTSIDE = PlatformRegistry.entity(
        "outside", OutsideEntity::new, MobCategory.MISC, builder -> builder.sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).noSummon());

    private EquipmentEntities() {
    }

    static void bootstrap() {
    }
}
