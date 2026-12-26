package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.content.equipment.weapon.WhiteLightning;
import com.tonywww.dustandash.core.text.client.TooltipApi;
import com.tonywww.dustandash.platform.OutsideWord;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

import static com.tonywww.dustandash.core.text.ExactValues.blocks;
import static com.tonywww.dustandash.core.text.ExactValues.bool;
import static com.tonywww.dustandash.core.text.ExactValues.effect;
import static com.tonywww.dustandash.core.text.ExactValues.literal;
import static com.tonywww.dustandash.core.text.ExactValues.number;
import static com.tonywww.dustandash.core.text.ExactValues.percent;
import static com.tonywww.dustandash.core.text.ExactValues.range;
import static com.tonywww.dustandash.core.text.ExactValues.seconds;

/** The explanations of tools, weapons, curios and utilities, with the numbers that apply on the connected server. */
final class EquipmentTooltips {
    private EquipmentTooltips() {
    }

    /** The numbers of an item, with or without {@link ImbaRules}' stronger ones. */
    @FunctionalInterface
    private interface Values {
        Object[] get(ItemStack stack, boolean imba);
    }

    static void register() {
        for (Supplier<Item> tool : List.of(EquipmentItems.FLINT_PICKAXE, EquipmentItems.ASH_STEEL_SHOVEL, EquipmentItems.ASH_STEEL_PICKAXE,
                EquipmentItems.ASH_STEEL_AXE, EquipmentItems.ASH_STEEL_HOE, EquipmentItems.TITANIUM_ALLOY_PICKAXE)) {
            TooltipApi.plain(tool.get(), "standard_tool", 1);
        }
        TooltipApi.plain(EquipmentItems.ASH_STEEL_SWORD.get(), "standard_weapon", 1);
        exact(EquipmentItems.SHARPEN_FLINT, "sharpen_flint", 2, lines(1), stack -> values(number(2), number(1)));
        exact(EquipmentItems.TITANIUM_ALLOY_SWORD, "titanium_alloy_sword", 2, lines(1, 2), stack -> values(seconds(100)));
        exact(EquipmentItems.TITANIUM_ALLOY_GREAT_SWORD, "titanium_alloy_great_sword", 2, lines(1, 2), stack -> values(seconds(100)));

        imba(EquipmentItems.GALE_OTAIJUTSU, "gale_otaijutsu", 3, lines(1, 2, 3), EquipmentTooltips::galeOtaijutsu);
        imba(EquipmentItems.SUNBURN_MEGA_SWORD, "sunburn_mega_sword", 3, lines(1, 2), EquipmentTooltips::sunburnMegaSword);
        imba(EquipmentItems.WHITE_LIGHTNING, "white_lightning", 4, lines(1, 2, 3, 4), EquipmentTooltips::whiteLightning);
        imba(EquipmentItems.LORD_OF_BLOOD, "lord_of_blood", 4, lines(1, 2, 3, 4), EquipmentTooltips::lordOfBlood);
        imba(EquipmentItems.ROTTEN_BLADE, "rotten_blade", 4, lines(1, 2, 3, 4), EquipmentTooltips::rottenBlade);

        imba(EquipmentItems.JUDGEMENT, "judgement", 2, lines(1, 2), EquipmentTooltips::judgement);
        imba(EquipmentItems.LIGHT_FORGED_HALO, "light_forged_halo", 4, lines(1, 2, 3, 4), EquipmentTooltips::lightForgedHalo);
        imba(EquipmentItems.DARK_FORGED_HALO, "dark_forged_halo", 5, lines(1, 2, 3, 4, 5), EquipmentTooltips::darkForgedHalo);
        imba(EquipmentItems.VOID_RING, "void_ring", 4, lines(1, 2, 3, 4), EquipmentTooltips::voidRing);

        exact(EquipmentItems.OUTSIDE_RIFT, "outside_rift", 5, lines(2, 3, 4), stack -> values(
            percent(EquipmentConfig.CURIOS.outsideRiftThreshold.get()), blocks(EquipmentConfig.CURIOS.outsideRiftRange.get()),
            percent(EquipmentConfig.CURIOS.outsideRiftSlowness.get()), seconds(EquipmentConfig.CURIOS.outsideRiftIntervalTicks.get()),
            percent(EquipmentConfig.CURIOS.outsideRiftDamageShare.get()), OutsideWord.get()));

        exact(EquipmentItems.NANO_MACHINE, "nano_machine", 4, lines(2, 3, 4), stack -> values(
            seconds(60), seconds(2400), seconds(12000), seconds(24000)));
        exact(EquipmentItems.ROCK_SOLID, "rock_solid", 2, lines(1, 2), stack -> values(
            effect(4, 100), effect(1, 120), effect(2, 80),
            seconds(EquipmentConfig.UTILITIES.rockSolidCooldown.get()), seconds(EquipmentConfig.UTILITIES.indestructibleCooldown.get())));
        exact(EquipmentItems.INDESTRUCTIBLE, "indestructible", 2, lines(1, 2), stack -> values(
            effect(6, 120), effect(4, 160), effect(1, 60),
            seconds(EquipmentConfig.UTILITIES.indestructibleCooldown.get()), seconds(EquipmentConfig.UTILITIES.rockSolidCooldown.get())));
    }

