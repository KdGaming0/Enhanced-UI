package com.github.kdgaming0.enhancedui.gallery;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.widget.UiWidget;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

/** Something to right-click, such as an entry in the preview of a menu. */
final class RightClickArea extends UiWidget {

    private final Consumer<MouseButtonEvent> onRightClick;

    RightClickArea(UiTheme theme, int x, int y, int w, int h, Component text, Consumer<MouseButtonEvent> onRightClick) {
        super(theme, x, y, w, h, text);
        this.onRightClick = onRightClick;
    }

    @Override
    protected void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        UiDraw.sprite(graphics, theme.placeholder(), getX(), getY(), getWidth(), getHeight());
        theme.drawCenteredText(graphics, font, label(), getX() + 2, getY(), getWidth() - 4, getHeight(),
                isHovered() ? theme.colors().textStrong() : theme.colors().textMuted());
    }

    @Override
    protected boolean isValidClickButton(MouseButtonInfo button) {
        return button.button() == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        onRightClick.accept(event);
    }
}
