package com.github.kdgaming0.enhancedui.layout;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiScreen;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.UiTheme.Colors;
import com.github.kdgaming0.enhancedui.popup.UiPopupMenu.Item;
import com.github.kdgaming0.enhancedui.widget.UiButton;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import com.github.kdgaming0.enhancedui.widget.UiReorderRows;
import com.github.kdgaming0.enhancedui.widget.UiRow;
import com.github.kdgaming0.enhancedui.widget.UiRowContent;
import com.github.kdgaming0.enhancedui.widget.UiSegmentedControl;
import com.github.kdgaming0.enhancedui.widget.UiSegmentedControl.Segment;
import com.github.kdgaming0.enhancedui.widget.UiSlider;
import com.github.kdgaming0.enhancedui.widget.UiStepper;
import com.github.kdgaming0.enhancedui.widget.UiTextField;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Fills a {@link UiScrollArea} with cards from top to bottom, as wide as the area. Most rows in a card have a
 * label on the left and a control on the right; {@link #nextRow()} moves on to the next one. The {@code tip} of a
 * control is its key in {@link UiScreen#tip}, and lets it keep the keyboard focus after a rebuild.
 */
public final class UiSidebar {

    /** What cards leave free at the right, for the scrollbar of the area. */
    public static final int SCROLLBAR_SPACE = UiScrollArea.SCROLLBAR_W + 2;
    /** The usual width of an area with settings. */
    public static final int DEFAULT_W = 210 + SCROLLBAR_SPACE;
    public static final int CONTROL_H = UiTheme.CONTROL_H;

    private static final int PADDING = 5;
    private static final int LABEL_W = 50;
    private static final int TITLE_H = 16;
    private static final int TOGGLE_W = 28;

    /** Where controls start, and how wide a row of them is. */
    public final int x;
    public final int w;
    public int y;

    private int cardTop;
    /** Where the controls of the current card start. */
    private int labelW = LABEL_W;

    private final UiScreen screen;
    private final UiScrollArea area;
    private final Font font;

    public UiSidebar(UiScreen screen, UiScrollArea area) {
        this.screen = screen;
        this.area = area;
        this.font = screen.getFont();
        this.x = area.getX() + PADDING;
        this.w = area.getWidth() - SCROLLBAR_SPACE - 2 * PADDING;
        this.y = area.getY() + 2;
    }

    public int controlX() {
        return x + labelW;
    }

    public int controlW() {
        return w - labelW;
    }

    public void nextRow() {
        nextRow(CONTROL_H);
    }

    public void nextRow(int height) {
        y += height + UiTheme.GAP;
    }

    /** Call this last, so the sidebar knows how far it can scroll. */
    public void finish() {
        area.setContentHeight(y - area.getY() + UiTheme.GAP);
    }

    // ── Cards & text ───────────────────────────────────────────────────────────

    public void beginCard() {
        startCard();
        y += PADDING;
    }

    private void startCard() {
        cardTop = y;
        labelW = LABEL_W;
        screen.controls().beginCard();
    }

    /** {@code info} is shown at the right end of the title. */
    public void beginCard(Component title, Component info) {
        startCard();
        int infoX = x + w - 1 - font.width(info);
        Component shownTitle = UiDraw.fitText(font, title, infoX - x - 1 - UiTheme.GAP);
        area.addText(shownTitle.getVisualOrderText(), x + 1, y + PADDING, Colors::text);
        area.addText(info.getVisualOrderText(), infoX, y + PADDING, Colors::textMuted);
        y += TITLE_H;
    }

    /** Makes room for longer labels in the current card. Call this before adding its rows. */
    public void setLabelWidth(int width) {
        labelW = width;
    }

    public void endCard() {
        int height = y - cardTop + PADDING - UiTheme.GAP;
        area.addCard(area.getX(), cardTop, area.getWidth() - SCROLLBAR_SPACE, height);
        y = cardTop + height + UiTheme.GAP;
    }

    public void label(Component text) {
        labelAt(text, x + 1);
    }

    /** A label centered beside a control taller than usual. */
    public void label(Component text, int rowHeight) {
        area.addText(text.getVisualOrderText(), x + 1, UiDraw.textY(y, rowHeight), Colors::text);
    }

    public void labelAt(Component text, int labelX) {
        area.addText(text.getVisualOrderText(), labelX, UiDraw.textY(y, CONTROL_H), Colors::text);
    }

    /** Cuts the text if it is wider than {@code maxWidth}. */
    public void labelAt(Component text, int labelX, int maxWidth) {
        labelAt(UiDraw.fitText(font, text, maxWidth), labelX);
    }

    public void paragraph(Component text) {
        for (FormattedCharSequence line : font.split(text, w - 2)) {
            area.addText(line, x + 1, y, Colors::textMuted);
            y += 10;
        }
        y += UiTheme.GAP;
    }

    /** A heading within a card, with a line explaining it. */
    public void group(Component title, Component explanation) {
        area.addText(title.getVisualOrderText(), x + 1, y, Colors::text);
        area.addText(explanation.getVisualOrderText(), x + 1, y + 10, Colors::textMuted);
        y += 21;
    }

    public void divider() {
        area.addLine(x, y, w);
        y += 1 + UiTheme.GAP + 1;
    }

    // ── Controls ───────────────────────────────────────────────────────────────

    public <T extends AbstractWidget> T add(String key, T widget) {
        screen.controls().add(key, widget);
        return area.add(widget);
    }

    public UiButton button(Variant variant, Component text, int buttonX, int width, String tip, Runnable onPress) {
        return addWithTip(tip, new UiButton(screen.theme(), variant, buttonX, y, width, CONTROL_H, text, onPress));
    }

    /** A square button showing an icon from the theme; {@code name} is narrated. */
    public UiButton iconButton(Variant variant, String icon, Component name, int buttonX, String tip, Runnable onPress) {
        return button(variant, name, buttonX, CONTROL_H, tip, onPress)
                .withIcon(screen.theme().icon(icon));
    }

    /** Width of a button that fits its text. */
    public int widthFor(Component text) {
        return UiButton.widthFor(font, text);
    }

    public UiButton dropdown(Component current, String tip, Supplier<List<Item>> items) {
        return dropdown(current, tip, controlW(), items);
    }

    /** Looks like a dropdown, but opens a screen to choose from. */
    public void picker(Component current, String tip, Runnable open) {
        button(Variant.NEUTRAL, current, controlX(), controlW(), tip, open).asDropdown();
    }

    public UiButton dropdown(Component current, String tip, int width, Supplier<List<Item>> items) {
        return dropdown(current, controlX(), width, tip, items);
    }

    public UiButton dropdown(Component current, int buttonX, int width, String tip, Supplier<List<Item>> items) {
        return opener(current, buttonX, width, tip, button -> screen.openMenu(button, items.get()));
    }

    /** For choosing several things. {@code summary} says how many or which ones are chosen now. */
    public UiButton checklist(Component summary, int buttonX, int width, String tip, Supplier<List<Item>> items) {
        return opener(summary, buttonX, width, tip, button -> screen.openChecklist(button, items));
    }

    /** {@code open} gets this button, which the popup is placed at. */
    private UiButton opener(Component text, int buttonX, int width, String tip, Consumer<UiButton> open) {
        UiButton[] button = new UiButton[1];
        button[0] = button(Variant.NEUTRAL, text, buttonX, width, tip, () -> open.accept(button[0]));
        return button[0].asDropdown();
    }

    public void segments(
            String key,
            Component name,
            int segmentsX,
            int width,
            List<Segment> segments,
            int selected,
            IntConsumer pick) {
        add(key, new UiSegmentedControl(
                screen.theme(), segmentsX, y, width, CONTROL_H, name, segments, selected, index -> screen.edit(() -> pick.accept(index))));
    }

    /** A button that opens the color picker. {@code preview} is called for every change made there. */
    public void color(int value, IntConsumer preview) {
        color(value, controlX(), controlW(), "color", preview);
    }

    public void color(int value, int buttonX, int width, String tip, IntConsumer preview) {
        color(value, false, buttonX, width, tip, preview);
    }

    /** {@code withOpacity} also lets the user choose how see-through the color is. */
    public void color(int value, boolean withOpacity, int buttonX, int width, String tip, IntConsumer preview) {
        opener(Component.empty(), buttonX, width, tip,
                button -> screen.openColorPicker(button, value, withOpacity, preview)).withColor(value, withOpacity);
    }

    /** Says On or Off. {@code onToggle} gets the new value, and the result is shown. */
    public UiButton toggle(boolean on, String tip, Consumer<Boolean> onToggle) {
        UiButton button = button(Variant.NEUTRAL, on ? UiTexts.ON : UiTexts.OFF,
                controlX(), Math.max(TOGGLE_W, widthFor(UiTexts.OFF)), tip,
                () -> screen.edit(() -> onToggle.accept(!on)));
        button.setSwitchedOn(on);
        return button;
    }

    /** {@code width} is with the number. A whole drag is one undo step, for which {@code write} replaces the current state. */
    public UiSlider slider(
            Component name, int sliderX, int width, int min, int max, String tip, IntSupplier read, IntConsumer write) {
        UiSlider slider = addWithTip(tip, new UiSlider(
                screen.theme(), sliderX, y, width, CONTROL_H, name, min, max, read, write));
        return slider.withDragListener(screen::beginLive, () -> screen.endLive(true), () -> screen.endLive(false));
    }

    /** A list entry as wide as the card, directly below the one before it. Call {@link #endRows} after the last. */
    public UiRow row(String key, UiRowContent content, Consumer<Boolean> onPress) {
        UiRow row = add(key, new UiRow(screen.theme(), x, y, w, content, onPress));
        y += row.getHeight();
        return row;
    }

    /** Entries that can be dragged into another order. Call {@link #endRows} after it. */
    public UiReorderRows reorderRows(
            String key, Component name, List<UiRowContent> rows, UiReorderRows.Listener listener) {
        UiReorderRows list = add(key, new UiReorderRows(screen.theme(), x, y, w, name, rows, area, listener));
        y += list.getHeight();
        return list;
    }

    public void endRows() {
        y += UiTheme.GAP;
    }

    public UiStepper stepper(
            Component name, int stepperX, int value, int min, int max, int step, String tip, IntConsumer onChange) {
        return addWithTip(tip, new UiStepper(
                screen.theme(), stepperX, y, 50, CONTROL_H, name, value, min, max, step, onChange));
    }

    public UiTextField field(
            Component name,
            int fieldX,
            int width,
            Component placeholder,
            int maxLength,
            String value,
            String tip,
            Consumer<String> onEdit) {
        UiTextField field = new UiTextField(
                fieldX, y, width, CONTROL_H, name, placeholder, false);
        field.setMaxLength(maxLength);
        field.setValue(value);
        field.setResponder(onEdit);
        return addWithTip(tip, field);
    }

    /** Like {@link #add}, with the tooltip from {@link UiScreen#tip}. */
    private <T extends AbstractWidget> T addWithTip(String key, T widget) {
        Component tip = screen.tip(key);
        if (tip != null) {
            widget.setTooltip(Tooltip.create(tip));
        }
        return add(key, widget);
    }
}
