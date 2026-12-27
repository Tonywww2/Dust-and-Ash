package com.tonywww.dustandash.platform.client;

import com.tonywww.dustandash.platform.item.UseStyle;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
//? if forge {
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
//?} else {
/*import com.tonywww.dustandash.platform.item.ItemHooks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
*///?}
import org.jetbrains.annotations.Nullable;

/** Holds items with {@link UseStyle#AIM} in both hands, the way a loaded crossbow is held. */
public final class AimPose {
    private AimPose() {
    }

    public static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            @Nullable
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity user, InteractionHand hand, ItemStack stack) {
                return isSwinging(user) ? null : HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
        };
    }

    private static boolean isSwinging(LivingEntity user) {
        //? if >=26.4 {
        /*return user.isSwinging();
        *///?} else {
        return user.swinging;
        //?}
    }

    //? if neoforge {
    /*/^* Called by the loader entrypoint. ^/
    public static void bind(IEventBus modBus) {
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(extensions(), BuiltInRegistries.ITEM.stream()
            .filter(item -> item instanceof ItemHooks hooks && hooks.useStyle() == UseStyle.AIM).toArray(Item[]::new)));
    }
    *///?}
}
