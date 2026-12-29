package com.github.kdgaming0.enhancedui.widget;

import com.github.kdgaming0.enhancedui.UiTheme;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** A list entry that opens something or can be selected. See {@link UiRowContent} for what it can show. */
public final class UiRow extends UiWidget {

    private final UiRowContent content;
    private final Consumer<Boolean> onPress;
    private boolean selected;

    /** {@code onPress} gets whether it was a double click. */
    public UiRow(UiTheme theme, int x, int y, int w, UiRowContent content, Consumer<Boolean> onPress) {
        super(theme, x, y, w, content.height(), content.name());
        this.content = content;
        this.onPress = onPress;
    }

    /** Makes the name gold, and ticks the check box if there is one. */
    public UiRow setSelected(boolean selected) {
        this.selected = selected;
        return this;
    }

    @Override
    protected void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        content.render(graphics, theme, font, getX(), getY(), getWidth(), getHeight(), isHovered() || isFocused(), selected);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        onPress.accept(doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return pressWithKey(event, () -> onPress.accept(false));
    }
}
