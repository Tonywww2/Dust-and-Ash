package com.tonywww.dustandash.platform.client.mixin;

import com.tonywww.dustandash.platform.client.OutsideAfter;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Where drawing the level begins and ends. The events do not say so: other mods post the one for the camera again in the middle of it, and the
 * one for the end comes after mods that make frames of their own have copied the picture. The low priority puts this before those.
 */
@Mixin(value = GameRenderer.class, priority = 500)
abstract class GameRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void dustandash$levelBegins(CallbackInfo info) {
        OutsideAfter.levelBegins();
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        //? if forge {
        target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V"))
        //?}
        //? if neoforge && <26.4
        /*target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel"))*/
        //? if >=26.4
        /*target = "Lnet/minecraft/client/renderer/LevelRenderer;render"))*/
    private void dustandash$levelIsDone(CallbackInfo info) {
        OutsideAfter.levelIsDone();
    }
}
