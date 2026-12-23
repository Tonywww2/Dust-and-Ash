package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentDamageTypes;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.EquipmentParticles;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.DamageEvent;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformCurio;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** What Judgement and the forged halos do when their wearer hurts someone or is hurt. */
public final class CurioCombat {
    private static final String JUDGEMENT_INVULNERABLE_UNTIL = ModInfo.MOD_ID + ":judgement_invulnerable_until";
    private static final String DARK_HALO_MARKS = ModInfo.MOD_ID + ":dark_halo_marks";

    private CurioCombat() {
    }

    /** Before armor counts: Judgement blocks damage, and so may the Dark Forged Halo. */
    public static void onAttack(DamageEvent event) {
        if (!(event.entity() instanceof ServerPlayer player)) {
            return;
        }
        if (ImbaRules.darkHaloBlocksSourcelessDamage()
                && event.source().getEntity() == null
                && !event.source().is(ModTags.DamageTypes.DARK_HALO_EXCLUDED)
                && PlatformCurio.isWearing(player, EquipmentItems.DARK_FORGED_HALO.get())) {
            event.cancel();
            return;
        }
        if (!PlatformCurio.isWearing(player, EquipmentItems.JUDGEMENT.get())) {
            return;
        }
        long gameTime = player.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        if (gameTime < PlatformNbt.getLong(data, JUDGEMENT_INVULNERABLE_UNTIL)) {
            event.cancel();
            reflectJudgementDamage(player, event);
            return;
        }
        if (CurioCooldownManager.isOnCooldown(player, CurioCooldownManager.JUDGEMENT)) {
            return;
        }
        event.cancel();
        int cooldown = EquipmentConfig.CURIOS.judgementCooldownTicks.get();
        data.putLong(JUDGEMENT_INVULNERABLE_UNTIL, gameTime + EquipmentConfig.CURIOS.judgementInvulnerabilityTicks.get());
        CurioCooldownManager.start(player, CurioCooldownManager.JUDGEMENT, cooldown);
        PlatformPlayers.startCooldown(player, EquipmentItems.JUDGEMENT.get(), cooldown);
    }

    /** After armor: the halos of the attacker and of the target act. */
    public static void onDamage(DamageEvent event) {
        if (event.entity().level().isClientSide()
                || event.amount() <= 0F
                || event.source().is(EquipmentDamageTypes.JUDGEMENT_REFLECTION)) {
            return;
        }
        LivingEntity target = event.entity();
        Entity source = event.source().getEntity();
        if (source instanceof ServerPlayer attacker) {
            healFromMarkedTarget(attacker, target, event.amount());
            trySummonLightStaff(attacker, target, event);
        }
        if (target instanceof ServerPlayer wearer) {
            triggerDarkHalo(wearer, source, event);
        }
    }

    private static void trySummonLightStaff(ServerPlayer attacker, LivingEntity target, DamageEvent event) {
        if (attacker == target
                || event.source().is(ModTags.DamageTypes.LIGHT_HALO_EXCLUDED)
                || !PlatformCurio.isWearing(attacker, EquipmentItems.LIGHT_FORGED_HALO.get())) {
            return;
        }
        if (!ImbaRules.lightHaloIgnoresCooldown() && CurioCooldownManager.isOnCooldown(attacker, CurioCooldownManager.LIGHT_FORGED_HALO)) {
            return;
        }
        int threshold = EquipmentConfig.CURIOS.lightHaloBrightnessThreshold.get();
        if (!VoidRingRescue.bypassesHaloBrightness(attacker) && brightness(attacker) < threshold && brightness(target) < threshold) {
            return;
        }
        if (!ImbaRules.lightHaloIgnoresCooldown()) {
            int cooldown = EquipmentConfig.CURIOS.lightHaloCooldownTicks.get();
            CurioCooldownManager.start(attacker, CurioCooldownManager.LIGHT_FORGED_HALO, cooldown);
            PlatformPlayers.startCooldown(attacker, EquipmentItems.LIGHT_FORGED_HALO.get(), cooldown);
        }
        attacker.level().addFreshEntity(new LightStaffEntity((ServerLevel) attacker.level(), attacker, target));
    }

