package com.tonywww.dustandash.platform.illumiarm.client;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.illumiarm.PlatformIllumiarm;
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
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.ToIntFunction;
//?}
//? if >=26.1 {
/*import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;

import java.util.function.ToIntFunction;
*///?}

/** Draws every {@link PlatformIllumiarm} with its files. What shines needs no light, and shines through where its picture does. */
public final class IllumiarmRendering {
    private static final int WHITE = 0xFFFFFFFF;

    private IllumiarmRendering() {
    }

    private static String texture(String name) {
        return "textures/item/" + name + ".png";
    }

    //? if neoforge && <26.1 {
    /*/^* NeoForge 1.21.1 takes item renderers in an event; elsewhere the item hands its own over. Called by the loader entrypoint. ^/
    public static void bind(IEventBus modBus) {
        modBus.addListener((RegisterClientExtensionsEvent event) ->
            PlatformIllumiarm.all().forEach(illumiarm -> event.registerItem(extensions(), illumiarm)));
    }
    *///?}

    //? if <26.1 {
    /** What the item hands to the loader; the renderer is made when the item is drawn first. */
    public static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            private Renderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new Renderer();
                }
                return renderer;
            }
        };
    }

    private static final class Renderer extends GeoItemRenderer<PlatformIllumiarm> {
        private Renderer() {
            super(new Model());
            addRenderLayer(new LightLayer(this, item -> item.texture() + "_glowmask", glow -> WHITE));
            addRenderLayer(new LightLayer(this, item -> item.model() + "_light_1", PlatformIllumiarm.Glow::first));
            addRenderLayer(new LightLayer(this, item -> item.model() + "_light_2", PlatformIllumiarm.Glow::second));
        }
    }

    /** One of the pictures that shine, in one colour. */
    private static final class LightLayer extends GeoRenderLayer<PlatformIllumiarm> {
        private final GeoItemRenderer<PlatformIllumiarm> owner;
        private final Function<PlatformIllumiarm, String> picture;
        private final ToIntFunction<PlatformIllumiarm.Glow> color;

        private LightLayer(GeoItemRenderer<PlatformIllumiarm> owner, Function<PlatformIllumiarm, String> picture, ToIntFunction<PlatformIllumiarm.Glow> color) {
            super(owner);
            this.owner = owner;
            this.picture = picture;
            this.color = color;
        }

        @Override
        public void render(PoseStack pose, PlatformIllumiarm item, BakedGeoModel model, RenderType usual, MultiBufferSource buffers, VertexConsumer buffer,
                           float partialTick, int light, int overlay) {
            int tint = color.applyAsInt(item.glow(owner.getCurrentItemStack()));
            RenderType type = GlowType.of(PlatformIdentifier.id(texture(picture.apply(item))));
            //? if forge {
            getRenderer().reRender(model, pose, buffers, item, type, buffers.getBuffer(type), partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                (tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, (tint >>> 24) / 255F);
            //?} else {
            /*getRenderer().reRender(model, pose, buffers, item, type, buffers.getBuffer(type), partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, tint);
            *///?}
        }
    }

    /** Only the class that it extends gives access to the parts of a render type. */
    private static final class GlowType extends RenderStateShard {
        private static final Map<ResourceLocation, RenderType> TYPES = new ConcurrentHashMap<>();

        private GlowType() {
            super("", () -> { }, () -> { });
        }

        private static RenderType of(ResourceLocation texture) {
            return TYPES.computeIfAbsent(texture, key -> RenderType.create("dustandash_illumiarm_light", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                    .setTextureState(new TextureStateShard(key, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)));
        }
    }

    private static final class Model extends GeoModel<PlatformIllumiarm> {
        @Override
        public ResourceLocation getModelResource(PlatformIllumiarm item) {
            return PlatformIdentifier.id("geo/item/" + item.model() + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(PlatformIllumiarm item) {
            return PlatformIdentifier.id(texture(item.texture()));
        }

        @Override
        public ResourceLocation getAnimationResource(PlatformIllumiarm item) {
            return PlatformIdentifier.id("animations/item/" + item.model() + ".animation.json");
        }
    }
    //?} else {
    /*/^* What the item hands to GeckoLib; the renderer is made when the item is drawn first. ^/
    public static GeoRenderProvider provider(PlatformIllumiarm item) {
        return new GeoRenderProvider() {
            private GeoItemRenderer<PlatformIllumiarm> renderer;

            @Override
            public GeoItemRenderer<?> getGeoItemRenderer() {
                if (renderer == null) {
                    renderer = new Renderer(item);
                }
                return renderer;
            }
        };
    }

    private static final class Renderer extends GeoItemRenderer<PlatformIllumiarm> {
        private Renderer(PlatformIllumiarm item) {
            super(new Model(item));
            withRenderLayer(new LightLayer(this, item.texture() + "_glowmask", glow -> WHITE));
            withRenderLayer(new LightLayer(this, item.model() + "_light_1", PlatformIllumiarm.Glow::first));
            withRenderLayer(new LightLayer(this, item.model() + "_light_2", PlatformIllumiarm.Glow::second));
        }

        @Override
        public void addRenderData(PlatformIllumiarm item, RenderData data, GeoRenderState state, float partialTick) {
            state.addGeckolibData(PlatformIllumiarm.LOOP, item.loop(data.itemStack()));
            state.addGeckolibData(PlatformIllumiarm.GLOW, item.glow(data.itemStack()));
        }
    }

    /^* One of the pictures that shine, in one colour. ^/
    private static final class LightLayer extends AutoGlowingGeoLayer<PlatformIllumiarm, GeoItemRenderer.RenderData, GeoRenderState> {
        private final Identifier picture;
        private final ToIntFunction<PlatformIllumiarm.Glow> color;

        private LightLayer(GeoItemRenderer<PlatformIllumiarm> renderer, String picture, ToIntFunction<PlatformIllumiarm.Glow> color) {
            super(renderer);
            this.picture = PlatformIdentifier.id(texture(picture));
            this.color = color;
        }

        @Override
        protected Identifier getTextureResource(GeoRenderState state) {
            return picture;
        }

        @Override
        public void submitRenderTask(RenderPassInfo<GeoRenderState> pass, SubmitNodeCollector tasks) {
            GeoRenderState state = pass.renderState();
            int usual = pass.renderColor();
            state.addGeckolibData(DataTickets.RENDER_COLOR, color.applyAsInt(state.getGeckolibData(PlatformIllumiarm.GLOW)));
            super.submitRenderTask(pass, tasks);
            state.addGeckolibData(DataTickets.RENDER_COLOR, usual);
        }
    }

    private static final class Model extends GeoModel<PlatformIllumiarm> {
        private final PlatformIllumiarm item;

        private Model(PlatformIllumiarm item) {
            this.item = item;
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return PlatformIdentifier.id("item/" + item.model());
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return PlatformIdentifier.id(texture(item.texture()));
        }

        @Override
        public Identifier getAnimationResource(PlatformIllumiarm animatable) {
            return PlatformIdentifier.id("item/" + item.model());
        }
    }
    *///?}
}
