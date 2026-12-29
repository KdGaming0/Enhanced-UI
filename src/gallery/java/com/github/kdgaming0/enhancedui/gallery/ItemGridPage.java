package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.THEME;
import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiText;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.layout.UiVirtualList;
import com.github.kdgaming0.enhancedui.widget.UiTextField;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Every item of the game in slots, with search. It has no part of its own: each entry of the {@link UiVirtualList} is
 * one row of slots.
 */
final class ItemGridPage implements FullPage {

    private static final int SLOT = UiTheme.SLOT_SIZE;
    private static final int PADDING = 5;

    private record Entry(ItemStack stack, Component name, String search) {}

    private final GalleryScreen screen;
    private final List<Entry> all = new ArrayList<>();
    UiVirtualList<List<Entry>> list;
    private Entry selected;
    private final UiText shownName = new UiText(UiTexts.NONE);
    private String query = "";
    private int columns;
    private int x;
    private int y;
    private int w;
    private int h;

    ItemGridPage(GalleryScreen screen) {
        this.screen = screen;
        BuiltInRegistries.ITEM.forEach(item -> {
            ItemStack stack = new ItemStack(item);
            if (!stack.isEmpty()) {
                Component name = stack.getHoverName();
                all.add(new Entry(stack, name, name.getString().toLowerCase(Locale.ROOT)));
            }
        });
    }

    Component selectedName() {
        return selected != null ? selected.name() : UiTexts.NONE;
    }

    @Override
    public void build(int cardX, int cardY, int cardW, int cardH) {
        x = cardX;
        y = cardY;
        w = cardW;
        h = cardH;
        int innerX = x + PADDING;
        int innerW = w - 2 * PADDING;
        int top = y + 16;
        UiTextField search = new UiTextField(
                innerX, top, innerW, UiTheme.CONTROL_H, text("Search"), text("Search " + all.size() + " items…"), true);
        search.setValue(query);
        search.setResponder(typed -> {
            query = typed;
            fill();
            list.setScrollAmount(0);
        });
        screen.add("search", search);
        top += UiTheme.CONTROL_H + UiTheme.GAP;
        list = new UiVirtualList<>(innerX, top, innerW + 2, y + h - PADDING - top, SLOT, text("Items"), new Rows());
        columns = list.rowWidth() / SLOT;
        fill();
        screen.addArea(Page.ITEM_GRID.name(), list);
    }

    private void fill() {
        String search = query.trim().toLowerCase(Locale.ROOT);
        List<Entry> found = all.stream().filter(entry -> entry.search().contains(search)).toList();
        List<List<Entry>> rows = new ArrayList<>();
        for (int i = 0; i < found.size(); i += columns) {
            rows.add(found.subList(i, Math.min(i + columns, found.size())));
        }
        list.setEntries(rows);
    }

    @Override
    public void renderBehind(GuiGraphicsExtractor graphics) {
        UiDraw.sprite(graphics, THEME.card(), x, y, w, h);
        int color = THEME.colors().textMuted();
        THEME.drawText(graphics, screen.getFont(), text("Item grid"), x + PADDING + 1, y + PADDING, THEME.colors().text());
        shownName.set(selectedName());
        shownName.fit(screen.getFont(), w / 2);
        THEME.drawText(graphics, screen.getFont(), shownName, x + w - PADDING - 1 - shownName.width(), y + PADDING, color);
        if (list.entries().isEmpty()) {
            THEME.drawText(graphics, screen.getFont(), UiTexts.NOTHING_FOUND, x + PADDING + 1, list.getY() + 3, color);
        }
    }

    private final class Rows implements UiVirtualList.Rows<List<Entry>> {

        @Override
        public void render(GuiGraphicsExtractor graphics, List<Entry> row, int x, int y, int w, int h, boolean hovered,
                int mouseX, int mouseY) {
            // The slots repeat, so a whole row of them is one surface.
            UiDraw.sprite(graphics, THEME.slot(), x, y, row.size() * SLOT, SLOT);
            int hoveredColumn = hovered ? (mouseX - x) / SLOT : -1;
            for (int i = 0; i < row.size(); i++) {
                Entry entry = row.get(i);
                int slotX = x + i * SLOT;
                graphics.item(entry.stack(), slotX + 1, y + 1);
                if (i == hoveredColumn) {
                    graphics.fill(slotX + 1, y + 1, slotX + SLOT - 1, y + SLOT - 1, UiTheme.SLOT_HOVER_FILL);
                    graphics.setTooltipForNextFrame(screen.getFont(), entry.name(), mouseX, mouseY);
                }
                if (entry == selected) {
                    UiDraw.sprite(graphics, THEME.selection, slotX, y, SLOT, SLOT);
                }
            }
        }

        @Override
        public void onPress(List<Entry> row, double x, boolean doubleClick) {
            int column = (int) (x / SLOT);
            if (column < row.size()) {
                selected = row.get(column);
            }
        }

        @Override
        public boolean isSelected(List<Entry> row) {
            return row.contains(selected);
        }

        @Override
        public Component narration(List<Entry> row) {
            return selectedName();
        }
    }
}
