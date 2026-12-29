package com.github.kdgaming0.enhancedui.dialog;

import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.UiTheme.Colors;
import com.github.kdgaming0.enhancedui.layout.UiScrollArea;
import com.github.kdgaming0.enhancedui.widget.UiRow;
import com.github.kdgaming0.enhancedui.widget.UiRowContent;
import com.github.kdgaming0.enhancedui.widget.UiTextField;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Dialog with a list that can be searched. For simply choosing one thing, use {@link UiPicker}. */
public abstract class UiSearchDialog extends UiDialog {

    private static final int MAX_W = 240;
    private static final int LIST_H = 166;
    private static final int GROUP_H = 13;
    private static final String LIST = "list";

    private final Component searchHint;
    private UiScrollArea list;
    private int listX;
    private int listY;
    private int listW;
    private int listH;
    private int rowY;
    protected String query = "";

    protected UiSearchDialog(UiTheme theme, Component title, Screen parent, Component searchHint) {
        super(theme, title, parent, MAX_W);
        this.searchHint = searchHint;
    }

    /**
     * Adds everything that {@link #matches}, with {@link #addGroup}, {@link #addRow} and {@link #addHint}. Without
     * any, the list says that nothing was found.
     */
    protected abstract void addRows();

    /** Whether this contains what is searched for. Everything does while the search is empty. */
    protected final boolean matches(Component name) {
        return name.getString().toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT));
    }

    /** Width to keep free beside the search field, for {@link #addSearchControls}. */
    protected int searchControlsWidth() {
        return 0;
    }

    protected void addSearchControls(int x, int y) {}

    protected int maxQueryLength() {
        return 128;
    }

    /** After {@link #query} changed, which the list usually depends on. */
    protected void onTyped() {
        rebuildList(false);
    }

    @Override
    protected int contentHeight(int w) {
        return UiTheme.CONTROL_H + UiTheme.GAP + LIST_H;
    }

    @Override
    protected void buildContent(int x, int y, int w, int h) {
        int extraW = searchControlsWidth();
        UiTextField field = new UiTextField(
                x, y, w - (extraW > 0 ? extraW + UiTheme.GAP : 0), UiTheme.CONTROL_H, searchHint, searchHint, true);
        field.setMaxLength(maxQueryLength());
        field.setValue(query);
        field.setResponder(value -> {
            query = value;
            onTyped();
        });
        add("search", field);
        addSearchControls(x + w - extraW, y);
        listX = x;
        listY = y + UiTheme.CONTROL_H + UiTheme.GAP;
        listW = w;
        listH = h - UiTheme.CONTROL_H - UiTheme.GAP;
        list = null;
        rebuildList(false);
        setInitialFocus(field);
    }

    /** Call this after changing what the list shows. */
    protected final void rebuildList(boolean keepScroll) {
        double scroll = keepScroll && list != null ? list.scrollAmount() : 0;
        int focusedRow = list != null ? list.children().indexOf(focusedWidget()) : -1;
        if (list != null) {
            removeWidget(list);
        }
        list = new UiScrollArea(theme(), listX, listY, listW, listH, title);
        rowY = listY;
        addRows();
        if (rowY == listY) {
            addHint(UiTexts.NOTHING_FOUND);
        }
        list.setContentHeight(rowY - listY);
        addArea(LIST, list);
        list.setScrollAmount(scroll);
        if (focusedRow >= 0) { // Or else the next Enter would confirm the dialog.
            focusRow(keepScroll ? focusedRow : 0);
        }
        updateConfirm();
    }

    /** The last one if there are fewer now. */
    private void focusRow(int index) {
        int last = list.children().size() - 1;
        if (last >= 0 && list.children().get(Math.min(index, last)) instanceof AbstractWidget row) {
            focus(row);
        }
    }

    private int rowWidth() {
        return listW - UiScrollArea.SCROLLBAR_W - UiTheme.GAP;
    }

    protected final void addGroup(Component name) {
        list.addText(name.getVisualOrderText(), listX + 1, rowY + 3, Colors::textMuted);
        rowY += GROUP_H;
    }

    /** {@code onPress} gets whether it was a double click. */
    protected final UiRow addRow(UiRowContent content, Consumer<Boolean> onPress) {
        return addToList(new UiRow(theme(), listX, rowY, rowWidth(), content, onPress));
    }

    /** Adds any other widget to the list, made with {@code nextY()}. */
    protected final <T extends AbstractWidget> T addToList(T widget) {
        rowY += widget.getHeight() + 1;
        return list.add(widget);
    }

    protected final int nextY() {
        return rowY;
    }

    protected final void addGap() {
        rowY += UiTheme.GAP;
    }

    protected final void addHint(Component text) {
        rowY += 3;
        for (FormattedCharSequence line : font.split(text, rowWidth() - 2)) {
            list.addText(line, listX + 1, rowY, Colors::textMuted);
            rowY += 10;
        }
        rowY += UiTheme.GAP;
    }

    protected final void scrollTo(AbstractWidget row) {
        list.setScrollAmount(row.getY() + list.scrollAmount() - listY - (listH - row.getHeight()) / 2.0);
    }
}
