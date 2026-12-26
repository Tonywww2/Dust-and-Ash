package com.tonywww.dustandash.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Unit;
//? if >=26.1 {
/*import net.minecraft.network.chat.FontDescription;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

import java.util.Optional;

/**
 * The word for the outside. Behind it, and behind no other text, the outside is seen: whatever names the outside takes the word from here,
 * and leaves a place for it in its translation. What marks it is its font, {@code dustandash:outside}, whose letters are those that all
 * texts have, so it keeps its look in every text, line and message that it becomes a part of.
 */
public final class OutsideWord {
    private static final String KEY = "dustandash.outside";
    //? if >=26.1 {
    /*private static final FontDescription FONT = new FontDescription.Resource(PlatformIdentifier.id("outside"));
    *///?} else {
    private static final ResourceLocation FONT = PlatformIdentifier.id("outside");
    //?}

    private OutsideWord() {
    }

    public static MutableComponent get() {
        return Component.translatable(KEY).withStyle(style -> style.withFont(FONT));
    }

    /** For the texts of Patchouli, which puts the font of the book over that of every word, but leaves the insertion. */
    public static Style mark(Style style) {
        return style.withInsertion(KEY);
    }

    public static boolean isMarked(Style style) {
        return style.getFont().equals(FONT) || KEY.equals(style.getInsertion());
    }

    /** How the letters look without what marks them. */
    public static Style plain(Style style) {
        return style.getFont().equals(FONT) ? style.withFont(Style.EMPTY.getFont()) : style;
    }

    public static boolean isIn(FormattedText text) {
        FormattedText.StyledContentConsumer<Unit> found = (style, part) -> isMarked(style) ? FormattedText.STOP_ITERATION : Optional.empty();
        //? if >=26.4 {
        /*return text.visit(found, Unit.INSTANCE, Style.EMPTY).isPresent();
        *///?} else {
        return text.visit(found, Style.EMPTY).isPresent();
        //?}
    }
}
