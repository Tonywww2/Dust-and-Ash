package com.tonywww.dustandash.platform.client;

import com.tonywww.dustandash.platform.PlatformIdentifier;

//? if <26.1 {
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.UncheckedIOException;
//?}
//? if forge {
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
*///?}
//? if neoforge && <26.1 {
/*import net.neoforged.neoforge.client.event.RegisterShadersEvent;
*///?}
//? if >=26.1 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Matrix3x2f;
*///?}
//? if >=26.1 && <26.4 {
/*import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
*///?}
//? if >=26.4 {
/*import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.jetbrains.annotations.Nullable;
*///?}

/**
 * The place beyond the world: it is seen through plain colours where they are black, and on screens through holes. The shaders in
 * {@code shaders/include/outside.glsl} draw it.
 */
public final class Outside {
    private Outside() {
    }

    //? if <26.1 {
    private static ShaderInstance shader;
    private static ShaderInstance hole;
    private static ShaderInstance icon;

    static void bind(IEventBus modBus) {
        modBus.addListener((RegisterShadersEvent event) -> {
            try {
                event.registerShader(load(event, "outside", DefaultVertexFormat.POSITION_COLOR), loaded -> shader = loaded);
                event.registerShader(load(event, "outside_hole", DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> hole = loaded);
                event.registerShader(load(event, "outside_icon", DefaultVertexFormat.NEW_ENTITY), loaded -> icon = loaded);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private static ShaderInstance load(RegisterShadersEvent event, String name, VertexFormat format) throws IOException {
        //? if forge {
        // In 1.20.1 a shader blends as its file says, and not as its type does. The file cannot say it: 1.21.1 has the same one, and there
        // it would keep the game from blending what comes next.
        return new ShaderInstance(event.getResourceProvider(), PlatformIdentifier.id(name), format) {
            @Override
            public void apply() {
                super.apply();
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
            }
        };
        //?} else {
        /*return new ShaderInstance(event.getResourceProvider(), PlatformIdentifier.id(name), format);
        *///?}
    }

    /** @param solid whether it hides what is behind it, and is never see-through */
    static RenderType type(boolean solid) {
        if (ShaderPack.locks()) {
            return solid ? Types.PLAIN_SOLID : Types.PLAIN;
        }
        return solid ? Types.SOLID : Types.SHEER;
    }

    /** For the holes of an item. They come in the format in which all items are drawn. */
    static RenderType icon() {
        return ShaderPack.locks() ? RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS) : Types.ICON;
    }

    /** What is seen through the black, and nothing else, for what is already drawn. */
    static RenderType over() {
        return Types.OVER;
    }

    /** A quad of a screen for the shader of the holes, whose (0, 0) is at (u, v) in it. */
    public static void hole(GuiGraphics graphics, int x, int y, int u, int v, int width, int height, int code) {
        graphics.flush();
        VertexConsumer vertices = graphics.bufferSource().getBuffer(Types.HOLE);
        Matrix4f pose = graphics.pose().last().pose();
        vertex(vertices, pose, x, y, -u, -v, code);
        vertex(vertices, pose, x, y + height, -u, height - v, code);
        vertex(vertices, pose, x + width, y + height, width - u, height - v, code);
        vertex(vertices, pose, x + width, y, width - u, -v, code);
        graphics.flush();
    }

    private static void vertex(VertexConsumer vertices, Matrix4f pose, int x, int y, int u, int v, int code) {
        //? if forge {
        vertices.vertex(pose, x, y, 0).uv(u, v).color(code).endVertex();
        //?} else {
        /*vertices.addVertex(pose, x, y, 0).setUv(u, v).setColor(code);
        *///?}
    }

    private static final class Types extends RenderStateShard {
        private static final ShaderStateShard SHADER = new ShaderStateShard(() -> withEye(shader, 0F));
        private static final RenderType SOLID = type("outside_solid", SHADER, true);
        private static final RenderType SHEER = type("outside_sheer", SHADER, false);
        // While a shader pack draws the level, nothing at all is drawn by other shaders. See OutsideAfter.
        private static final RenderType PLAIN_SOLID = type("plain_solid", POSITION_COLOR_SHADER, true);
        private static final RenderType PLAIN = type("plain_sheer", POSITION_COLOR_SHADER, false);
        private static final RenderType ICON = RenderType.create("dustandash:outside_icon", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false,
            false, RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(() -> withEye(icon, 0F))).setCullState(NO_CULL).createCompositeState(false));
        private static final RenderType OVER = RenderType.create("dustandash:outside_over", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536,
            false, false, RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(() -> withEye(shader, 1F))).setCullState(NO_CULL)
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setLayeringState(POLYGON_OFFSET_LAYERING)
                .createCompositeState(false));
        private static final RenderType HOLE = RenderType.create("dustandash:outside_hole", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 256, false, false, RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(() -> hole))
                .setDepthTestState(NO_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Types() {
            super("", () -> { }, () -> { });
        }

        private static ShaderInstance withEye(ShaderInstance shader, float over) {
            Vec3 eye = PlatformView.eye();
            shader.safeGetUniform("Eye").set(near(eye.x), near(eye.y), near(eye.z));
            shader.safeGetUniform("Over").set(over);
            return shader;
        }

        /** Far away from the middle of the world a float would be too coarse. */
        private static float near(double place) {
            return (float) Mth.positiveModulo(place, 4096);
        }

        private static RenderType type(String name, ShaderStateShard shader, boolean solid) {
            RenderType.CompositeState.CompositeStateBuilder state = RenderType.CompositeState.builder().setShaderState(shader).setCullState(NO_CULL);
            if (!solid) {
                state.setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE);
            }
            return RenderType.create("dustandash:" + name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, !solid,
                state.createCompositeState(false));
        }
    }
    //?} else {
    /*/^* @param solid whether it hides what is behind it, and is never see-through ^/
    static RenderType type(boolean solid) {
        return solid ? SOLID_TYPE : SHEER_TYPE;
    }

    /^* What is seen through the black, and nothing else, for what is already drawn. ^/
    static RenderType over() {
        return OVER_TYPE;
    }

    /^* A quad of a screen for the shader of the holes, whose (0, 0) is at (u, v) in it. ^/
    public static void hole(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height, int code) {
        graphics.submitGuiElementRenderState(new BlitRenderState(HOLE, TextureSetup.noTexture(), new Matrix3x2f(graphics.pose()),
            x, y, x + width, y + height, -u, width - u, -v, height - v, code, graphics.peekScissorStack()));
    }
    *///?}

    //? if >=26.1 && <26.4 {
    /*private static final RenderPipeline SHEER = pipeline("sheer").build();
    private static final RenderPipeline SOLID = pipeline("solid").withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(DepthStencilState.DEFAULT).build();
    /^* Many shader packs shift each frame by a part of a pixel. So it is drawn a little nearer than it was. ^/
    private static final RenderPipeline OVER = pipeline("over").withShaderDefine("OVER")
        .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false, -1F, -10F)).build();
    private static final RenderType OVER_TYPE = RenderType.create("dustandash:outside_over", RenderSetup.builder(OVER).createRenderSetup());
    private static final RenderType SHEER_TYPE = RenderType.create("dustandash:outside_sheer", RenderSetup.builder(SHEER).sortOnUpload().createRenderSetup());
    private static final RenderType SOLID_TYPE = RenderType.create("dustandash:outside_solid", RenderSetup.builder(SOLID).createRenderSetup());

    private static final RenderPipeline HOLE = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
        .withLocation(PlatformIdentifier.id("pipeline/outside_hole")).withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
        .withVertexShader(PlatformIdentifier.id("core/outside_hole_26_1")).withFragmentShader(PlatformIdentifier.id("core/outside_hole_26_1")).build();

    private static RenderPipeline.Builder pipeline(String name) {
        return RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(PlatformIdentifier.id("pipeline/outside_" + name))
            .withVertexShader(PlatformIdentifier.id("core/outside_26_1")).withFragmentShader(PlatformIdentifier.id("core/outside_26_1")).withCull(false);
    }

    static void bind(IEventBus modBus) {
        modBus.addListener((RegisterRenderPipelinesEvent event) -> {
            event.registerPipeline(SHEER);
            event.registerPipeline(SOLID);
            event.registerPipeline(OVER);
            event.registerPipeline(HOLE);
            ShaderPack.draws(SHEER);
            ShaderPack.draws(SOLID);
        });
    }
    *///?}

    //? if >=26.4 {
    /*private static final RenderPipeline SOLID = pipeline().withLocation(PlatformIdentifier.id("pipeline/outside_solid"))
        .withColorTargetState(ColorTargetState.DEFAULT).withDepthStencilState(DepthStencilState.DEFAULT).build();
    /^* Many shader packs shift each frame by a part of a pixel. So it is drawn a little nearer than it was. ^/
    private static final RenderPipeline OVER = pipeline().withLocation(PlatformIdentifier.id("pipeline/outside_over")).withShaderDefine("OVER")
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false, 1F, 10F)).build();
    private static final RenderType OVER_TYPE = RenderType.create("dustandash:outside_over", RenderSetup.nonOitBuilder(OVER).createRenderSetup());
    private static final RenderType SHEER_TYPE = RenderType.create("dustandash:outside_sheer",
        RenderSetup.builder(Outside::sheer).sortOnUpload().createRenderSetup());
    private static final RenderType SOLID_TYPE = RenderType.create("dustandash:outside_solid", RenderSetup.nonOitBuilder(SOLID).createRenderSetup());

    private static final RenderPipeline HOLE_PIPELINE = pipeline("core/outside_hole_26_4", DefaultVertexFormat.POSITION_TEX_COLOR)
        .withLocation(PlatformIdentifier.id("pipeline/outside_hole")).withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build();
    private static final GuiPipeline HOLE = GuiPipeline.of(() -> HOLE_PIPELINE);

    private static RenderPipeline.Builder pipeline() {
        return pipeline("core/outside_26_4", DefaultVertexFormat.POSITION_COLOR).withCull(false);
    }

    private static RenderPipeline.Builder pipeline(String shader, VertexFormat format) {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET).withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withVertexBinding(0, format).withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withVertexShader(PlatformIdentifier.id(shader)).withFragmentShader(PlatformIdentifier.id(shader));
    }

    /^* As the game's own debugQuads: with improved transparency it is drawn in several stages. ^/
    private static RenderPipeline sheer(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, PlatformIdentifier.id("outside_sheer"), at -> RenderPipelines.finishDynamicPipeline(pipeline(),
            PlatformIdentifier.id("outside_sheer"), true, at, builder -> builder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))));
    }

    static void bind(IEventBus modBus) {
        modBus.addListener((RegisterRenderPipelinesEvent event) -> {
            event.registerDynamicPipelines((registrar, context) -> registrar.registerOit(Outside::sheer));
            event.registerStaticPipeline(SOLID, RenderPassLayouts.COLOR_DEPTH);
            event.registerStaticPipeline(OVER, RenderPassLayouts.COLOR_DEPTH);
            event.registerStaticPipeline(HOLE_PIPELINE, RenderPassLayouts.COLOR_ONLY);
            ShaderPack.draws(SOLID);
            ShaderPack.draws(sheer(null));
        });
    }
    *///?}
}
