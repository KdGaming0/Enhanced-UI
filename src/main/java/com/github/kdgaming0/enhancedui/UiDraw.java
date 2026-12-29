package com.github.kdgaming0.enhancedui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Drawing helpers shared by the {@code ui} widgets and the screens using them. */
public final class UiDraw {

    private static final String ELLIPSIS = "…";
    private static final int ICON_SHADOW = 0xFF2A2A2A;
    private static final int ARROW_W = 5;
    private static final int CHECKER = 4;

    /** How many surfaces share a stratum. Few enough to be fast, but every stratum costs the GPU a little. */
    private static final int SURFACES_PER_STRATUM = 8;

    private static int surfaces;

    private UiDraw() {}

    /**
     * Draws a surface. A nine-slice is nine elements, and the game compares every element with all earlier ones
     * in its stratum. Starting a new one now and then keeps that from growing with the square of what is on screen.
     */
    public static void sprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int w, int h) {
        if (++surfaces >= SURFACES_PER_STRATUM) {
            surfaces = 0;
            graphics.nextStratum();
        }
        graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, w, h);
    }

    static void icon(GuiGraphicsExtractor graphics, Identifier icon, int x, int y, int color, boolean shadow) {
        int size = UiTheme.ICON_SIZE;
        if (shadow) {
            graphics.blitSprite(GuiPipeline.TEXTURED, icon, x + 1, y + 1, size, size, ICON_SHADOW);
        }
        graphics.blitSprite(GuiPipeline.TEXTURED, icon, x, y, size, size, color);
    }

    /** Shows through a see-through color that is drawn over it. */
    public static void checker(GuiGraphicsExtractor graphics, int left, int top, int w, int h) {
        graphics.fill(left, top, left + w, top + h, 0xFF999999);
        for (int row = 0; row * CHECKER < h; row++) {
            for (int column = row % 2; column * CHECKER < w; column += 2) {
                int tileX = left + column * CHECKER;
                int tileY = top + row * CHECKER;
                graphics.fill(
                        tileX, tileY, Math.min(tileX + CHECKER, left + w), Math.min(tileY + CHECKER, top + h),
                        0xFF666666);
            }
        }
    }

    /** The small triangle of a dropdown, against the right end of a control. */
    public static void dropdownArrow(GuiGraphicsExtractor graphics, int right, int y, int h, int color) {
        int x = right - ARROW_W - 6;
        int top = y + (h - 3) / 2;
        for (int row = 0; row < 3; row++) {
            graphics.fill(x + row, top + row, x + ARROW_W - row, top + row + 1, color);
        }
    }

    /** The y at which one line of text is vertically centered in a control. */
    public static int textY(int y, int h) {
        return y + (h - 8) / 2;
    }

    /** For text over the world or on black. On a theme's surface, use {@link UiTheme#drawText}. */
    public static void text(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
        graphics.text(font, text, x, y, color, true);
    }

    public static void centeredText(
            GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int w, int h, int color) {
        UiText fitted = new UiText(text).fit(font, w);
        graphics.text(font, fitted.shown(), x + (w - fitted.width() + 1) / 2, textY(y, h), color, true);
    }

    /** Cuts text that is too wide and ends it with an ellipsis. */
    public static Component fitText(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        return truncateText(font, text, maxWidth);
    }

    static Component truncateText(Font font, Component text, int maxWidth) {
        int room = Math.max(0, maxWidth - font.width(ELLIPSIS));
        return Component.literal(font.plainSubstrByWidth(text.getString(), room) + ELLIPSIS)
                .withStyle(text.getStyle());
    }
}
