package com.tonywww.dustandash.content.equipment.weapon;

import com.tonywww.dustandash.content.equipment.EquipmentSounds;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformGeoSword;
import com.tonywww.dustandash.platform.equipment.ToolTier;
import com.tonywww.dustandash.platform.item.UseStyle;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;

/** Throws its wielder into the air when used on a block; the longer the fall, the harder the next hit. */
public class GaleOtaijutsu extends PlatformGeoSword {
    private static final String LEAP = "leap";
    private static final String STRIKE = "strike";
    /** Falling further than after a jump, in blocks, makes a hit a strike from the air. */
    private static final double STRIKE_FALL = 1.5D;

    public GaleOtaijutsu(ToolTier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties, "gale_otaijutsu", LEAP, STRIKE);
    }

    @Override
    protected int blendTicks(String action) {
        return 1;
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (player.level() instanceof ServerLevel level) {
            if (player.fallDistance > STRIKE_FALL) {
                play(player, stack, level, STRIKE);
            }
            if (entity instanceof LivingEntity target) {
                player.addEffect(StatusEffect.HASTE.of(90, Math.max(0, Math.min((int) (player.fallDistance * 1.75), 100))));
                player.addEffect(StatusEffect.SPEED.of(300, 1));
                player.addEffect(StatusEffect.RESISTANCE.of(100, 0));
                target.addEffect(StatusEffect.SLOWNESS.of(100, 1));
            }
            float extraDamage = (float) ((player.fallDistance + ImbaRules.galeDamageOffset()) * ImbaRules.galeDamageMultiplier());
            entity.hurt(player.damageSources().playerAttack(player), extraDamage);
            PlatformEntities.allowNextHit(entity);
            player.resetFallDistance();
        }
        return super.onLeftClickEntity(stack, player, entity);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = Objects.requireNonNull(context.getPlayer());
        if (!PlatformPlayers.isOnCooldown(player, this)) {
            double angle = Math.toRadians(player.getViewYRot(0) % 360);
            Vec3 motion = new Vec3(-Math.sin(angle) * 0.5, 1.0D, Math.cos(angle) * 0.5);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.5D, player.getZ(), 50, 0, -0.5, 0, 1);
                level.playSound(null, player.blockPosition(), EquipmentSounds.GALE_LEAP.get(), SoundSource.PLAYERS, 1F, 1F);
                PlatformPlayers.startCooldown(player, this, ImbaRules.galeCooldownTicks());
                play(player, stack, serverLevel, LEAP);
                if (player instanceof ServerPlayer serverPlayer) {
                    player.setDeltaMovement(motion);
                    serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
            } else {
                player.setDeltaMovement(motion);
            }
        }
        return super.onItemUseFirst(stack, context);
    }

    @Override
    public UseStyle useStyle() {
        return UseStyle.TOOT_HORN;
    }
}
