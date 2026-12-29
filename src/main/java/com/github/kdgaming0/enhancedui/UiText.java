package com.github.kdgaming0.enhancedui;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** One line of text that is cut to a width. It is only measured again when the text or the width changes. */
public final class UiText {

    private Component text;
    private int fullWidth = -1;
    private int maxWidth = -1;
    private FormattedCharSequence shown;
    private int width;

    public UiText(Component text) {
        this.text = text;
    }

    /** Can be called every frame. */
    public void set(Component newText) {
        if (newText != text && !newText.equals(text)) {
            fullWidth = -1;
        }
        text = newText;
    }

    public Component get() {
        return text;
    }

    /** Call this before {@link #shown} and {@link #width}, with the space there is. */
    public UiText fit(Font font, int newMaxWidth) {
        if (fullWidth < 0) {
            fullWidth = font.width(text);
            maxWidth = -1;
        }
        int room = Math.max(0, newMaxWidth);
        if (room != maxWidth) {
            maxWidth = room;
            Component fitted = fullWidth <= room ? text : UiDraw.truncateText(font, text, room);
            shown = fitted.getVisualOrderText();
            width = fitted == text ? fullWidth : font.width(fitted);
        }
        return this;
    }

    public FormattedCharSequence shown() {
        return shown;
    }

    /** How wide the text is after cutting it. */
    public int width() {
        return width;
    }

    /** How wide the whole text is. */
    public int fullWidth(Font font) {
        if (fullWidth < 0) {
            fit(font, Integer.MAX_VALUE);
        }
        return fullWidth;
    }

    public boolean isCut() {
        return fullWidth > maxWidth;
    }
}
