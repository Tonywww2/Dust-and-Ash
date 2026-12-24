package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.content.equipment.weapon.LightningArcEntity;
import com.tonywww.dustandash.content.equipment.weapon.LordOfBlood;
import com.tonywww.dustandash.content.equipment.weapon.WhiteLightning;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.equipment.PlatformGeoSword;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.Set;

/** The animated weapons: what they show and that they still do what they did. */
final class GeoSwordTests {
    /** Longer than any flash of lightning can be seen. */
    private static final int AFTER_THE_FLASHES = 20;

    private GeoSwordTests() {
    }

    static void register() {
        PlatformGameTests.register("equipment/animations", 20, GeoSwordTests::animations);
        PlatformGameTests.register("equipment/loops", 20, GeoSwordTests::loops);
        PlatformGameTests.register("equipment/white_lightning_shot", 60, context -> whiteLightningShot(context, false));
        PlatformGameTests.register("equipment/white_lightning_powerful_shot", 60, context -> whiteLightningShot(context, true));
        PlatformGameTests.register("equipment/white_lightning_release", 60, GeoSwordTests::whiteLightningRelease);
        PlatformGameTests.register("equipment/lord_of_blood_swing", 20, GeoSwordTests::lordOfBloodSwing);
    }

    /** A name without an animation is ignored in silence, or the weapon stays as it was. What one player does must not move the weapon of another. */
    private static void animations(GameTestContext context) {
        context.checkEqual(3, PlatformGeoSword.all().size(), "Animated weapons");
        for (PlatformGeoSword sword : PlatformGeoSword.all()) {
            Set<String> animations = context.animations(sword.model());
            for (String action : sword.actions()) {
                has(context, animations, sword, action);
            }
            context.check(context.animatesApart(sword), "Two stacks share the animations of " + sword.model());
        }
    }

    /** Each state has its own loop, and the weapon does not dip in the hand when only its state changes. */
    private static void loops(GameTestContext context) {
        PlatformGeoSword whiteLightning = (PlatformGeoSword) EquipmentItems.WHITE_LIGHTNING.get();
        Set<String> animations = context.animations(whiteLightning.model());
        ItemStack stack = new ItemStack(whiteLightning);
        context.checkEqual("idle", loop(context, animations, whiteLightning, stack), "Loop without charges");
        WhiteLightning.setCharges(stack, 1);
        context.checkEqual("loaded", loop(context, animations, whiteLightning, stack), "Loop with a charge");
        WhiteLightning.setAdvCharges(stack, 1);
        context.checkEqual("released", loop(context, animations, whiteLightning, stack), "Loop with an advanced charge");
        ItemStack before = new ItemStack(whiteLightning);
        context.check(!whiteLightning.shouldCauseReequipAnimation(before, stack, false), "A charge makes the weapon dip");
        context.check(whiteLightning.shouldCauseReequipAnimation(before, stack, true), "Another slot does not make the weapon dip");
        context.check(whiteLightning.shouldCauseReequipAnimation(before, ItemStack.EMPTY, false), "Another item does not make the weapon dip");

        PlatformGeoSword lordOfBlood = (PlatformGeoSword) EquipmentItems.LORD_OF_BLOOD.get();
        animations = context.animations(lordOfBlood.model());
        stack = new ItemStack(lordOfBlood);
        context.checkEqual("idle", loop(context, animations, lordOfBlood, stack), "Loop without charges");
        for (int charges = 1; charges <= 3; charges++) {
            LordOfBlood.setCharges(stack, charges);
            context.checkEqual("charge_" + charges, loop(context, animations, lordOfBlood, stack), "Loop with charges");
        }
        LordOfBlood.setCharges(stack, 9);
        loop(context, animations, lordOfBlood, stack);

        PlatformGeoSword gale = (PlatformGeoSword) EquipmentItems.GALE_OTAIJUTSU.get();
        loop(context, context.animations(gale.model()), gale, new ItemStack(gale));
    }

    private static String loop(GameTestContext context, Set<String> animations, PlatformGeoSword sword, ItemStack stack) {
        String loop = sword.loop(stack);
        has(context, animations, sword, loop);
        return loop;
    }

    private static void has(GameTestContext context, Set<String> animations, PlatformGeoSword sword, String name) {
        String animation = "animation." + sword.model() + "." + name;
        context.check(animations.contains(animation), "No " + animation);
    }

