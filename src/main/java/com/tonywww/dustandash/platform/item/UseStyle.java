package com.tonywww.dustandash.platform.item;

//? if >=26.1 {
/*import net.minecraft.world.item.ItemUseAnimation;
*///?} else {
import net.minecraft.world.item.UseAnim;
//?}

/** The arm movement of an item in use. */
public enum UseStyle {
    NONE("NONE"),
    DRINK("DRINK"),
    BOW("BOW"),
    TOOT_HORN("TOOT_HORN"),
    /** Both arms point the item where its user looks. See {@code platform.client.AimPose}. */
    AIM("NONE");

    /** The name of the game's own animation. */
    private final String animation;

    UseStyle(String animation) {
        this.animation = animation;
    }

    //? if >=26.1 {
    /*public ItemUseAnimation animation() {
        return ItemUseAnimation.valueOf(animation);
    }
    *///?} else {
    public UseAnim animation() {
        return UseAnim.valueOf(animation);
    }
    //?}
}
