package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentDamageTypes;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.OutsideWord;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.DamageEvent;
import com.tonywww.dustandash.platform.equipment.PlatformCurio;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The Rift to the Outside opens around whoever its wearer has hurt enough, once for each of them. */
public final class OutsideRift extends PlatformCurio {
    /** What each wearer has done to the target so far. */
    private static final String HURT_BY = ModInfo.MOD_ID + ":outside_hurt_by";
    private static final String OPENED = ModInfo.MOD_ID + ":outside_opened";

    public OutsideRift(Properties properties) {
        super(properties, "charm");
    }

    public static MutableComponent name(Component outside) {
        return Component.translatable("dustandash.outside.rift", outside);
    }

    @Override
    public Component getName(ItemStack stack) {
        return name(OutsideWord.get()).withStyle(ChatFormatting.DARK_GRAY);
    }

    public static boolean isWornBy(LivingEntity entity) {
        return isWearing(entity, EquipmentItems.OUTSIDE_RIFT.get());
    }

    static boolean isImmune(LivingEntity entity) {
        return entity.getType().builtInRegistryHolder().is(ModTags.EntityTypes.OUTSIDE_RIFT_IMMUNE);
    }

    /** After armor. What the outside itself does counts for nothing. */
    public static void onDamage(DamageEvent event) {
        LivingEntity target = event.entity();
        if (target.level().isClientSide() || isImmune(target) || event.source().is(EquipmentDamageTypes.OUTSIDE)) {
            return;
        }
        float left = target.getHealth() + target.getAbsorptionAmount();
        float damage = Math.min(event.amount(), left);
        if (damage <= 0) {
            return;
        }
        OutsideEntity.around(target).forEach(outside -> outside.remember(damage));
        if (event.source().getEntity() instanceof ServerPlayer wearer && wearer != target && target.attackable() && isWornBy(wearer)) {
            count(wearer, target, damage, damage >= left);
        }
    }

    private static void count(ServerPlayer wearer, LivingEntity target, float damage, boolean dies) {
        CompoundTag data = target.getPersistentData();
        if (dies || PlatformNbt.getBoolean(data, OPENED)) {
            return;
        }
        CompoundTag hurtBy = PlatformNbt.getCompound(data, HURT_BY);
        String name = wearer.getStringUUID();
        float done = PlatformNbt.getFloat(hurtBy, name) + damage;
        if (done >= target.getMaxHealth() * EquipmentConfig.CURIOS.outsideRiftThreshold.get()) {
            data.remove(HURT_BY);
            data.putBoolean(OPENED, true);
            OutsideEntity.open(wearer, target);
        } else {
            hurtBy.putFloat(name, done);
            data.put(HURT_BY, hurtBy);
        }
    }
}