    /** A shot costs one charge of its kind, hits, and its light is gone soon after. */
    private static void whiteLightningShot(GameTestContext context, boolean powerful) {
        LivingEntity target = context.target();
        ItemStack stack = new ItemStack(EquipmentItems.WHITE_LIGHTNING.get());
        WhiteLightning.setCharges(stack, 3);
        WhiteLightning.setAdvCharges(stack, powerful ? 2 : 0);
        ServerPlayer player = playerBefore(context, target, stack);
        stack.use(context.level(), player, InteractionHand.MAIN_HAND);
        clearHand(player);
        context.checkEqual(powerful ? 3 : 2, WhiteLightning.getCharges(stack), "Charges");
        context.checkEqual(powerful ? 1 : 0, WhiteLightning.getAdvCharges(stack), "Advanced charges");
        AABB area = target.getBoundingBox().inflate(4);
        context.later(2, () -> {
            DamageSource source = target.getLastDamageSource();
            // The Lord Of Blood of the test next door also reaches this far.
            context.check(source != null && source.getEntity() == player && !source.is(DamageTypes.THORNS), "The shot did not hit: " + source);
            context.check(arcs(context, area) > 0, "The shot cannot be seen");
            context.later(AFTER_THE_FLASHES, () -> context.checkEqual(0, arcs(context, area), "Flashes that stay"));
        });
    }

    /** Charges become advanced charges; without enough of them nothing changes. */
    private static void whiteLightningRelease(GameTestContext context) {
        LivingEntity target = context.target();
        int cost = ImbaRules.whiteLightningConversionCost();
        ItemStack stack = new ItemStack(EquipmentItems.WHITE_LIGHTNING.get());
        WhiteLightning.setCharges(stack, cost - 1);
        ServerPlayer player = playerBefore(context, target, stack);
        AABB area = target.getBoundingBox().inflate(4);
        player.setShiftKeyDown(true);
        stack.use(context.level(), player, InteractionHand.MAIN_HAND);
        context.checkEqual(cost - 1, WhiteLightning.getCharges(stack), "Charges without a release");
        context.checkEqual(0, WhiteLightning.getAdvCharges(stack), "Advanced charges without a release");
        context.checkEqual(0, arcs(context, area), "Flashes without a release");

        WhiteLightning.setCharges(stack, cost);
        stack.use(context.level(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        clearHand(player);
        context.checkEqual(0, WhiteLightning.getCharges(stack), "Charges after the release");
        context.checkEqual(ImbaRules.whiteLightningConversionGain(), WhiteLightning.getAdvCharges(stack), "Advanced charges after the release");
        context.check(arcs(context, area) > 0, "The release cannot be seen");
        context.checkEqual(target.getMaxHealth(), target.getHealth(), "Health of someone next to the release");
        context.later(AFTER_THE_FLASHES, () -> context.checkEqual(0, arcs(context, area), "Flashes that stay"));
    }

    /** A full circle gains a charge and hurts who stands around; with three charges it does not start. */
    private static void lordOfBloodSwing(GameTestContext context) {
        LivingEntity target = context.target();
        ItemStack stack = new ItemStack(EquipmentItems.LORD_OF_BLOOD.get());
        ServerPlayer player = playerBefore(context, target, stack);
        stack.use(context.level(), player, InteractionHand.MAIN_HAND);
        context.check(player.isUsingItem(), "The circle does not start");
        stack.finishUsingItem(context.level(), player);
        player.stopUsingItem();
        context.check(LordOfBlood.getCharges(stack) > 0, "No charge");
        context.check(target.getHealth() < target.getMaxHealth(), "Nobody was hurt");
        LordOfBlood.setCharges(stack, 3);
        stack.use(context.level(), player, InteractionHand.MAIN_HAND);
        context.check(!player.isUsingItem(), "The circle starts with full charges");
        clearHand(player);
    }

    /** A player who holds {@code stack} three blocks away from the target and looks at it. */
    private static ServerPlayer playerBefore(GameTestContext context, LivingEntity target, ItemStack stack) {
        ServerPlayer player = context.fakePlayer();
        player.setPos(target.getX(), target.getY(), target.getZ() - 3);
        player.setYRot(0);
        player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static void clearHand(ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static int arcs(GameTestContext context, AABB area) {
        return context.level().getEntitiesOfClass(LightningArcEntity.class, area).size();
    }
}
