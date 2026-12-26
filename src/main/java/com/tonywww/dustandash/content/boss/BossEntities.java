package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Supplier;

/** The boss itself, and the ritual that calls it. */
public final class BossEntities {
    /** The size only counts for the light that falls on it: its body is wherever its blocks are. */
    public static final Supplier<EntityType<BossEntity>> AVATAR_OF_AZATHOTH = PlatformRegistry.livingEntity(
        "avatar_of_azathoth", BossEntity::new, MobCategory.MONSTER, builder -> builder.sized(3F, 3F).fireImmune().clientTrackingRange(10),
        BossEntity::attributes);

    /** Shows a ritual. It has no body of its own. */
    public static final Supplier<EntityType<RiteEntity>> RITE = PlatformRegistry.entity("rite", RiteEntity::new, MobCategory.MISC,
        builder -> builder.sized(0.5F, 0.5F).fireImmune().noSave().noSummon().clientTrackingRange(10).updateInterval(20));

    /** A small copy of what was built for the boss. */
    public static final Supplier<EntityType<ImprintEntity>> IMPRINT = PlatformRegistry.entity("shape_imprint", ImprintEntity::new, MobCategory.MISC,
        builder -> builder.sized(0.8F, 0.8F).fireImmune().clientTrackingRange(5).updateInterval(20));

    private BossEntities() {
    }

    static void bootstrap() {
    }
}
