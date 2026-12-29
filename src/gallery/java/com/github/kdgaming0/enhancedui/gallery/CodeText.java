package com.github.kdgaming0.enhancedui.gallery;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.widget.UiWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Code that is copied with a click. Also an example of a widget that a mod makes itself. */
final class CodeText extends UiWidget {

    static final int H = 12;
    private static final int PADDING = 4;
    private static final long COPIED_MS = 1000;

    private final Component code;
    private final int maxW;
    /** 0 if it is only text. */
    private int padding;
    private long copiedAt = now() - COPIED_MS;

    CodeText(UiTheme theme, int x, int y, int maxW, String code) {
        super(theme, x, y, Math.min(maxW, Minecraft.getInstance().font.width(code)), H, Component.literal(code));
        this.code = getMessage();
        this.maxW = maxW;
        setTooltip(Tooltip.create(font.width(code) > maxW
                ? Component.literal("Copies " + code) : Component.literal("Copies this code")));
    }

    /** Puts it on a surface, to tell it apart from text around it. */
    CodeText withSurface() {
        padding = PADDING;
        setWidth(Math.min(maxW, font.width(code) + 2 * PADDING));
        return this;
    }

    @Override
    protected void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        setMessage(now() - copiedAt < COPIED_MS ? UiTexts.COPIED : code);
        if (padding > 0) {
            UiDraw.sprite(graphics, theme.inset(), getX(), getY(), getWidth(), H);
        }
        theme.drawText(graphics, font, label().fit(font, getWidth() - 2 * padding), getX() + padding, UiDraw.textY(getY(), H),
                isHovered() ? theme.colors().textStrong() : theme.colors().textMuted());
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        Minecraft.getInstance().keyboardHandler.setClipboard(code.getString());
        copiedAt = now();
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }

    /** Tab goes from one part to the next, not to the code in between. */
    @Override
    public ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return null;
    }
}
