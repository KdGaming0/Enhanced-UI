package com.github.kdgaming0.enhancedui.layout;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiTheme;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Clipped area that scrolls its widgets and text vertically. Add everything at the position it has
 * when scrolled to the top, and then call {@link #setContentHeight}. Override {@link #renderContent} for
 * anything else.
 */
public class UiScrollArea extends AbstractContainerWidget {

    public static final int SCROLLBAR_W = 4;

    private static final int SCROLL_RATE = 18;

    private record Text(FormattedCharSequence text, int x, int y, ToIntFunction<UiTheme.Colors> color) {}

    private record Card(int x, int y, int w, int h) {}

    private record Line(int x, int y, int w) {}

    private record Child(AbstractWidget widget, int baseY) {}

    private final UiTheme theme;
    private final List<Child> placed = new ArrayList<>();
    private final List<AbstractWidget> widgets = new ArrayList<>();
    private final List<Text> texts = new ArrayList<>();
    private final List<Card> cards = new ArrayList<>();
    private final List<Line> lines = new ArrayList<>();
    private int contentHeight;

    public UiScrollArea(UiTheme theme, int x, int y, int w, int h, Component name) {
        super(x, y, w, h, name, AbstractScrollArea.defaultSettings(SCROLL_RATE));
        this.theme = theme;
    }

    public <T extends AbstractWidget> T add(T widget) {
        placed.add(new Child(widget, widget.getY()));
        widgets.add(widget);
        return widget;
    }

    /** {@code color} is asked for while drawing, since the user can switch the theme at any time. */
    public void addText(FormattedCharSequence text, int x, int y, ToIntFunction<UiTheme.Colors> color) {
        texts.add(new Text(text, x, y, color));
    }

    /** Adds a card behind everything else. */
    public void addCard(int x, int y, int w, int h) {
        cards.add(new Card(x, y, w, h));
    }

    public void addLine(int x, int y, int w) {
        lines.add(new Line(x, y, w));
    }

    /** How far the content reaches down from the top of this area, which is how far it can scroll. */
    public void setContentHeight(int height) {
        contentHeight = height;
    }

    /** Draws behind the widgets. {@code scroll} is how far the content has moved up. */
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int scroll) {}

    //? if >=26.4 {
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        beginContent(graphics, graphics.mouseX(), graphics.mouseY());
        for (AbstractWidget widget : widgets) {
            if (needsRendering(widget)) {
                widget.extractRenderState(graphics);
            }
        }
        endContent(graphics, graphics.mouseX(), graphics.mouseY());
    }
    //?} else {
    /*@Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        beginContent(graphics, mouseX, mouseY);
        for (AbstractWidget widget : widgets) {
            if (needsRendering(widget)) {
                widget.extractRenderState(graphics, mouseX, mouseY, partialTick);
            }
        }
        endContent(graphics, mouseX, mouseY);
    }
    *///?}

    /** A widget only notices while it is drawn that the mouse left it, so one that scrolls out of view is drawn once more. */
    private boolean needsRendering(AbstractWidget widget) {
        return widget.isHovered() || isInView(widget.getY(), widget.getHeight());
    }

    /** Whether some of what is at {@code y} right now can be seen. */
    public final boolean isInView(int y, int height) {
        return y + height > getY() && y < getBottom();
    }

    private void beginContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The game compares each element with all earlier ones in its stratum, so start a new one.
        graphics.nextStratum();
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        int scroll = (int) scrollAmount();
        UiTheme.Colors colors = theme.colors();
        for (Card card : cards) {
            int y = card.y() - scroll;
            if (isInView(y, card.h())) {
                UiDraw.sprite(graphics, theme.card(), card.x(), y, card.w(), card.h());
            }
        }
        for (Line line : lines) {
            int y = line.y() - scroll;
            if (isInView(y, 1)) {
                graphics.fill(line.x(), y, line.x() + line.w(), y + 1, colors.line());
            }
        }
        renderContent(graphics, mouseX, mouseY, scroll);
        Font font = Minecraft.getInstance().font;
        for (Text text : texts) {
            int y = text.y() - scroll;
            if (isInView(y, font.lineHeight)) {
                graphics.text(font, text.text(), text.x(), y, text.color().applyAsInt(colors), colors.textShadow());
            }
        }
    }

    private void endContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.disableScissor();
        if (!scrollable()) {
            return;
        }
        drawScrollbar(graphics, scrollBarX(), getY(), getHeight(), scrollBarY(), scrollerHeight(),
                isOverScrollbar(mouseX, mouseY));
    }

    static void drawScrollbar(
            GuiGraphicsExtractor graphics, int x, int y, int h, int thumbY, int thumbH, boolean hovered) {
        graphics.fill(x, y, x + SCROLLBAR_W, y + h, 0xFF000000);
        graphics.fill(
                x, thumbY, x + SCROLLBAR_W, thumbY + thumbH, hovered ? UiTheme.ON_DARK.textStrong() : UiTheme.ON_DARK.text());
    }

    @Override
    public int scrollbarWidth() {
        return SCROLLBAR_W;
    }

    @Override
    protected int contentHeight() {
        return contentHeight;
    }

    @Override
    public void setScrollAmount(double amount) {
        super.setScrollAmount(amount);
        int scroll = (int) scrollAmount();
        for (Child child : placed) {
            child.widget().setY(child.baseY() - scroll);
        }
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return widgets;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        // Clicking anything else ends typing. First, since a click can rebuild the widgets, and one that still has
        // the focus then gets it back and is scrolled into view.
        GuiEventListener focused = getFocused();
        if (focused != null && !focused.isMouseOver(event.x(), event.y())) {
            setFocused(null);
        }
        if (isOverScrollbar(event.x(), event.y()) && scrollable()) {
            jumpToMouse(event.y());
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Centers the thumb on the mouse, unless it is already on the thumb. */
    private void jumpToMouse(double mouseY) {
        int thumbY = scrollBarY();
        int thumbH = scrollerHeight();
        if (mouseY < thumbY || mouseY >= thumbY + thumbH) {
            double progress = (mouseY - getY() - thumbH / 2.0) / (getHeight() - thumbH);
            setScrollAmount(progress * maxScrollAmount());
        }
    }

    /** Scrolls a widget reached with Tab into view. */
    @Override
    public void setFocused(GuiEventListener listener) {
        if (listener != getFocused()) { // Before 26.4 it would lose the focus for a moment, which ends its drag.
            super.setFocused(listener);
        }
        // Not after a click, which would move what is clicked away from the mouse.
        if (listener instanceof AbstractWidget widget && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            scrollTo(widget.getY(), widget.getHeight());
        }
    }

    /** Scrolls just far enough to show what is at {@code y} right now. */
    public void scrollTo(int y, int height) {
        int above = getY() - y;
        int below = y + height - getBottom();
        if (above > 0) {
            setScrollAmount(scrollAmount() - above);
        } else if (below > 0) {
            setScrollAmount(scrollAmount() + below);
        }
    }

    /** The screen narrates the focused or hovered one of these, instead of this area. */
    @Override
    public Collection<? extends NarratableEntry> getNarratables() {
        return widgets;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {}
}
