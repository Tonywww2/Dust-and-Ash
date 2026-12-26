package com.tonywww.dustandash.content.equipment.weapon;

import com.tonywww.dustandash.content.equipment.EquipmentSounds;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformSword;
import com.tonywww.dustandash.platform.equipment.ToolTier;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Sets its target on fire and, once in a while, explodes around its wielder. */
public class SunburnMegaSword extends PlatformSword {
    public SunburnMegaSword(ToolTier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (player.level() instanceof ServerLevel level) {
            if (entity instanceof LivingEntity) {
                player.addEffect(StatusEffect.FIRE_RESISTANCE.of(ImbaRules.sunburnFireResistanceTicks(), 0));
                PlatformEntities.ignite(entity, ImbaRules.sunburnFireSeconds());
            }
            if (!PlatformPlayers.isOnCooldown(player, this)) {
                level.playSound(null, player.blockPosition(), EquipmentSounds.SUNBURN_EXPLODE.get(), SoundSource.PLAYERS, 1F, 1F);
                level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.25D, player.getZ(), 3, 0, 0, 0, 1);
                PlatformLevels.blast(level, player, player.getX(), player.getY() + 0.125D, player.getZ(), ImbaRules.sunburnExplosionPower());
                PlatformEntities.allowNextHit(entity);
                PlatformPlayers.startCooldown(player, this, ImbaRules.sunburnCooldownTicks());
            }
        }
        return super.onLeftClickEntity(stack, player, entity);
    }
}
