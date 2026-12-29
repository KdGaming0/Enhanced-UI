package com.github.kdgaming0.enhancedui.layout;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Position and frame of a centered window. Usually extend {@code UiDialog} instead, which has one. */
public record UiModal(int x, int y, int w, int h) {

    public static final int PADDING = 7;
    public static final int HEADER_H = 19;

    public static UiModal centered(int screenW, int screenH, int w, int h) {
        return new UiModal((screenW - w) / 2, (screenH - h) / 2, w, h);
    }

    /** {@code info} is shown at the right end of the title. */
    public void render(
            GuiGraphicsExtractor graphics,
            UiTheme theme,
            Font font,
            Component title,
            Component info) {
        UiDraw.sprite(graphics, theme.panel(), x, y, w, h);
        theme.drawText(graphics, font, title, x + PADDING + 1, y + 7, theme.colors().text());
        theme.drawText(graphics, font, info, x + w - PADDING - 1 - font.width(info), y + 7, theme.colors().textMuted());
    }
}
