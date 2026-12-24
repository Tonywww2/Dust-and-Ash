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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.Nullable;
*///?}
//? if <26.1 {
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
//?}
//? if >=26.1 {
/*import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.resources.Identifier;
*///?}

/** Draws every {@link PlatformGeoSword} with the files its model name stands for; what its glowmask shows needs no light. */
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
                    renderer.addRenderLayer(new GlowLayer(renderer));
                }
                return renderer;
            }
        };
    }

    /** GeckoLib shades what glows like the sides of a block; here it is as bright as in its picture from every side, as from 26.1 on. */
    private static final class GlowLayer extends AutoGlowingGeoLayer<PlatformGeoSword> {
        private GlowLayer(GeoRenderer<PlatformGeoSword> renderer) {
            super(renderer);
        }

        //? if forge {
        @Override
        protected RenderType getRenderType(PlatformGeoSword sword) {
            super.getRenderType(sword);
        //?} else {
        /*@Override
        protected RenderType getRenderType(PlatformGeoSword sword, @Nullable MultiBufferSource buffers) {
            super.getRenderType(sword, buffers);
        *///?}
            // The call above has made the picture, which GeckoLib cuts out of the sword's own.
            return GlowType.of(PlatformIdentifier.id("textures/item/" + sword.model() + "_glowmask.png"));
        }
    }

    /** Only the class that it extends gives access to the parts of a render type. */
    private static final class GlowType extends RenderStateShard {
        private static final Map<ResourceLocation, RenderType> TYPES = new ConcurrentHashMap<>();

        private GlowType() {
            super("", () -> { }, () -> { });
        }

        private static RenderType of(ResourceLocation texture) {
            return TYPES.computeIfAbsent(texture, key -> RenderType.create("dustandash_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
                RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                    .setTextureState(new TextureStateShard(key, false, false))
                    .setCullState(NO_CULL)
                    .createCompositeState(false)));
        }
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
                    renderer = new SwordRenderer(sword);
                }
                return renderer;
            }
        };
    }

    private static final class SwordRenderer extends GeoItemRenderer<PlatformGeoSword> {
        private SwordRenderer(PlatformGeoSword sword) {
            super(new SwordModel(sword.model()));
            withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override
        public void addRenderData(PlatformGeoSword sword, RenderData data, GeoRenderState state, float partialTick) {
            state.addGeckolibData(PlatformGeoSword.LOOP, sword.loop(data.itemStack()));
        }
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
