package com.github.kdgaming0.enhancedui.gallery;

import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.widget.UiWidget;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Something to look at that does nothing, such as a color or a surface. */
final class Sample extends UiWidget {

    interface Drawing {

        void draw(GuiGraphicsExtractor graphics, Font font, int x, int y, int w, int h);
    }

    private final Drawing drawing;

    Sample(UiTheme theme, int x, int y, int w, int h, Component name, Drawing drawing) {
        super(theme, x, y, w, h, name);
        this.drawing = drawing;
        this.active = false;
    }

    @Override
    protected void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        drawing.draw(graphics, font, getX(), getY(), getWidth(), getHeight());
    }
}