    private static void exact(Supplier<Item> item, String key, int detailLines, int[] exactLines, TooltipApi.Arguments arguments) {
        TooltipApi.exact(item.get(), key, detailLines, exactLines, arguments);
    }

    private static void imba(Supplier<Item> item, String key, int detailLines, int[] exactLines, Values values) {
        TooltipApi.exact(item.get(), key, detailLines, exactLines, stack -> values.get(stack, false), new TooltipApi.Alternative(
            ClientImbaMode::enabled, "tooltip.dustandash.system.imba_active", ".imba", stack -> values.get(stack, true)));
    }

    private static int[] lines(int... lines) {
        return lines;
    }

    private static Object[] values(Object... values) {
        return values;
    }

    private static Object[] galeOtaijutsu(ItemStack stack, boolean imba) {
        return values(
            number(ImbaRules.galeDamageMultiplier(imba)),
            seconds(90), seconds(300), seconds(100), seconds(ImbaRules.galeCooldownTicks(imba)));
    }

    private static Object[] sunburnMegaSword(ItemStack stack, boolean imba) {
        return values(
            seconds(ImbaRules.sunburnFireSeconds(imba) * 20),
            seconds(ImbaRules.sunburnFireResistanceTicks(imba)),
            imba ? number(ImbaRules.sunburnExplosionPower(true)) : blocks(ImbaRules.sunburnExplosionPower(false)),
            seconds(ImbaRules.sunburnCooldownTicks(imba)));
    }

    private static Object[] whiteLightning(ItemStack stack, boolean imba) {
        return values(
            number(WhiteLightning.getCharges(stack)), number(ImbaRules.whiteLightningMaxCharge(imba)),
            number(WhiteLightning.getAdvCharges(stack)), number(ImbaRules.whiteLightningMaxAdvancedCharge(imba)),
            number(ImbaRules.whiteLightningConversionCost(imba)),
            percent(EquipmentConfig.WEAPONS.whiteLightningExtraPercentage.get()),
            number(EquipmentConfig.WEAPONS.whiteLightningExtraDamage.get() * 2D), number(5),
            number(ImbaRules.whiteLightningHitsPerChargeGain(imba)),
            number(ImbaRules.whiteLightningConversionGain()));
    }

    private static Object[] lordOfBlood(ItemStack stack, boolean imba) {
        return values(
            blocks(EquipmentConfig.WEAPONS.lordOfBloodRadius.get()), number(3), number(2),
            literal(imba ? "5" : "3 / 4 / 5"), seconds(15),
            seconds(ImbaRules.lordOfBloodUseDurationTicks(imba)));
    }

