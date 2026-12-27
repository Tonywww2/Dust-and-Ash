package com.tonywww.dustandash.platform.client;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.client.Squares.Rectangle;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;
//? if forge {
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import net.minecraftforge.client.model.geometry.UnbakedGeometryHelper;
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
*///?}
//? if neoforge && <26.1 {
/*import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.geometry.UnbakedGeometryHelper;
*///?}
//? if <26.1 {
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;

import java.util.function.Function;
//?} else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;
*///?}
//? if >=26.1 && <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
*///?}
//? if >=26.4 {
/*import net.minecraft.client.core.registries.ClientRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
*///?}

/**
 * The model of a flat item with holes: where its picture is see-through, but closed in all around, the outside is seen, wherever the
 * item is drawn. The model file only has to name {@code dustandash:outside_icon} as its parent.
 */
final class OutsideIcon {
    private static final String NAME = "outside_icon";
    /** The holes are in the middle of the item, which is as thick as a pixel of its picture. */
    private static final float DEPTH = 0.5F;

    private OutsideIcon() {
    }

    private static List<Rectangle> holes(SpriteContents picture) {
        int wide = picture.width();
        boolean[] solid = new boolean[wide * wide];
        for (int i = 0; i < solid.length; i++) {
            solid[i] = !picture.isTransparent(0, i % wide, i / wide);
        }
        return Squares.joined(Squares.enclosed(solid, wide), wide);
    }

    private static OutsideAfter.Drawing drawing(List<Rectangle> holes, float wide) {
        return (pose, consumer) -> holes.forEach(hole -> {
            for (int corner = 0; corner < 4; corner++) {
                float x = x(hole, corner, wide);
                float y = y(hole, corner, wide);
                //? if forge {
                consumer.vertex(pose.pose(), x, y, DEPTH).color(0xFF000000).endVertex();
                //?} else {
                /*consumer.addVertex(pose, x, y, DEPTH).setColor(0xFF000000);
                *///?}
            }
        });
    }

    private static float x(Rectangle hole, int corner, float wide) {
        return (corner < 2 ? hole.west() : hole.east()) / wide;
    }

    private static float y(Rectangle hole, int corner, float wide) {
        return 1 - (corner == 0 || corner == 3 ? hole.north() : hole.south()) / wide;
    }

    //? if <26.1 {
    private static final IGeometryLoader<Geometry> LOADER = (json, context) -> new Geometry();

    static void bind(IEventBus modBus) {
        modBus.addListener((ModelEvent.RegisterGeometryLoaders event) -> {
            //? if forge {
            event.register(NAME, LOADER);
            //?} else {
            /*event.register(PlatformIdentifier.id(NAME), LOADER);
            *///?}
        });
    }

