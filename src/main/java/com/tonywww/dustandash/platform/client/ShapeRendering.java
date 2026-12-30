package com.tonywww.dustandash.platform.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.entity.Entity;

import java.util.List;
//? if >=26.1 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
//?}
//? if forge {
import net.minecraft.resources.ResourceLocation;
//?}
//? if neoforge && <26.1 {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/** Draws a {@link WorldShape}, for entities and for worn items. */
public final class ShapeRendering {
    /** Light of the sky and of blocks as the game packs them, both at their most. */
    private static final int FULL_LIGHT = 0xF000F0;

    private ShapeRendering() {
    }

    //? if >=26.1 {
    /*/^* Draws a shape that brings its own light. ^/
    public static void draw(WorldShape shape, PoseStack poseStack, SubmitNodeCollector collector) {
        draw(shape, poseStack, collector, FULL_LIGHT);
    }

    private static void draw(WorldShape shape, PoseStack poseStack, SubmitNodeCollector collector, int light) {
        // With a shader pack the level is drawn once more as the sun sees it. Holes cast no shadows.
        if (showsOutside(shape.mode()) && ShaderPack.drawsShadows()) {
            return;
        }
        OutsideAfter.Drawing drawing = (pose, consumer) -> shape.draw(new PoseVertices(pose, consumer, light));
        collector.submitCustomGeometry(poseStack, renderType(shape.mode()), drawing::draw);
        if (showsOutside(shape.mode())) {
            OutsideAfter.hold(poseStack, drawing);
        }
    }

    private static RenderType renderType(WorldShape.Mode mode) {
        return switch (mode) {
            case GLOWING_QUADS -> RenderTypes.lightning();
            case LINES -> RenderTypes.lines();
            case BLOCKS -> RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);
            case MODELS -> RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS);
            case FLAT, HOLES -> Outside.type(mode == WorldShape.Mode.HOLES);
        };
    }
    *///?} else {
    /** Draws a shape that brings its own light. */
    public static void draw(WorldShape shape, PoseStack poseStack, MultiBufferSource buffers) {
        draw(shape, poseStack, buffers, FULL_LIGHT);
    }

    private static void draw(WorldShape shape, PoseStack poseStack, MultiBufferSource buffers, int light) {
        // With a shader pack the level is drawn once more as the sun sees it. Holes cast no shadows.
        if (showsOutside(shape.mode()) && ShaderPack.drawsShadows()) {
            return;
        }
        OutsideAfter.Drawing drawing = (pose, consumer) -> shape.draw(new PoseVertices(pose, consumer, light));
        drawing.draw(poseStack.last(), buffers.getBuffer(renderType(shape.mode())));
        if (showsOutside(shape.mode())) {
            OutsideAfter.hold(poseStack, drawing);
        }
    }

