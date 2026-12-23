package com.tonywww.dustandash.platform.equipment.client;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.equipment.PlatformGeoSword;
//? if forge {
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
//?}
//? if neoforge && <26.1 {
/*import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
*///?}
//? if <26.1 {
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
//?}
//? if >=26.1 {
/*import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
*///?}

/** Draws every {@link PlatformGeoSword} with the files its model name stands for. */
public final class GeoSwordRendering {
    private GeoSwordRendering() {
    }

    //? if neoforge && <26.1 {
    /*/^* NeoForge 1.21.1 takes item renderers in an event; elsewhere the sword hands its own over. Called by the loader entrypoint. ^/
    public static void bind(IEventBus modBus) {
        modBus.addListener((RegisterClientExtensionsEvent event) ->
            PlatformGeoSword.all().forEach(sword -> event.registerItem(extensions(), sword)));
    }
    *///?}

    //? if <26.1 {
    /** What the item hands to the loader; the renderer is made when the item is drawn first. */
    public static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            private GeoItemRenderer<PlatformGeoSword> renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new GeoItemRenderer<>(new SwordModel());
                }
                return renderer;
            }
        };
    }

    private static final class SwordModel extends GeoModel<PlatformGeoSword> {
        @Override
        public ResourceLocation getModelResource(PlatformGeoSword sword) {
            return PlatformIdentifier.id("geo/item/" + sword.model() + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(PlatformGeoSword sword) {
            return PlatformIdentifier.id("textures/item/" + sword.model() + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(PlatformGeoSword sword) {
            return PlatformIdentifier.id("animations/item/" + sword.model() + ".animation.json");
        }
    }
    //?} else {
    /*/^* What the item hands to GeckoLib; the renderer is made when the item is drawn first. ^/
    public static GeoRenderProvider provider(PlatformGeoSword sword) {
        return new GeoRenderProvider() {
            private GeoItemRenderer<PlatformGeoSword> renderer;

            @Override
            public GeoItemRenderer<?> getGeoItemRenderer() {
                if (renderer == null) {
                    renderer = new GeoItemRenderer<>(new SwordModel(sword.model()));
                }
                return renderer;
            }
        };
    }

    private static final class SwordModel extends GeoModel<PlatformGeoSword> {
        private final String model;

        private SwordModel(String model) {
            this.model = model;
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return PlatformIdentifier.id("item/" + model);
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return PlatformIdentifier.id("textures/item/" + model + ".png");
        }

        @Override
        public Identifier getAnimationResource(PlatformGeoSword sword) {
            return PlatformIdentifier.id("item/" + model);
        }
    }
    *///?}
}