    private static void triggerDarkHalo(ServerPlayer wearer, Entity source, DamageEvent event) {
        if (event.source().is(ModTags.DamageTypes.DARK_HALO_EXCLUDED)
                || !PlatformCurio.isWearing(wearer, EquipmentItems.DARK_FORGED_HALO.get())) {
            return;
        }
        LivingEntity attacker = source instanceof LivingEntity living ? living : null;
        if (source == null && ImbaRules.darkHaloBlocksSourcelessDamage()) {
            event.setAmount(0F);
            return;
        }
        if (attacker != null && isMarkedBy(attacker, wearer)) {
            event.setAmount(event.amount() * ImbaRules.darkHaloMarkedAttackerDamageMultiplier());
        }
        int threshold = EquipmentConfig.CURIOS.darkHaloBrightnessThreshold.get();
        if (!VoidRingRescue.bypassesHaloBrightness(wearer)
                && brightness(wearer) > threshold
                && (attacker == null || brightness(attacker) > threshold)) {
            return;
        }
        if (attacker == null) {
            float healing = event.amount() * EquipmentConfig.CURIOS.darkHaloSourcelessHealingMultiplier.get().floatValue();
            event.setAmount(Math.max(0F, event.amount() - healing));
            return;
        }
        sendDarkSmokeLine(wearer, attacker);
        applyRandomEffects(wearer, attacker);
        CompoundTag marks = PlatformNbt.getCompound(attacker.getPersistentData(), DARK_HALO_MARKS);
        marks.putLong(wearer.getStringUUID(), wearer.level().getGameTime() + EquipmentConfig.CURIOS.darkHaloMarkDurationTicks.get());
        attacker.getPersistentData().put(DARK_HALO_MARKS, marks);
    }

    private static void healFromMarkedTarget(Player attacker, LivingEntity target, float damage) {
        if (PlatformCurio.isWearing(attacker, EquipmentItems.DARK_FORGED_HALO.get()) && isMarkedBy(target, attacker)) {
            attacker.heal(damage * EquipmentConfig.CURIOS.darkHaloLifeStealMultiplier.get().floatValue());
        }
    }

    private static boolean isMarkedBy(LivingEntity target, Player marker) {
        CompoundTag marks = PlatformNbt.getCompound(target.getPersistentData(), DARK_HALO_MARKS);
        String markerId = marker.getStringUUID();
        if (PlatformNbt.getLong(marks, markerId) > marker.level().getGameTime()) {
            return true;
        }
        if (marks.contains(markerId)) {
            marks.remove(markerId);
            target.getPersistentData().put(DARK_HALO_MARKS, marks);
        }
        return false;
    }

    private static void reflectJudgementDamage(ServerPlayer wearer, DamageEvent event) {
        if (ImbaRules.judgementReflectsDamage()
                && !event.source().is(EquipmentDamageTypes.JUDGEMENT_REFLECTION)
                && event.source().getEntity() instanceof LivingEntity attacker && attacker != wearer) {
            attacker.hurt(EquipmentDamageTypes.judgementReflection((ServerLevel) wearer.level(), wearer),
                event.amount() * ImbaRules.judgementReflectionMultiplier());
        }
    }

    /** Different effects of the tag {@code dark_halo_effects}, each at a random level. */
    private static void applyRandomEffects(Player wearer, LivingEntity target) {
        List<Holder<MobEffect>> effects = StatusEffect.tagged(wearer.level(), ModTags.MobEffects.DARK_HALO_EFFECTS);
        int count = Math.min(EquipmentConfig.CURIOS.darkHaloEffectCount.get(), effects.size());
        int first = EquipmentConfig.CURIOS.darkHaloMinimumEffectLevel.get();
        int second = EquipmentConfig.CURIOS.darkHaloMaximumEffectLevel.get();
        int minimumLevel = Math.min(first, second);
        int maximumLevel = Math.max(first, second);
        for (int index = 0; index < count; index++) {
            Holder<MobEffect> effect = effects.remove(wearer.getRandom().nextInt(effects.size()));
            int level = minimumLevel + wearer.getRandom().nextInt(maximumLevel - minimumLevel + 1);
            target.addEffect(StatusEffect.of(effect, EquipmentConfig.CURIOS.darkHaloEffectDurationTicks.get(), level - 1), wearer);
        }
    }

    /** From behind the wearer's shoulders to the attacker's eyes. */
    private static void sendDarkSmokeLine(Player wearer, LivingEntity attacker) {
        ServerLevel level = (ServerLevel) wearer.level();
        Vec3 look = wearer.getLookAngle();
        Vec3 start = wearer.position().add(-look.x * 0.65D, wearer.getBbHeight() * 0.65D, -look.z * 0.65D);
        Vec3 delta = attacker.getEyePosition().subtract(start);
        int steps = Math.min(EquipmentConfig.CURIOS.darkHaloMaximumSmokeParticles.get(),
            Math.max(1, (int) Math.ceil(delta.length() * EquipmentConfig.CURIOS.darkHaloSmokeParticlesPerBlock.get())));
        Vec3 step = delta.scale(1D / steps);
        for (int index = 0; index <= steps; index++) {
            Vec3 point = start.add(step.scale(index));
            level.sendParticles(EquipmentParticles.DARK_SMOKE.get(), point.x, point.y, point.z, 1, 0D, 0D, 0D, 0D);
        }
    }

    /** Block light, or sky light as far as time and weather let it through. */
    private static int brightness(LivingEntity entity) {
        int blockLight = entity.level().getBrightness(LightLayer.BLOCK, entity.blockPosition());
        int skyLight = entity.level().getBrightness(LightLayer.SKY, entity.blockPosition()) - entity.level().getSkyDarken();
        return Math.max(blockLight, Math.max(0, skyLight));
    }
}
