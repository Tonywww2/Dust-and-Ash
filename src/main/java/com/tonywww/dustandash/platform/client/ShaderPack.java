package com.tonywww.dustandash.platform.client;

import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;
//? if >=26.1 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
*///?}

/** What Iris, or Oculus and the like, does with a shader pack at the moment. Nothing, if none of them is there. */
final class ShaderPack {
    private static final String IRIS = "net.irisshaders.iris.api.v0.";
    private static final BooleanSupplier IN_USE = asks("isShaderPackInUse");
    private static final BooleanSupplier SHADOWS = asks("isRenderingShadowPass");
    private static boolean inLevel;

    private ShaderPack() {
    }

    private static BooleanSupplier asks(String question) {
        try {
            Class<?> type = Class.forName(IRIS + "IrisApi");
            Object api = type.getMethod("getInstance").invoke(null);
            Method answer = type.getMethod(question);
            return () -> {
                try {
                    return (boolean) answer.invoke(api);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            };
        } catch (ReflectiveOperationException notThere) {
            return () -> false;
        }
    }

    /** Called before anything of the level is drawn, and once all of it is on the screen. */
    static void level(boolean begins) {
        inLevel = begins;
    }

    static boolean inUse() {
        return IN_USE.getAsBoolean();
    }

    /** Whether nothing at all is drawn by a shader that the pack does not know. So it is in the level, but not on screens. */
    static boolean locks() {
        return inLevel && inUse();
    }

    /** Whether the level is drawn as the sun sees it, and not the player. */
    static boolean drawsShadows() {
        return SHADOWS.getAsBoolean();
    }
    //? if >=26.1 {

    /*/^* In the level packs draw this as plain colours, with a shader of their own. Otherwise they would not know what it is. ^/
    static void draws(RenderPipeline pipeline) {
        assign(pipeline, "assignPipeline", "IrisProgram", "BASIC");
        assign(pipeline, "assignPipelineShadow", "IrisShadowProgram", "SHADOW");
    }

    private static void assign(RenderPipeline pipeline, String how, String programs, String program) {
        try {
            Class<?> type = Class.forName(IRIS + "IrisApi");
            Class<?> known = Class.forName(IRIS + programs);
            type.getMethod(how, RenderPipeline.class, known).invoke(type.getMethod("getInstance").invoke(null), pipeline, known.getField(program).get(null));
        } catch (ReflectiveOperationException notThere) {
            // Then there are no packs.
        }
    }
    *///?}
}
