package com.tonywww.dustandash.content.illumiarm;

import com.tonywww.dustandash.content.illumiarm.combat.BeamEntity;
import com.tonywww.dustandash.content.illumiarm.combat.SlashEntity;
import com.tonywww.dustandash.content.illumiarm.petal.LightFieldEntity;
import com.tonywww.dustandash.content.illumiarm.petal.LightMoteEntity;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Supplier;

/** The light that Illumiarms send into the world. None of it is saved. */
public final class IllumiarmEntities {
    /** Goes from the hand of a player to wherever they look. */
    public static final Supplier<EntityType<BeamEntity>> BEAM = PlatformRegistry.entity(
        "illumiarm_beam", BeamEntity::new, MobCategory.MISC, builder -> builder.sized(0.1F, 0.1F).clientTrackingRange(8).updateInterval(2).noSave().noSummon());

    /** The way of a blade. */
    public static final Supplier<EntityType<SlashEntity>> SLASH = PlatformRegistry.entity(
        "illumiarm_slash", SlashEntity::new, MobCategory.MISC, builder -> builder.sized(0.1F, 0.1F).clientTrackingRange(6).updateInterval(20).noSave().noSummon());

    /** Light that stays somewhere for a while. */
    public static final Supplier<EntityType<LightFieldEntity>> LIGHT_FIELD = PlatformRegistry.entity(
        "illumiarm_light_field", LightFieldEntity::new, MobCategory.MISC, builder -> builder.sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(20).noSave().noSummon());

    /** Light that flies to whoever it belongs to. */
    public static final Supplier<EntityType<LightMoteEntity>> LIGHT_MOTE = PlatformRegistry.entity(
        "illumiarm_light_mote", LightMoteEntity::new, MobCategory.MISC, builder -> builder.sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(1).noSave().noSummon());

    private IllumiarmEntities() {
    }

    static void bootstrap() {
    }
}
