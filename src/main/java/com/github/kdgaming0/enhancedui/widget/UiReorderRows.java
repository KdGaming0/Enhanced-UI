package com.github.kdgaming0.enhancedui.widget;

import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.layout.UiScrollArea;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * List entries that can be dragged into another order, or moved with Alt and the arrow keys. It shows the new order by
 * itself, and reports a move once the mouse is released, so a whole drag is one change. A preview beside the list can
 * follow the drag with {@link Listener#onDrag}.
 */
public final class UiReorderRows extends UiWidget {

    public interface Listener {

        /** The entry at {@code from} is now at {@code to}. See {@link #moved}. */
        void onMove(int from, int to);

        /**
         * The entry from {@code from} is at {@code to} for now, while it is still being dragged. This is only for showing
         * it elsewhere too, so do not save it or rebuild the widgets. {@code to} is {@code from} again when the entry is
         * back at its place, also after Esc. Otherwise {@link #onMove} follows, which is all that the keyboard calls.
         */
        default void onDrag(int from, int to) {}

        /** An entry was clicked without dragging it. */
        default void onPress(int index) {}
    }

    private static final int GRIP_W = 10;
    /** How far the mouse has to move for a click to become a drag. */
    private static final int DRAG_DISTANCE = 4;
    /** This close to the end of the area, a drag scrolls it, by up to this many pixels per second. */
    private static final int SCROLL_EDGE = 24;
    private static final int SCROLL_SPEED = 400;
    private static final int NONE = -1;

    /** In the order they are shown, also during a drag. */
    private final List<UiRowContent> rows;
    private final UiScrollArea area;
    private final Listener listener;
    private final int rowH;
    private int selected = NONE;
    /** What the keyboard uses. */
    private int current;

    /** Where the pressed entry was and where it is now. */
    private int from = NONE;
    private int at;
    private double pressedY;
    private boolean dragging;
    private long lastFrame;

    /** {@code area} is what scrolls this, or null. All entries get the height of the highest one. */
    public UiReorderRows(
            UiTheme theme, int x, int y, int w, Component name, List<UiRowContent> rows, UiScrollArea area,
            Listener listener) {
        super(theme, x, y, w, rows.size() * heightOf(rows), name);
        this.rows = new ArrayList<>(rows);
        this.area = area;
        this.listener = listener;
        this.rowH = heightOf(rows);
    }

    private static int heightOf(List<UiRowContent> rows) {
        return rows.stream().mapToInt(UiRowContent::height).max().orElse(UiTheme.CONTROL_H);
    }

    /** A copy of a list with one entry at another place, for {@link Listener#onMove}. */
    public static <T> List<T> moved(List<T> list, int from, int to) {
        List<T> result = new ArrayList<>(list);
        result.add(to, result.remove(from));
        return List.copyOf(result);
    }

    /** Makes the name of this entry gold. -1 for none. */
    public UiReorderRows setSelected(int index) {
        selected = index;
        current = Math.max(0, index);
        return this;
    }

    // ── Drawing ────────────────────────────────────────────────────────────────

    @Override
    protected void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (dragging) {
            scrollAtEdge(mouseY);
            moveTo(rowAt(mouseY));
        }
        boolean keyboard = isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
        int marked = dragging ? at : keyboard ? current : active && isHovered() ? rowAt(mouseY) : NONE;
        UiTheme.Colors colors = theme.colors();
        int x = getX();
        for (int i = 0; i < rows.size(); i++) {
            int y = getY() + i * rowH;
            if (area != null && !area.isInView(y, rowH)) {
                continue;
            }
            boolean isMarked = i == marked;
            if (isMarked) {
                graphics.fill(x, y, x + GRIP_W, y + rowH, colors.hoverFill());
            }
            int gripY = y + rowH / 2 - 2;
            int gripColor = isMarked ? colors.text() : colors.textFaint();
            graphics.fill(x + 3, gripY, x + 9, gripY + 1, gripColor);
            graphics.fill(x + 3, gripY + 3, x + 9, gripY + 4, gripColor);
            rows.get(i).render(graphics, theme, font, x + GRIP_W, y, getWidth() - GRIP_W, rowH, isMarked,
                    dragging ? i == at : i == selected);
        }
    }

    private int rowAt(double mouseY) {
        return Math.clamp((long) Math.floor((mouseY - getY()) / rowH), 0, Math.max(0, rows.size() - 1));
    }

    private void scrollAtEdge(int mouseY) {
        long now = System.nanoTime();
        double seconds = (now - lastFrame) / 1e9;
        lastFrame = now;
        if (area == null) {
            return;
        }
        int above = area.getY() + SCROLL_EDGE - mouseY;
        int below = mouseY - (area.getBottom() - SCROLL_EDGE);
        double speed = 0;
        if (above > 0 && getY() < area.getY()) {
            speed = -above;
        } else if (below > 0 && getBottom() > area.getBottom()) {
            speed = below;
        }
        if (speed != 0) {
            area.setScrollAmount(area.scrollAmount() + Math.clamp(speed / SCROLL_EDGE, -1, 1) * SCROLL_SPEED * seconds);
        }
    }

    // ── Moving ─────────────────────────────────────────────────────────────────

    private void moveTo(int index) {
        if (index != at) {
            rows.add(index, rows.remove(at));
            at = index;
            listener.onDrag(from, index);
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        cancelDrag();
        if (!rows.isEmpty()) {
            from = at = current = rowAt(event.y());
            pressedY = event.y();
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        if (from != NONE && !dragging && Math.abs(event.y() - pressedY) >= DRAG_DISTANCE) {
            dragging = true;
            lastFrame = System.nanoTime();
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        if (from == NONE) {
            return;
        }
        if (dragging) {
            moveTo(rowAt(event.y()));
        }
        int start = from;
        boolean wasDragged = dragging;
        from = NONE; // First, since the listener can rebuild the widgets.
        dragging = false;
        if (!wasDragged) {
            listener.onPress(start);
        } else if (at != start) {
            finishMove(start, at);
        }
    }

    private void finishMove(int start, int end) {
        current = end;
        if (selected != NONE) {
            selected = selected == start ? end
                    : selected > start && selected <= end ? selected - 1
                    : selected < start && selected >= end ? selected + 1
                    : selected;
        }
        listener.onMove(start, end);
    }

    /** Puts the entry back where it was. */
    @Override
    public boolean cancelDrag() {
        boolean wasDragging = dragging;
        if (wasDragging) {
            moveTo(from);
        }
        dragging = false;
        from = NONE;
        return wasDragging;
    }

    // ── Keyboard ───────────────────────────────────────────────────────────────

    /** Stays at the same entry, also if that is at another place now, such as after Undo. */
    @Override
    public void continueFrom(UiWidget old) {
        if (!(old instanceof UiReorderRows before) || before.rows.isEmpty() || rows.isEmpty()) {
            return;
        }
        Component name = before.rows.get(before.current).name();
        current = Math.min(before.current, rows.size() - 1);
        if (!rows.get(current).name().equals(name)) {
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).name().equals(name)) {
                    current = i;
                    break;
                }
            }
        }
        if (area != null && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            area.scrollTo(getY() + current * rowH, rowH);
        }
    }

    /** Only a focused widget is told about a drag. */
    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return true;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) {
            cancelDrag();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || dragging || rows.isEmpty()) {
            return false;
        }
        if (!event.isUp() && !event.isDown()) {
            return pressWithKey(event, () -> listener.onPress(current));
        }
        int next = current + (event.isUp() ? -1 : 1);
        if (next < 0 || next >= rows.size()) {
            return event.hasAltDown(); // Without it, the arrow keys go on to the next control.
        }
        int start = current;
        current = next;
        if (area != null) {
            area.scrollTo(getY() + next * rowH, rowH);
        }
        if (event.hasAltDown()) {
            rows.add(next, rows.remove(start));
            finishMove(start, next);
        }
        return true;
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return rows.isEmpty()
                ? getMessage().copy()
                : CommonComponents.optionNameValue(getMessage(), rows.get(current).name());
    }
}
