package com.github.kdgaming0.enhancedui.layout;

import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.widget.UiWidget;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

/**
 * Scrolling list for hundreds or thousands of entries of the same height. Entries are not widgets: only the
 * ones in view are drawn, through {@link Rows}, so a long list costs no more than a short one. For a few
 * entries, or ones with controls in them, use a {@link UiScrollArea}.
 */
public final class UiVirtualList<T> extends AbstractScrollArea {

    /** Draws the entries and handles clicks on them. */
    public interface Rows<T> {

        /** {@code mouseX} and {@code mouseY} are only of use while {@code hovered}. */
        void render(
                GuiGraphicsExtractor graphics, T entry, int x, int y, int w, int h, boolean hovered, int mouseX, int mouseY);

        /** {@code x} is relative to the entry. Also called for Enter, with an {@code x} of 0. */
        void onPress(T entry, double x, boolean doubleClick);

        /** The entry the arrow keys start from. */
        boolean isSelected(T entry);

        Component narration(T entry);
    }

    private static final int SCROLL_ROWS = 2;

    private final int rowH;
    private final Rows<T> rows;
    private List<T> entries = List.of();

    public UiVirtualList(int x, int y, int w, int h, int rowH, Component name, Rows<T> rows) {
        super(x, y, w, h, name, defaultSettings(rowH * SCROLL_ROWS));
        this.rowH = rowH;
        this.rows = rows;
    }

    /** Keeps the scroll position as far as there are enough entries. */
    public void setEntries(List<T> entries) {
        this.entries = List.copyOf(entries);
        refreshScrollAmount();
    }

    public List<T> entries() {
        return entries;
    }

    /** How wide entries are: beside the scrollbar, whether or not it is needed right now. */
    public int rowWidth() {
        return getWidth() - UiScrollArea.SCROLLBAR_W - UiTheme.GAP;
    }

    //? if >=26.4 {
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        render(graphics, graphics.mouseX(), graphics.mouseY());
    }
    //?} else {
    /*@Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        render(graphics, mouseX, mouseY);
    }
    *///?}

    private void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // The game compares each element with all earlier ones in its stratum, so start a new one.
        graphics.nextStratum();
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        int scroll = (int) scrollAmount();
        int end = Math.min(entries.size(), (scroll + getHeight() - 1) / rowH + 1);
        int hovered = isHovered() ? indexAt(mouseX, mouseY) : -1;
        for (int i = scroll / rowH; i < end; i++) {
            int y = getY() + i * rowH - scroll;
            rows.render(graphics, entries.get(i), getX(), y, rowWidth(), rowH, i == hovered, mouseX, mouseY);
        }
        graphics.disableScissor();
        if (scrollable()) {
            UiScrollArea.drawScrollbar(graphics, scrollBarX(), getY(), getHeight(), scrollBarY(), scrollerHeight(),
                    isOverScrollbar(mouseX, mouseY));
        }
    }

    /** -1 if there is no entry there. */
    private int indexAt(double mouseX, double mouseY) {
        if (mouseX < getX() || mouseX >= getX() + rowWidth() || mouseY < getY() || mouseY >= getBottom()) {
            return -1;
        }
        int index = (int) ((mouseY - getY() + (int) scrollAmount()) / rowH);
        return index < entries.size() ? index : -1;
    }

    @Override
    protected int contentHeight() {
        return entries.size() * rowH;
    }

    @Override
    public int scrollbarWidth() {
        return UiScrollArea.SCROLLBAR_W;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!isActive() || !isValidClickButton(event.buttonInfo()) || !isMouseOver(event.x(), event.y())) {
            return false;
        }
        if (updateScrolling(event)) {
            return true;
        }
        int index = indexAt(event.x(), event.y());
        if (index < 0) {
            return false;
        }
        UiWidget.playClickSound();
        rows.onPress(entries.get(index), event.x() - getX(), doubleClick);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || entries.isEmpty()) {
            return false;
        }
        int selected = selectedIndex();
        if (event.isUp() || event.isDown()) {
            int next = selected < 0 ? 0 : Math.clamp(selected + (event.isUp() ? -1 : 1), 0, entries.size() - 1);
            scrollTo(next); // First, since a press can replace this list with one that keeps its position.
            if (next != selected) {
                rows.onPress(entries.get(next), 0, false);
            }
            return true;
        }
        if (event.isSelection() && selected >= 0) {
            rows.onPress(entries.get(selected), 0, true);
            return true;
        }
        return false;
    }

    private int selectedIndex() {
        for (int i = 0; i < entries.size(); i++) {
            if (rows.isSelected(entries.get(i))) {
                return i;
            }
        }
        return -1;
    }

    /** Scrolls just far enough to show this entry. */
    public void scrollTo(int index) {
        int top = index * rowH;
        if (top < scrollAmount()) {
            setScrollAmount(top);
        } else if (top + rowH > scrollAmount() + getHeight()) {
            setScrollAmount(top + rowH - getHeight());
        }
    }

    /** Clicks on entries make their own sound. */
    @Override
    public void playDownSound(SoundManager soundManager) {}

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        int selected = selectedIndex();
        output.add(NarratedElementType.TITLE, selected < 0 ? getMessage() : rows.narration(entries.get(selected)));
    }
}
