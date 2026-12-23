package com.tonywww.dustandash.platform.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
//? if >=26.1 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
//?}
//? if forge {
import net.minecraft.resources.ResourceLocation;
//?}
//? if neoforge && <26.1 {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/** Draws a {@link WorldShape}, for entities and for worn items. */
public final class ShapeRendering {
    private ShapeRendering() {
    }

    //? if >=26.1 {
    /*public static void draw(WorldShape shape, PoseStack poseStack, SubmitNodeCollector collector) {
        collector.submitCustomGeometry(poseStack,
            shape.mode() == WorldShape.Mode.LINES ? RenderTypes.lines() : RenderTypes.lightning(),
            (pose, consumer) -> shape.draw(new PoseVertices(pose, consumer)));
    }
    *///?} else {
    public static void draw(WorldShape shape, PoseStack poseStack, MultiBufferSource buffers) {
        VertexConsumer consumer = buffers.getBuffer(shape.mode() == WorldShape.Mode.LINES ? RenderType.lines() : RenderType.lightning());
        shape.draw(new PoseVertices(poseStack.last(), consumer));
    }
    //?}

    private record PoseVertices(PoseStack.Pose pose, VertexConsumer consumer) implements WorldShape.Vertices {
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
    }

    /** Renders every entity of a type as the same shape, enlarged by {@code scale}. */
    //? if <26.1 {
    static final class ShapeEntityRenderer<E extends Entity> extends EntityRenderer<E> {
        private final WorldShape shape;
        private final float scale;

        ShapeEntityRenderer(EntityRendererProvider.Context context, WorldShape shape, float scale) {
            super(context);
            this.shape = shape;
            this.scale = scale;
        }

        @Override
        public void render(E entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            poseStack.pushPose();
            poseStack.scale(scale, scale, scale);
            draw(shape, poseStack, buffers);
            poseStack.popPose();
            super.render(entity, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(E entity) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }
    //?} else {
    /*static final class ShapeEntityRenderer<E extends Entity> extends EntityRenderer<E, EntityRenderState> {
        private final WorldShape shape;
        private final float scale;

        ShapeEntityRenderer(EntityRendererProvider.Context context, WorldShape shape, float scale) {
            super(context);
            this.shape = shape;
            this.scale = scale;
        }

        @Override
        public EntityRenderState createRenderState() {
            return new EntityRenderState();
        }

        @Override
        public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
            poseStack.pushPose();
            poseStack.scale(scale, scale, scale);
            draw(shape, poseStack, collector);
            poseStack.popPose();
            super.submit(state, poseStack, collector, camera);
        }
    }
    *///?}
}
