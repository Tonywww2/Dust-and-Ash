package com.tonywww.dustandash.platform.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
//? if forge {
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
*///?}
//? if <26.1 {
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.renderer.RenderType;
//?}
//? if >=26.1 {
/*import com.mojang.blaze3d.ProjectionType;
import net.minecraft.client.renderer.rendertype.RenderType;
*///?}
//? if neoforge && <26.4 {
/*import com.mojang.blaze3d.vertex.MeshData;
*///?}
//? if >=26.1 && <26.4 {
/*import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
*///?}
//? if >=26.4 {
/*import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
*///?}

/**
 * The outside with a shader pack. While the level is drawn only shaders of the pack may draw, and to them it is plain black. What is
 * seen through the black is drawn here, once the pack is done with the whole picture.
 */
final class OutsideAfter {
    private static final List<Held> HELD = new ArrayList<>();

    private OutsideAfter() {
    }

    /** Emits quads with a place and a colour. It is asked twice in a frame. */
    interface Drawing {
        void draw(PoseStack.Pose pose, VertexConsumer consumer);
    }

    /** @param projection the hand of the player has one of its own */
    //? if >=26.1 {
    /*private record Held(PoseStack poseStack, GpuBufferSlice projection, Drawing drawing) {
    }
    *///?} else {
    private record Held(PoseStack poseStack, Matrix4f projection, Drawing drawing) {
    }
    //?}

    static void bind(IEventBus gameBus) {
        gameBus.addListener((ViewportEvent.ComputeCameraAngles event) -> {
            HELD.clear();
            ShaderPack.level(true);
        });
        //? if >=26.1 {
        /*gameBus.addListener((RenderLevelStageEvent.AfterLevel event) -> levelIsDone());
        *///?} else {
        gameBus.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                levelIsDone();
            }
        });
        //?}
    }

    /** To be called for everything black that is drawn in the type {@link Outside#type}. Without a shader pack it does nothing. */
    static void hold(PoseStack poseStack, Drawing drawing) {
        if (ShaderPack.locks() && !ShaderPack.drawsShadows()) {
            // The shader takes places as directions in the world, but the hand of the player comes turned along with the view.
            PoseStack held = new PoseStack();
            held.last().pose().set(view().invert().mul(modelView()).mul(poseStack.last().pose()));
            HELD.add(new Held(held, projection(), drawing));
        }
    }

    private static void levelIsDone() {
        ShaderPack.level(false);
        for (int from = 0, to; from < HELD.size(); from = to) {
            to = from + 1;
            while (to < HELD.size() && HELD.get(to).projection.equals(HELD.get(from).projection)) {
                to++;
            }
            draw(HELD.subList(from, to), HELD.get(from).projection);
        }
        HELD.clear();
    }

    private static Matrix4f modelView() {
        //? if >=26.4 {
        /*return RenderSystem.getModelViewMatrixCopy();
        *///?} else {
        return RenderSystem.getModelViewMatrix();
        //?}
    }

    /** What the game itself turns the level by. Only 1.20.1 has already done so with all the vertices. */
    private static Matrix4f view() {
        //? if forge {
        return new Matrix4f();
        //?} else {
        /*return new Matrix4f().rotation(PlatformView.turn().conjugate(new Quaternionf()));
        *///?}
    }

    //? if <26.1 {
    private static Matrix4f projection() {
        return new Matrix4f(RenderSystem.getProjectionMatrix());
    }

    private static void draw(List<Held> all, Matrix4f projection) {
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projection, RenderSystem.getVertexSorting());
        //? if forge {
        PoseStack view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.last().pose().set(view());
        RenderSystem.applyModelViewMatrix();
        draw(all, Outside.over());
        view.popPose();
        //?} else {
        /*RenderSystem.getModelViewStack().pushMatrix().set(view());
        RenderSystem.applyModelViewMatrix();
        draw(all, Outside.over());
        RenderSystem.getModelViewStack().popMatrix();
        *///?}
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }
    //?} else {
    /*private static GpuBufferSlice projection() {
        return RenderSystem.getProjectionMatrixBuffer();
    }

    private static void draw(List<Held> all, GpuBufferSlice projection) {
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projection, ProjectionType.PERSPECTIVE);
        RenderSystem.getModelViewStack().pushMatrix().set(view());
        draw(all, Outside.over());
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.restoreProjectionMatrix();
    }
    *///?}

    private static void draw(List<Held> all, RenderType type) {
        //? if forge {
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(type.mode(), type.format());
        all.forEach(held -> held.drawing.draw(held.poseStack.last(), builder));
        type.end(builder, RenderSystem.getVertexSorting());
        //?}
        //? if neoforge && <26.4 {
        /*BufferBuilder builder = Tesselator.getInstance().begin(type.mode(), type.format());
        all.forEach(held -> held.drawing.draw(held.poseStack.last(), builder));
        MeshData mesh = builder.build();
        if (mesh != null) {
            type.draw(mesh);
        }
        *///?}
        //? if >=26.4 {
        /*SubmitNodeStorage nodes = new SubmitNodeStorage();
        all.forEach(held -> nodes.submitCustomGeometry(held.poseStack, type, held.drawing::draw));
        RenderTarget screen = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        try (FeatureRenderDispatcher.PreparedFrame frame = Minecraft.getInstance().gameRenderer.featureRenderDispatcher().prepareFrame(nodes);
                RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Outside", RenderPassLayouts.COLOR_DEPTH,
                    screen.getColorTextureView(), screen.getDepthTextureView())) {
            RenderSystem.bindDefaultUniforms(pass);
            FeatureRenderDispatcher.renderAllFeatures(pass, frame);
        }
        *///?}
    }
}