    private record Geometry() implements IUnbakedGeometry<Geometry> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> sprites, ModelState state,
                //? if forge {
                ItemOverrides overrides, ResourceLocation place) {
                //?} else {
                /*ItemOverrides overrides) {
                *///?}
            TextureAtlasSprite picture = sprites.apply(context.getMaterial("layer0"));
            SimpleBakedModel.Builder icon = empty(context, overrides).particle(picture);
            //? if forge {
            UnbakedGeometryHelper.bakeElements(UnbakedGeometryHelper.createUnbakedItemElements(0, picture.contents()), unused -> picture, state, place)
                .forEach(icon::addUnculledFace);
            //?} else {
            /*UnbakedGeometryHelper.bakeElements(UnbakedGeometryHelper.createUnbakedItemElements(0, picture), unused -> picture, state)
                .forEach(icon::addUnculledFace);
            *///?}
            TextureAtlasSprite black = sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS, PlatformIdentifier.id("minecraft", "block/black_concrete")));
            SimpleBakedModel.Builder outside = empty(context, overrides).particle(picture);
            List<Rectangle> holes = holes(picture.contents());
            int wide = picture.contents().width();
            holes.forEach(hole -> outside.addUnculledFace(quad(hole, wide, black)));
            return new Icon(icon.build(), new Holes(outside.build()), drawing(holes, wide));
        }

        private static SimpleBakedModel.Builder empty(IGeometryBakingContext context, ItemOverrides overrides) {
            return new SimpleBakedModel.Builder(context.useAmbientOcclusion(), context.useBlockLight(), false, context.getTransforms(), overrides);
        }

        private static BakedQuad quad(Rectangle hole, float wide, TextureAtlasSprite black) {
            int[] corners = new int[32];
            for (int corner = 0; corner < 4; corner++) {
                int at = corner * 8;
                corners[at] = Float.floatToRawIntBits(x(hole, corner, wide));
                corners[at + 1] = Float.floatToRawIntBits(y(hole, corner, wide));
                corners[at + 2] = Float.floatToRawIntBits(DEPTH);
                corners[at + 3] = 0xFF000000;
                corners[at + 4] = Float.floatToRawIntBits((black.getU0() + black.getU1()) / 2);
                corners[at + 5] = Float.floatToRawIntBits((black.getV0() + black.getV1()) / 2);
                corners[at + 7] = 0x7F0000;
            }
            return new BakedQuad(corners, -1, Direction.SOUTH, black, false);
        }
    }

    private static final class Icon extends BakedModelWrapper<BakedModel> {
        private final List<BakedModel> passes;
        private final OutsideAfter.Drawing after;

        private Icon(BakedModel icon, BakedModel holes, OutsideAfter.Drawing after) {
            super(icon);
            this.passes = List.of(icon, holes);
            this.after = after;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext display, PoseStack poseStack, boolean leftHand) {
            super.applyTransform(display, poseStack, leftHand);
            // Next the game does the same, and draws both passes.
            poseStack.pushPose();
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            OutsideAfter.hold(poseStack, after);
            poseStack.popPose();
            return this;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            return passes;
        }
    }

    private static final class Holes extends BakedModelWrapper<BakedModel> {
        private Holes(BakedModel holes) {
            super(holes);
        }

        @Override
        public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            return List.of(Outside.icon());
        }
    }
    //?} else {
    /*static void bind(IEventBus modBus) {
        //? if >=26.4 {
        /^modBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.ITEM_MODEL_TYPE, PlatformIdentifier.id(NAME), () -> Unbaked.CODEC));
        ^///?} else {
        modBus.addListener((RegisterItemModelsEvent event) -> event.register(PlatformIdentifier.id(NAME), Unbaked.CODEC));
        //?}
    }

    private record Unbaked(Identifier model) implements ItemModel.Unbaked {
        private static final MapCodec<Unbaked> CODEC = Identifier.CODEC.fieldOf("model").xmap(Unbaked::new, Unbaked::model);

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(model);
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            ResolvedModel resolved = context.blockModelBaker().getModel(model);
            ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(context.blockModelBaker(), resolved, resolved.getTopTextureSlots());
            SpriteContents picture = properties.particleMaterial().sprite().contents();
            return new Icon(new CuboidItemModelWrapper.Unbaked(model, Optional.empty(), List.of()).bake(context, transformation),
                new SpecialModelWrapper<>(new Holes(drawing(holes(picture), picture.width())), properties, transformation));
        }
    }

    private record Icon(ItemModel icon, ItemModel holes) implements ItemModel {
        @Override
        public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext display, @Nullable ClientLevel level,
                @Nullable ItemOwner owner, int seed) {
            icon.update(output, stack, resolver, display, level, owner, seed);
            holes.update(output, stack, resolver, display, level, owner, seed);
            // On screens the game would draw it only once.
            output.setAnimated();
        }
    }

    private record Holes(OutsideAfter.Drawing holes) implements NoDataSpecialModelRenderer {
        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
            collector.submitCustomGeometry(poseStack, Outside.type(true), holes::draw);
            OutsideAfter.hold(poseStack, holes);
        }

        @Override
        public void getExtents(Consumer<Vector3fc> output) {
            output.accept(new Vector3f(0, 0, DEPTH));
            output.accept(new Vector3f(1, 1, DEPTH));
        }
    }
    *///?}
}
