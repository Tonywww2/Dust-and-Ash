package com.tonywww.dustandash.content.material;

import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** The tags the mod's code and recipes ask for. */
public final class ModTags {
    private ModTags() {
    }

    private static <T> TagKey<T> tag(ResourceKey<Registry<T>> registry, String name) {
        return TagKey.create(registry, PlatformIdentifier.id(ModInfo.MOD_ID, name));
    }

    public static final class Blocks {
        /** Dust settles on these blocks … */
        public static final TagKey<Block> DUST_ABLE = tag(Registries.BLOCK, "dust_able");
        /** … unless they are listed here. */
        public static final TagKey<Block> NOT_DUST_ABLE = tag(Registries.BLOCK, "not_dust_able");
        /** Fills the faces of the fission reactor between its casing. */
        public static final TagKey<Block> FISSION_REACTOR_WALL = tag(Registries.BLOCK, "fission_reactor_wall");
        /** Neutrons do not get through these blocks, nor through water. */
        public static final TagKey<Block> STOPS_NEUTRONS = tag(Registries.BLOCK, "stops_neutrons");

        private Blocks() {
        }
    }

    public static final class Items {
        /** The integrated block collects these items when they lie around it. */
        public static final TagKey<Item> CRAFT_MATERIAL = tag(Registries.ITEM, "craft_material");
        /** Every element dust. */
        public static final TagKey<Item> ELEMENT_DUST = tag(Registries.ITEM, "element_dust");
        public static final TagKey<Item> SCRAPS = tag(Registries.ITEM, "scraps");
        public static final TagKey<Item> MILLING_BLACKLIST = tag(Registries.ITEM, "milling_blacklist");
        public static final TagKey<Item> CENTRIFUGE_CATALYST = tag(Registries.ITEM, "centrifuge_catalyst");
        /** Nano machines leave these items alone. */
        public static final TagKey<Item> NANO_BLACKLIST = tag(Registries.ITEM, "nano_blacklist");
        /** What may hold neutrons that it has absorbed before it goes into a bombardment chamber. */
        public static final TagKey<Item> NEUTRON_CONTAINER = tag(Registries.ITEM, "neutron_container");
        /** Ash of any mod. */
        public static final TagKey<Item> ASH = TagKey.create(Registries.ITEM, PlatformIdentifier.id(PlatformIdentifier.commonNamespace(), "ash"));

        private Items() {
        }
    }

    public static final class EntityTypes {
        /** For them the outside does not exist: it never opens around them, neither slows nor strikes them, and does not see what they take. */
        public static final TagKey<EntityType<?>> OUTSIDE_RIFT_IMMUNE = tag(Registries.ENTITY_TYPE, "outside_rift_immune");
        /** There is little water in them that could stop neutrons, so a ray of neutrons does only half the damage. */
        public static final TagKey<EntityType<?>> HOLDS_LITTLE_WATER = tag(Registries.ENTITY_TYPE, "holds_little_water");

        private EntityTypes() {
        }
    }

    public static final class DamageTypes {
        /** Damage that never calls a light staff. */
        public static final TagKey<DamageType> LIGHT_HALO_EXCLUDED = tag(Registries.DAMAGE_TYPE, "light_halo_excluded");
        /** Damage a Dark Forged Halo does not react to. */
        public static final TagKey<DamageType> DARK_HALO_EXCLUDED = tag(Registries.DAMAGE_TYPE, "dark_halo_excluded");

        private DamageTypes() {
        }
    }

    public static final class MobEffects {
        /** What a Dark Forged Halo may put on its wearer's target. */
        public static final TagKey<MobEffect> DARK_HALO_EFFECTS = tag(Registries.MOB_EFFECT, "dark_halo_effects");

        private MobEffects() {
        }
    }
}
