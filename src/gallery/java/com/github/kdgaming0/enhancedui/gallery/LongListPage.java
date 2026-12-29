package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.THEME;
import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.UiTheme.Colors;
import com.github.kdgaming0.enhancedui.layout.UiVirtualList;
import com.github.kdgaming0.enhancedui.widget.UiRowContent;
import com.github.kdgaming0.enhancedui.widget.UiTextField;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/** A list of thousands of entries with search, which only draws the ones in view. */
final class LongListPage implements FullPage {

    static final int ROW_H = 24;
    private static final int ENTRIES = 2000;
    private static final int PADDING = 5;

    /** {@code search} is its name in lower case. */
    record Entry(int number, UiRowContent content, String search) {}

    private final GalleryScreen screen;
    private final List<Entry> entries;
    UiVirtualList<Entry> list;
    int selected = 4;
    private String query = "";
    private int x;
    private int y;
    private int w;
    private int h;

    LongListPage(GalleryScreen screen) {
        this.screen = screen;
        this.entries = IntStream.range(0, ENTRIES).mapToObj(LongListPage::entry).toList();
    }

    private static Entry entry(int number) {
        Item item = Things.ALL.get(number % Things.ALL.size());
        String kind = Things.KINDS.stream().filter(shown -> shown.items().contains(item)).findFirst().orElseThrow().name();
        Component name = text("").append(Things.name(item)).append(" " + number);
        UiRowContent content = new UiRowContent(name)
                .withSlot(Things.graphic(item))
                .withInfo(text("x" + (number % 64 + 1)))
                .withDetail(text(kind), Colors::textMuted, Component.empty());
        return new Entry(number, content, name.getString().toLowerCase(Locale.ROOT));
    }

    @Override
    public void build(int cardX, int cardY, int cardW, int cardH) {
        x = cardX;
        y = cardY;
        w = cardW;
        h = cardH;
        int innerX = x + PADDING;
        int innerW = w - 2 * PADDING;
        int top = y + PADDING;
        screen.add("code", new CodeText(THEME, innerX + 1, top - 2, innerW - 1, "new UiVirtualList<>(x, y, w, h, rowH, name, rows)"));
        top += 12;
        UiTextField search = new UiTextField(
                innerX, top, innerW, UiTheme.CONTROL_H, text("Search"), text("Search " + ENTRIES + " entries…"), true);
        search.setValue(query);
        search.setResponder(typed -> {
            query = typed;
            filter();
            list.setScrollAmount(0);
        });
        screen.add("search", search);
        top += UiTheme.CONTROL_H + UiTheme.GAP;
        list = new UiVirtualList<>(
                innerX, top, innerW + 2, y + h - PADDING - top, ROW_H, text("Entries"), new Rows());
        filter();
        screen.addArea(Page.LONG_LIST.name(), list);
    }

    private void filter() {
        String search = query.trim().toLowerCase(Locale.ROOT);
        list.setEntries(entries.stream().filter(entry -> entry.search().contains(search)).toList());
    }

    @Override
    public void renderBehind(GuiGraphicsExtractor graphics) {
        UiDraw.sprite(graphics, THEME.card(), x, y, w, h);
        if (list.entries().isEmpty()) {
            THEME.drawText(graphics, screen.getFont(), UiTexts.NOTHING_FOUND, x + PADDING + 1, list.getY() + 3,
                    THEME.colors().textMuted());
        }
    }

    private final class Rows implements UiVirtualList.Rows<Entry> {

        private final Font font = screen.getFont();

        @Override
        public void render(GuiGraphicsExtractor graphics, Entry entry, int x, int y, int w, int h, boolean hovered,
                int mouseX, int mouseY) {
            entry.content().render(graphics, THEME, font, x, y, w, h, hovered, isSelected(entry));
        }

        @Override
        public void onPress(Entry entry, double x, boolean doubleClick) {
            screen.edit(() -> selected = entry.number());
        }

        @Override
        public boolean isSelected(Entry entry) {
            return entry.number() == selected;
        }

        @Override
        public Component narration(Entry entry) {
            return entry.content().name();
        }
    }
}
