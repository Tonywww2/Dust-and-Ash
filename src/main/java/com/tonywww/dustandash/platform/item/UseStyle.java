package com.tonywww.dustandash.platform.item;

//? if >=26.1 {
/*import net.minecraft.world.item.ItemUseAnimation;
*///?} else {
import net.minecraft.world.item.UseAnim;
//?}

/** The arm movement of an item in use. The names are those of the game's own animations. */
public enum UseStyle {
    NONE,
    DRINK,
    BOW,
    TOOT_HORN;

    //? if >=26.1 {
    /*public ItemUseAnimation animation() {
        return ItemUseAnimation.valueOf(name());
    }
    *///?} else {
    public UseAnim animation() {
        return UseAnim.valueOf(name());
    }
    //?}
}
