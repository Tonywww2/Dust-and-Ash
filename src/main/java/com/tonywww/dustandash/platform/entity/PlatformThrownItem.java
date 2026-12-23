package com.tonywww.dustandash.platform.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
//? if >=26.1 {
/*import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
*///?} else {
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
//?}

/** Base of the mod's thrown projectiles that look like an item. */
public abstract class PlatformThrownItem extends ThrowableItemProjectile {
    protected PlatformThrownItem(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    /** Thrown by {@code owner} from eye height; it looks like {@code appearance}, the item {@link #getDefaultItem} names. */
    protected PlatformThrownItem(EntityType<? extends ThrowableItemProjectile> type, LivingEntity owner, Level level, Item appearance) {
        //? if >=26.1 {
        /*super(type, owner, level, new ItemStack(appearance));
        *///?} else {
        super(type, owner, level);
        //?}
    }
}