    private static RenderType renderType(WorldShape.Mode mode) {
        return switch (mode) {
            case GLOWING_QUADS -> RenderType.lightning();
            case LINES -> RenderType.lines();
            case BLOCKS -> RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS);
            case MODELS -> RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
            case FLAT, HOLES -> Outside.type(mode == WorldShape.Mode.HOLES);
        };
    }

    //?}

    private static boolean showsOutside(WorldShape.Mode mode) {
        return mode == WorldShape.Mode.FLAT || mode == WorldShape.Mode.HOLES;
    }

    /** @param light the light where the shape is */
    private record PoseVertices(PoseStack.Pose pose, VertexConsumer consumer, int light) implements WorldShape.Vertices {
        @Override
        public void quad(float x, float y, float z, int red, int green, int blue, int alpha) {
            //? if forge {
            consumer.vertex(pose.pose(), x, y, z).color(red, green, blue, alpha).endVertex();
            //?} else {
            /*consumer.addVertex(pose.pose(), x, y, z).setColor(red, green, blue, alpha);
            *///?}
        }

        @Override
        public void line(float x, float y, float z, float dx, float dy, float dz, int red, int green, int blue) {
            //? if forge {
            consumer.vertex(pose.pose(), x, y, z).color(red, green, blue, 255).normal(pose.normal(), dx, dy, dz).endVertex();
            //?}
            //? if neoforge && <26.1 {
            /*consumer.addVertex(pose.pose(), x, y, z).setColor(red, green, blue, 255).setNormal(pose, dx, dy, dz);
            *///?}
            //? if >=26.1 {
            /*consumer.addVertex(pose.pose(), x, y, z).setColor(red, green, blue, 255).setNormal(pose, dx, dy, dz)
                .setLineWidth(Minecraft.getInstance().getWindow().getAppropriateLineWidth());
            *///?}
        }

        @Override
        public void block(float x, float y, float z, float u, float v, float nx, float ny, float nz, int color, WorldShape.Light falling) {
            int overlay = OverlayTexture.pack(0F, falling == WorldShape.Light.STRUCK);
            int bright = falling == WorldShape.Light.AROUND ? light : FULL_LIGHT;
            //? if forge {
            consumer.vertex(pose.pose(), x, y, z).color(0xFF000000 | color).uv(u, v).overlayCoords(overlay).uv2(bright)
                .normal(pose.normal(), nx, ny, nz).endVertex();
            //?} else {
            /*consumer.addVertex(pose.pose(), x, y, z).setColor(0xFF000000 | color).setUv(u, v).setOverlay(overlay).setLight(bright)
                .setNormal(pose, nx, ny, nz);
            *///?}
        }
    }

    /** Renders an entity as its shapes, enlarged by {@code scale}; {@code farReaching} ones are drawn wherever the entity is. */
    //? if <26.1 {
    static final class ShapeEntityRenderer<E extends Entity> extends EntityRenderer<E> {
        private final EntityShape.Several<E> shapes;
        private final float scale;
        private final boolean farReaching;

        ShapeEntityRenderer(EntityRendererProvider.Context context, EntityShape.Several<E> shapes, float scale, boolean farReaching) {
            super(context);
            this.shapes = shapes;
            this.scale = scale;
            this.farReaching = farReaching;
        }

        @Override
        public boolean shouldRender(E entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
            // Other mods look here too before they leave out what stands behind a wall.
            entity.noCulling |= farReaching;
            return farReaching || super.shouldRender(entity, frustum, cameraX, cameraY, cameraZ);
        }

        @Override
        public void render(E entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            poseStack.pushPose();
            poseStack.scale(scale, scale, scale);
            shapes.at(entity, partialTick).forEach(part -> draw(part, poseStack, buffers, light));
            poseStack.popPose();
            super.render(entity, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(E entity) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }
    //?} else {
    /*/^* What the entity looks like in the frame. ^/
    private static final class ShapeState extends EntityRenderState {
        private List<WorldShape> shapes;
    }

    static final class ShapeEntityRenderer<E extends Entity> extends EntityRenderer<E, ShapeState> {
        private final EntityShape.Several<E> shapes;
        private final float scale;
        private final boolean farReaching;

        ShapeEntityRenderer(EntityRendererProvider.Context context, EntityShape.Several<E> shapes, float scale, boolean farReaching) {
            super(context);
            this.shapes = shapes;
            this.scale = scale;
            this.farReaching = farReaching;
        }

        //? if >=26.4 {
        /^@Override
        public boolean shouldRender(E entity, Frustum frustum, double cameraX, double cameraY, double cameraZ, float partialTick) {
            return farReaching || super.shouldRender(entity, frustum, cameraX, cameraY, cameraZ, partialTick);
        }
        ^///?} else {
        @Override
        public boolean shouldRender(E entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
            return farReaching || super.shouldRender(entity, frustum, cameraX, cameraY, cameraZ);
        }
        //?}

        /^* Other mods ask this too before they leave out what stands behind a wall. ^/
        @Override
        protected boolean affectedByCulling(E entity) {
            return !farReaching && super.affectedByCulling(entity);
        }

        @Override
        public ShapeState createRenderState() {
            return new ShapeState();
        }

        @Override
        public void extractRenderState(E entity, ShapeState state, float partialTick) {
            super.extractRenderState(entity, state, partialTick);
            state.shapes = shapes.at(entity, partialTick);
        }

        @Override
        public void submit(ShapeState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
            poseStack.pushPose();
            poseStack.scale(scale, scale, scale);
            state.shapes.forEach(part -> draw(part, poseStack, collector, state.lightCoords));
            poseStack.popPose();
            super.submit(state, poseStack, collector, camera);
        }
    }
    *///?}
}
