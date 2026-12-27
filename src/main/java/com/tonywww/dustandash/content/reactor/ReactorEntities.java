package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.ray.NeutronRayEntity;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Supplier;

/** What the module puts into the world besides blocks. */
public final class ReactorEntities {
    /** The light of a ray; never saved with the world. */
    public static final Supplier<EntityType<NeutronRayEntity>> NEUTRON_RAY = PlatformRegistry.entity(
        "neutron_ray", NeutronRayEntity::new, MobCategory.MISC, builder -> builder.sized(0.1F, 0.1F).clientTrackingRange(10).updateInterval(1).noSave().noSummon());

    private ReactorEntities() {
    }

    static void bootstrap() {
    }
}
