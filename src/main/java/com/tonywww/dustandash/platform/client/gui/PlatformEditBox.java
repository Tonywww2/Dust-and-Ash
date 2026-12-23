package com.tonywww.dustandash.platform.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Predicate;

/** A text field that only takes texts its filter accepts. */
public class PlatformEditBox extends EditBox {
    //? if >=26.4 {
    /*private Predicate<String> accepted = text -> true;
    *///?}

    public PlatformEditBox(Font font, int x, int y, int width, int height, Component title) {
        super(font, x, y, width, height, title);
    }

    /** Refuses every change that leads to a text {@code accepts} rejects. */
    public void acceptOnly(Predicate<String> accepts) {
        //? if >=26.4 {
        /*this.accepted = accepts;
        *///?} else {
        setFilter(accepts);
        //?}
    }

    //? if >=26.4 {
    /*/^* 26.4 has no filter of its own, so a change that is not accepted is undone. ^/
    private void change(Runnable change) {
        String before = getValue();
        int cursor = getCursorPosition();
        change.run();
        if (!accepted.test(getValue())) {
            super.setValue(before);
            setCursorPosition(cursor);
            setHighlightPos(cursor);
        }
    }

    @Override
    public void setValue(String value) {
        if (accepted == null || accepted.test(value)) {
            super.setValue(value);
        }
    }

    @Override
    public void insertText(String text) {
        change(() -> super.insertText(text));
    }

    @Override
    public void deleteCharsToPos(int position) {
        change(() -> super.deleteCharsToPos(position));
    }
    *///?}
}
