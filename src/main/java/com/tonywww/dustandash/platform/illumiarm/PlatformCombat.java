package com.tonywww.dustandash.platform.illumiarm;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;
//? if forge {
import net.minecraftforge.common.ForgeMod;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
//?}
//? if >=26.4 {
/*import net.minecraft.world.item.component.SwingAnimation;
*///?}

/** What marks and blows do to entities, where the versions differ. */
public final class PlatformCombat {
    private PlatformCombat() {
    }

    /** Everyone sees the arm move, also the player whose it is. */
    public static void swing(LivingEntity entity) {
        //? if >=26.4 {
        /*entity.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        *///?} else {
        entity.swing(InteractionHand.MAIN_HAND, true);
        //?}
    }

    /** {@code entity} has {@code part} of its armor for the reason {@code name}, until this is called again; 1 is all of it. It is not saved. */
    public static void armor(LivingEntity entity, String name, double part) {
        multiply(entity.getAttribute(Attributes.ARMOR), name, part);
    }

    /** The same for how hard {@code entity} falls. */
    public static void weight(LivingEntity entity, String name, double times) {
        //? if forge {
        multiply(entity.getAttribute(ForgeMod.ENTITY_GRAVITY.get()), name, times);
        //?} else {
        /*multiply(entity.getAttribute(Attributes.GRAVITY), name, times);
        *///?}
    }

    private static void multiply(@Nullable AttributeInstance attribute, String name, double part) {
        if (attribute == null) {
            return;
        }
        //? if forge {
        UUID id = UUID.nameUUIDFromBytes(PlatformIdentifier.id(name).toString().getBytes(StandardCharsets.UTF_8));
        AttributeModifier now = attribute.getModifier(id);
        if (now == null ? part == 1 : now.getAmount() == part - 1) {
            return;
        }
        attribute.removeModifier(id);
        if (part != 1) {
            attribute.addTransientModifier(new AttributeModifier(id, name, part - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        //?} else {
        /*AttributeModifier now = attribute.getModifier(PlatformIdentifier.id(name));
        if (now == null ? part == 1 : now.amount() == part - 1) {
            return;
        }
        attribute.removeModifier(PlatformIdentifier.id(name));
        if (part != 1) {
            attribute.addTransientModifier(new AttributeModifier(PlatformIdentifier.id(name), part - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        *///?}
    }
}
