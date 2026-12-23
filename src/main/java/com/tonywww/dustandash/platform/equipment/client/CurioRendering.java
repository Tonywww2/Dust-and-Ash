package com.tonywww.dustandash.platform.equipment.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.dustandash.platform.client.ShapeRendering;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
//?} else {
/*import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Matrix4f;
*///?}

/** Shows curios on the back of their wearer. */
public final class CurioRendering {
    private CurioRendering() {
    }

    /**
     * Shows {@code shape} on whoever wears {@code item}, {@code behind} blocks behind and {@code below} blocks below the neck
     * and enlarged by {@code scale}. It leans forward with a sneaking wearer. Call during client setup.
     */
    public static void showOnBack(Item item, WorldShape shape, double below, double behind, float scale) {
        //? if <26.1 {
        CuriosRendererRegistry.register(item, () -> new BackShape(shape, below, behind, scale));
        //?} else {
        /*ICurioRenderer.register(item, () -> new BackShape(shape, below, behind, scale));
        *///?}
    }

    private record BackShape(WorldShape shape, double below, double behind, float scale) implements ICurioRenderer {
        //? if <26.1 {
        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(
                ItemStack stack, SlotContext context, PoseStack poseStack, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light,
                float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            poseStack.pushPose();
            ICurioRenderer.translateIfSneaking(poseStack, context.entity());
            ICurioRenderer.rotateIfSneaking(poseStack, context.entity());
            poseStack.translate(0D, below, behind);
            poseStack.scale(scale, scale, scale);
            ShapeRendering.draw(shape, poseStack, buffers);
            poseStack.popPose();
        }
        //?} else {
        /*@Override
        public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(
                ItemStack stack, SlotContext context, PoseStack poseStack, SubmitNodeCollector collector, int light, S state,
                RenderLayerParent<S, M> parent, EntityRendererProvider.Context provider, float yaw, float pitch) {
            poseStack.pushPose();
            if (context.entity().isCrouching()) {
                poseStack.translate(0F, 0.1875F, 0F);
                if (parent.getModel() instanceof HumanoidModel<?> model) {
                    poseStack.mulPose(new Matrix4f().rotationX(model.body.xRot));
                }
            }
            poseStack.translate(0D, below, behind);
            poseStack.scale(scale, scale, scale);
            ShapeRendering.draw(shape, poseStack, collector);
            poseStack.popPose();
        }
        *///?}
    }
}
