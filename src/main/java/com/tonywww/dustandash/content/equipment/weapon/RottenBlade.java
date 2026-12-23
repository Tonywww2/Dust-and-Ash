package com.tonywww.dustandash.content.equipment.weapon;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.entity.PlatformGeometry;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformSword;
import com.tonywww.dustandash.platform.equipment.ToolTier;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

/**
 * Remembers the entities it hit last and hurts them again with every hit and every use. Used while sneaking, it poisons
 * everyone around instead.
 */
public class RottenBlade extends PlatformSword {
    /** The remembered targets in the item data, the latest first. */
    private static final String[] TARGETS = {"e0", "e1", "e2", "e3", "e4", "e5", "e6", "e7", "e8"};
    private static final DustParticleOptions PARTICLE_GREEN = PlatformLevels.dust(0F, 1F, 0F, 2.0F);
    private static final float AREA_DAMAGE = 8F;

    public RottenBlade(ToolTier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (player.level() instanceof ServerLevel level
                && (!EquipmentConfig.WEAPONS.rottenBladeCooldownCheck.get() || player.getAttackStrengthScale(0.2F) >= 1)) {
            CompoundTag data = PlatformItemData.getOrCreate(stack);
            hurtRememberedTargets(player, level, data, EquipmentConfig.WEAPONS.rottenBladeExtraDamage.get().floatValue());
            PlatformNbt.putUuid(data, TARGETS[0], entity.getUUID());
            PlatformItemData.write(stack, data);
        }
        return super.onLeftClickEntity(stack, player, entity);
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (player.isShiftKeyDown()) {
            poisonArea(serverLevel, player);
            startCooldown(player, ImbaRules.rottenBladeAreaCooldownTicks());
            return;
        }
        player.addEffect(StatusEffect.STRENGTH.of(60, 2));
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag data = PlatformItemData.getOrCreate(stack);
        hurtRememberedTargets(player, serverLevel, data, EquipmentConfig.WEAPONS.rottenBladeExtraDamage.get().floatValue() / 2);
        PlatformItemData.write(stack, data);
        float recoilDamage = ImbaRules.rottenBladeRecoilDamage();
        if (recoilDamage > 0F) {
            player.hurt(player.damageSources().indirectMagic(player, player), recoilDamage);
        }
        startCooldown(player, ImbaRules.rottenBladeReleaseCooldownTicks());
    }

    private void startCooldown(Player player, int ticks) {
        if (ticks > 0) {
            PlatformPlayers.startCooldown(player, this, ticks);
        }
    }

    private static void poisonArea(ServerLevel level, Player player) {
        int radius = EquipmentConfig.WEAPONS.rottenBladeRadius.get();
        int height = EquipmentConfig.WEAPONS.rottenBladeHeight.get();
        BlockPos center = player.blockPosition();
        AABB area = PlatformGeometry.box(center.north(radius).east(radius).above(height), center.south(radius).west(radius).below(height));
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player) {
                if (ImbaRules.rottenBladeAffectsWielder()) {
                    target.addEffect(StatusEffect.SLOWNESS.of(40, 0));
                    target.addEffect(StatusEffect.POISON.of(60, 1));
                }
                continue;
            }
            target.hurt(player.damageSources().indirectMagic(target, player), AREA_DAMAGE);
            target.addEffect(StatusEffect.SLOWNESS.of(40, 0));
            target.addEffect(StatusEffect.WITHER.of(80, 3));
            showParticles(level, target, 3);
        }
    }

    /** Hurts the remembered targets that are in this dimension and makes room for a new one at the front. */
    private static void hurtRememberedTargets(Player player, ServerLevel level, CompoundTag data, float damage) {
        int remembered = ImbaRules.rottenBladeRememberedTargets();
        for (int index = 0; index < remembered; index++) {
            UUID id = PlatformNbt.getUuid(data, TARGETS[index]);
            Entity target = id == null ? null : level.getEntity(id);
            if (target != null) {
                PlatformEntities.allowNextHit(target);
                target.hurt(player.damageSources().outOfBorder(), damage);
                showParticles(level, target, 6);
            }
        }
        for (int index = remembered - 1; index > 0; index--) {
            UUID id = PlatformNbt.getUuid(data, TARGETS[index - 1]);
            if (id != null) {
                PlatformNbt.putUuid(data, TARGETS[index], id);
            }
        }
    }

    private static void showParticles(ServerLevel level, Entity target, int count) {
        level.sendParticles(PARTICLE_GREEN, target.getX(), target.getY() + 0.5D, target.getZ(), count, 0.75D, 0.75D, 0.75D, 0);
    }
}
