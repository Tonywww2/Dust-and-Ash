package com.tonywww.dustandash.content.equipment.weapon;

import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformSword;
import com.tonywww.dustandash.platform.equipment.ToolTier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A heavy sword that protects its wielder and weakens its target. */
public class TitaniumAlloyGreatSword extends PlatformSword {
    public TitaniumAlloyGreatSword(ToolTier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (entity instanceof LivingEntity target) {
            player.addEffect(StatusEffect.RESISTANCE.of(100, 1));
            target.addEffect(StatusEffect.WEAKNESS.of(100, 0));
        }
        return super.onLeftClickEntity(stack, player, entity);
    }
}
