package com.tonywww.dustandash.content.equipment.weapon;

import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformSword;
import com.tonywww.dustandash.platform.equipment.ToolTier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A fast sword that makes its wielder faster and its target slower. */
public class TitaniumAlloySword extends PlatformSword {
    public TitaniumAlloySword(ToolTier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (entity instanceof LivingEntity target) {
            player.addEffect(StatusEffect.SPEED.of(100, 1));
            player.addEffect(StatusEffect.LUCK.of(100, 1));
            player.addEffect(StatusEffect.DOLPHINS_GRACE.of(100, 0));
            target.addEffect(StatusEffect.SLOWNESS.of(100, 0));
        }
        return super.onLeftClickEntity(stack, player, entity);
    }
}
