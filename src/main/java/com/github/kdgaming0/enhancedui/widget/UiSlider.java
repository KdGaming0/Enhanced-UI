package com.github.kdgaming0.enhancedui.widget;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiText;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Picks a whole number from a large range, and shows it at the right.
 *
 * <p>It does not own its value: it shows what {@code read} gives, except during a drag, so a reset or
 * another selection shows up by itself.
 */
public final class UiSlider extends UiWidget {

    /** What {@code read} gives when several things with different values are edited at once. */
    public static final int MIXED = Integer.MIN_VALUE;

    private static final int HANDLE_W = 6;
    private static final int TRACK_H = 6;
    private static final int NO_MARK = Integer.MIN_VALUE;
    private static final int VALUE_GAP = 5;

    private final int min;
    private final int max;
    private final IntSupplier read;
    private final IntConsumer write;

    /** The text of the value {@link #textFor}, or null before it is first drawn. */
    private UiText shownText;
    private int textFor;
    private int valueW;
    private boolean canBeMixed;
    private IntFunction<Component> valueText = value -> Component.literal(String.valueOf(value));
    private Runnable onDragStart = () -> {};
    private Runnable onDragEnd = () -> {};
    private Runnable onDragCancel = () -> {};
    private int mark = NO_MARK;
    private int step = 1;
    private boolean dragging;
    /** The value under the mouse during a drag. */
    private int dragged;
    private int beforeDrag;

    public UiSlider(
            UiTheme theme,
            int x,
            int y,
            int w,
            int h,
            Component name,
            int min,
            int max,
            IntSupplier read,
            IntConsumer write) {
        super(theme, x, y, w, h, name);
        this.min = min;
        this.max = max;
        this.read = read;
        this.write = write;
        measureValue();
    }

    /** Shows a line at this value, such as at 100% if it can go higher. */
    public UiSlider withMark(int value) {
        mark = value;
        return this;
    }

    /** How far the arrow keys move it. */
    public UiSlider withStep(int step) {
        this.step = step;
        return this;
    }

    /** How the value is written, such as with a percent sign. */
    public UiSlider withValueText(IntFunction<Component> valueText) {
        this.valueText = valueText;
        measureValue();
        return this;
    }

    /** Call this if {@code read} can give {@link #MIXED}. */
    public UiSlider withMixed() {
        canBeMixed = true;
        measureValue();
        return this;
    }

    private void measureValue() {
        valueW = Math.max(font.width(valueText.apply(min)), font.width(valueText.apply(max)));
        if (canBeMixed) {
            valueW = Math.max(valueW, font.width(UiTexts.MIXED));
        }
    }

    private Component textOf(int value) {
        return value == MIXED ? UiTexts.MIXED : valueText.apply(value);
    }

    /** Called around each drag, so that it can be one undo step. */
    public UiSlider withDragListener(Runnable onStart, Runnable onEnd) {
        return withDragListener(onStart, onEnd, onEnd);
    }

    /**
     * {@code onCancel} is called instead of {@code onEnd} if Esc takes the drag back. The old value is already written
     * then, except for {@link #MIXED}, which only the listener can restore.
     */
    public UiSlider withDragListener(Runnable onStart, Runnable onEnd, Runnable onCancel) {
        onDragStart = onStart;
        onDragEnd = onEnd;
        onDragCancel = onCancel;
        return this;
    }

    /** What it shows right now, or {@link #MIXED}. */
    public int shownValue() {
        return dragging ? dragged : read.getAsInt();
    }

    @Override
    protected void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        int shown = shownValue();
        boolean mixed = shown == MIXED;
        int trackY = y + (h - TRACK_H) / 2;
        UiDraw.sprite(graphics, theme.inset(), x, trackY, trackW(), TRACK_H);
        if (shownText == null || textFor != shown) {
            textFor = shown;
            shownText = new UiText(textOf(shown));
        }
        shownText.fit(font, valueW);
        theme.drawText(graphics, font, shownText, x + w - shownText.width(), UiDraw.textY(y, h),
                active ? theme.colors().textStrong() : theme.colors().textFaint());
        if (mark != NO_MARK) {
            int markX = centerOf(mark);
            graphics.fill(markX, trackY - 2, markX + 1, trackY + TRACK_H + 2, theme.colors().textFaint());
        }
        if (!mixed) {
            int handleX = centerOf(shown) - HANDLE_W / 2;
            graphics.fill(x + 2, trackY + 2, Math.max(x + 2, handleX), trackY + TRACK_H - 2,
                    active ? theme.colors().text() : theme.colors().textFaint());
            // Never see-through, or the track would show inside it
            UiDraw.sprite(graphics, theme.popupCard(), handleX, y + 1, HANDLE_W, h - 2);
            if (active && (dragging || isHovered())) {
                UiDraw.sprite(graphics, theme.cardHover(), handleX, y + 1, HANDLE_W, h - 2);
            }
        }
        // A click focuses it as well, since only a focused widget is told about the drag
        if (isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            UiDraw.sprite(graphics, theme.selection, x, y, w, h);
        }
    }

    private int trackW() {
        return getWidth() - valueW - VALUE_GAP;
    }

    /** The middle of the handle at this value. */
    private int centerOf(int value) {
        int room = trackW() - HANDLE_W;
        int clamped = Math.clamp(value, min, max);
        return getX() + HANDLE_W / 2 + (int) Math.round((double) room * (clamped - min) / (max - min));
    }

    private int valueAt(double mouseX) {
        double progress = (mouseX - getX() - HANDLE_W / 2.0) / (trackW() - HANDLE_W);
        return min + (int) Math.round(Math.clamp(progress, 0.0, 1.0) * (max - min));
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        endDrag();
        onDragStart.run();
        beforeDrag = read.getAsInt();
        dragging = true;
        dragged = valueAt(event.x());
        if (dragged != beforeDrag) {
            write.accept(dragged);
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        int value = valueAt(event.x());
        if (dragging && value != dragged) {
            dragged = value;
            write.accept(value);
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        endDrag();
    }

    private void endDrag() {
        if (dragging) {
            dragging = false;
            onDragEnd.run();
        }
    }

    /** Puts back the value from before the drag. */
    @Override
    public boolean cancelDrag() {
        if (!dragging) {
            return false;
        }
        dragging = false;
        if (beforeDrag != MIXED && beforeDrag != dragged) {
            write.accept(beforeDrag);
        }
        onDragCancel.run();
        return true;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) {
            endDrag();
        }
    }

    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || dragging || !(event.isLeft() || event.isRight())) {
            return false;
        }
        int before = read.getAsInt();
        int from = before != MIXED ? before : mark != NO_MARK ? mark : min;
        int value = Math.clamp(from + (event.isLeft() ? -step : step), min, max);
        if (value != before) {
            onDragStart.run();
            write.accept(value);
            onDragEnd.run();
        }
        return true;
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return CommonComponents.optionNameValue(getMessage(), textOf(shownValue()));
    }
}