    private static Object[] rottenBlade(ItemStack stack, boolean imba) {
        return values(
            number(ImbaRules.rottenBladeRememberedTargets(imba)),
            number(EquipmentConfig.WEAPONS.rottenBladeExtraDamage.get()),
            number(EquipmentConfig.WEAPONS.rottenBladeExtraDamage.get() / 2D),
            number(ImbaRules.rottenBladeRecoilDamage(imba)),
            blocks(EquipmentConfig.WEAPONS.rottenBladeRadius.get()),
            blocks(EquipmentConfig.WEAPONS.rottenBladeHeight.get()),
            number(8),
            seconds(ImbaRules.rottenBladeAreaCooldownTicks(imba)),
            seconds(ImbaRules.rottenBladeReleaseCooldownTicks(imba)));
    }

    private static Object[] judgement(ItemStack stack, boolean imba) {
        return values(
            seconds(EquipmentConfig.CURIOS.judgementInvulnerabilityTicks.get()),
            seconds(EquipmentConfig.CURIOS.judgementCooldownTicks.get()),
            percent(imba ? ImbaRules.judgementReflectionMultiplier() : 0D));
    }

    private static Object[] lightForgedHalo(ItemStack stack, boolean imba) {
        return values(
            percent(EquipmentConfig.CURIOS.lightHaloAttackDamageBonus.get()),
            number(EquipmentConfig.CURIOS.lightHaloAttackSpeedBonus.get()),
            number(EquipmentConfig.CURIOS.lightHaloBrightnessThreshold.get()),
            percent(EquipmentConfig.CURIOS.lightStaffDirectDamageMultiplier.get()),
            percent(EquipmentConfig.CURIOS.lightStaffAreaDamageMultiplier.get()),
            blocks(EquipmentConfig.CURIOS.lightStaffRadius.get()),
            blocks(EquipmentConfig.CURIOS.lightStaffFallHeight.get()),
            seconds(EquipmentConfig.CURIOS.lightStaffFallTicks.get()),
            seconds(ImbaRules.lightHaloCooldownTicks(imba)),
            seconds(EquipmentConfig.CURIOS.lightStaffImpactLingerTicks.get()));
    }

    private static Object[] darkForgedHalo(ItemStack stack, boolean imba) {
        return values(
            percent(EquipmentConfig.CURIOS.darkHaloMaxHealthBonus.get()),
            percent(EquipmentConfig.CURIOS.darkHaloArmorBonus.get()),
            seconds(EquipmentConfig.CURIOS.darkHaloNightVisionIntervalTicks.get()),
            seconds(EquipmentConfig.CURIOS.darkHaloNightVisionDurationTicks.get()),
            number(EquipmentConfig.CURIOS.darkHaloBrightnessThreshold.get()),
            number(EquipmentConfig.CURIOS.darkHaloEffectCount.get()),
            seconds(EquipmentConfig.CURIOS.darkHaloEffectDurationTicks.get()),
            range(EquipmentConfig.CURIOS.darkHaloMinimumEffectLevel.get(), EquipmentConfig.CURIOS.darkHaloMaximumEffectLevel.get()),
            seconds(EquipmentConfig.CURIOS.darkHaloMarkDurationTicks.get()),
            percent(EquipmentConfig.CURIOS.darkHaloLifeStealMultiplier.get()),
            percent(EquipmentConfig.CURIOS.darkHaloSourcelessHealingMultiplier.get()),
            percent(1D - ImbaRules.darkHaloMarkedAttackerDamageMultiplier(imba)));
    }

    private static Object[] voidRing(ItemStack stack, boolean imba) {
        return values(
            percent(EquipmentConfig.CURIOS.voidRingHealthRestoreMultiplier.get()),
            number(EquipmentConfig.CURIOS.voidRingFoodLevel.get()),
            number(EquipmentConfig.CURIOS.voidRingSaturationLevel.get()),
            seconds(EquipmentConfig.CURIOS.voidRingSpectatorDurationTicks.get()),
            seconds(EquipmentConfig.CURIOS.voidRingCooldownTicks.get()),
            bool(EquipmentConfig.CURIOS.voidRingBypassesHaloBrightness.get()),
            effect(5, ImbaRules.voidRingResistanceDurationTicks()));
    }
}
