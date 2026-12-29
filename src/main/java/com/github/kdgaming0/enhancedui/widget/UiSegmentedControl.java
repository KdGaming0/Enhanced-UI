package com.github.kdgaming0.enhancedui.widget;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiText;
import com.github.kdgaming0.enhancedui.UiTheme;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A row of 2–5 options with exactly one selected, which looks pressed in. */
public final class UiSegmentedControl extends UiWidget {

    /** One option. {@code tooltip} may be null. {@code dimmed} is for options that have nothing set. */
    public record Segment(Component text, Component tooltip, boolean dimmed) {

        public Segment(Component text) {
            this(text, null, false);
        }
    }

    /** What a text needs around it to be shown in full. */
    private static final int TEXT_SPACE = 4;

    private final List<Segment> segments;
    private final List<UiText> texts;
    private final IntConsumer onSelect;
    /** Where each segment starts, and the end of the last one, relative to this widget. */
    private final int[] edges;
    private int selected;
    private int tooltipSegment = -1;

    public UiSegmentedControl(
            UiTheme theme,
            int x,
            int y,
            int w,
            int h,
            Component name,
            List<Segment> segments,
            int selected,
            IntConsumer onSelect) {
        super(theme, x, y, w, h, name);
        this.segments = List.copyOf(segments);
        this.texts = this.segments.stream().map(segment -> new UiText(segment.text())).toList();
        this.selected = selected;
        this.onSelect = onSelect;
        this.edges = edges(this.segments.stream().mapToInt(segment -> font.width(segment.text())).toArray(), w);
    }

    /** Shows another option as selected, without calling the listener. */
    public void setSelected(int index) {
        selected = index;
    }

    /**
     * Segments share the space left over after their text, so longer names get wider segments. If there is not enough
     * for all, only the longest ones get less.
     */
    static int[] edges(int[] textWidths, int width) {
        int count = textWidths.length;
        int[] wanted = Arrays.stream(textWidths).map(text -> text + TEXT_SPACE).toArray();
        int most = mostPerSegment(wanted, width);
        int spare = width - Arrays.stream(wanted).map(w -> Math.min(w, most)).sum();
        int[] result = new int[count + 1];
        int soFar = 0;
        for (int i = 0; i < count; i++) {
            soFar += Math.min(wanted[i], most);
            result[i + 1] = soFar + spare * (i + 1) / count;
        }
        return result;
    }

    /** How wide a segment can be so that all fit. */
    private static int mostPerSegment(int[] wanted, int width) {
        int[] shortestFirst = Arrays.stream(wanted).sorted().toArray();
        int left = width;
        for (int i = 0; i < shortestFirst.length; i++) {
            int share = left / (shortestFirst.length - i);
            if (shortestFirst[i] > share) {
                return share;
            }
            left -= shortestFirst[i];
        }
        return width;
    }

    @Override
    protected void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int y = getY();
        int h = getHeight();
        int hovered = active && isHovered() ? segmentAt(mouseX) : -1;
        updateTooltip(hovered);

        for (int i = 0; i < segments.size(); i++) {
            int x = getX() + edges[i];
            int w = edges[i + 1] - edges[i];
            Segment segment = segments.get(i);
            UiDraw.sprite(graphics, i == selected ? theme.inset() : theme.card(), x, y, w, h);
            int color = segment.dimmed() || !active ? theme.colors().textFaint() : theme.colors().text();
            if (i == selected && active) {
                color = theme.colors().textSelected();
            } else if (i == hovered) {
                UiDraw.sprite(graphics, theme.cardHover(), x, y, w, h);
                color = theme.colors().textStrong();
            }
            theme.drawCenteredText(graphics, font, texts.get(i), x + 1, y, w - 2, h, color);
        }
        if (isFocused()) {
            UiDraw.sprite(graphics, theme.selection, getX(), y, getWidth(), h);
        }
    }

    private void updateTooltip(int hovered) {
        if (hovered == tooltipSegment) {
            return;
        }
        tooltipSegment = hovered;
        Component text = hovered >= 0 ? segments.get(hovered).tooltip() : null;
        setTooltip(text != null ? Tooltip.create(text) : null);
    }

    private int segmentAt(double mouseX) {
        for (int i = 0; i < segments.size() - 1; i++) {
            if (mouseX < getX() + edges[i + 1]) {
                return i;
            }
        }
        return segments.size() - 1;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        select(segmentAt(event.x()));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || !(event.isLeft() || event.isRight())) {
            return false;
        }
        select(Math.clamp(selected + (event.isLeft() ? -1 : 1), 0, segments.size() - 1));
        return true;
    }

    private void select(int index) {
        if (index != selected) {
            selected = index;
            onSelect.accept(index);
        }
    }
}
