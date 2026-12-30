package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiTheme.Colors;
import com.github.kdgaming0.enhancedui.widget.UiReorderRows;
import com.github.kdgaming0.enhancedui.widget.UiRow;
import com.github.kdgaming0.enhancedui.widget.UiRowContent;
import java.util.List;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.world.item.Items;

/** What a list entry can show. The code of each is at its right end, where a mod shows information. */
final class RowsPage {

    static final List<String> ORDER = List.of("First", "Second", "Third", "Fourth", "Fifth");
    /** What the row below the list that can be reordered says. */
    static String shownFirst = "";

    private RowsPage() {}

    static void build(GalleryCards c) {
        c.begin("One line");
        row(c, "Only a name", "new UiRowContent(name)", new UiRowContent(text("Only a name")));
        row(c, "In a slot", ".withSlot(UiGraphic.of(item))",
                new UiRowContent(text("In a slot")).withSlot(Things.graphic(Items.DIAMOND_SWORD)));
        row(c, "With a picture", ".withPicture(UiGraphic.of(item))",
                new UiRowContent(text("With a picture")).withPicture(Things.graphic(Items.COMPASS)));
        boolean ticked = c.screen.get("ticked", true);
        row(c, "row-check", ".withCheckBox()", new UiRowContent(text("With a check box")).withCheckBox(), ticked,
                () -> c.screen.set("ticked", !ticked));
        row(c, "Add something", ".asAdd()", new UiRowContent(text("Add something")).asAdd());
        c.cards.endRows();
        c.end();

        c.begin("Information at the right");
        c.cards.row("info", new UiRowContent(text("Grey, for most things")).withInfo(text("12 items")), _ -> {});
        c.cards.row("info-color", new UiRowContent(text("In another color"))
                .withInfo(text("Missing"), Colors::danger), _ -> {});
        c.cards.endRows();
        c.code(".withInfo(text)");
        c.code(".withInfo(text, Colors::danger)");
        c.end();

        c.begin("Two lines");
        c.cards.row("detail", new UiRowContent(text("Diamond sword")).withSlot(Things.graphic(Items.DIAMOND_SWORD))
                .withInfo(text("2 min ago")).withDetail(text("Tools"), Colors::textMuted, text("x1")), _ -> {});
        c.cards.row("detail-long", new UiRowContent(text("A name that is much too long for the list it is in, so it "
                + "gets cut off with three dots before the information at the right")).withSlot(Things.graphic(Items.BREAD))
                .withInfo(text("5 min ago")).withDetail(text("Food"), Colors::textMuted, text("x64")), _ -> {});
        c.cards.endRows();
        c.code(".withDetail(text, Colors::textMuted, rightText)");
        c.end();

        c.begin("Your own order", text("Drag to reorder"));
        List<String> order = c.screen.get("order", ORDER);
        UiRowContent first = new UiRowContent(text("First right now"));
        showFirst(first, order);
        c.cards.reorderRows("order", text("Your own order"),
                order.stream().map(name -> new UiRowContent(text(name))).toList(), new UiReorderRows.Listener() {
                    @Override
                    public void onMove(int from, int to) {
                        c.screen.set("order", UiReorderRows.moved(c.screen.get("order", ORDER), from, to));
                        showFirst(first, c.screen.get("order", ORDER));
                    }

                    @Override
                    public void onDrag(int from, int to) {
                        showFirst(first, UiReorderRows.moved(c.screen.get("order", ORDER), from, to));
                    }

                    @Override
                    public void onPress(int index) {
                        c.screen.edit(() -> c.screen.set("opened", c.screen.get("order", ORDER).get(index)));
                    }
                }).setSelected(order.indexOf(c.screen.get("opened", "")));
        c.cards.endRows();
        c.cards.row("first", first, _ -> {});
        c.cards.endRows();
        c.code("cards.reorderRows(key, name, rows, listener)");
        c.code("listener.onDrag(from, to) for a preview");
        c.code("UiReorderRows.moved(list, from, to)");
        c.end();

        c.begin("Using them");
        c.cards.paragraph(text("Click a row above to select it, which makes its name gold. Rows go directly below "
                + "each other, without lines or boxes. For hundreds of them, see Long list."));
        c.code("cards.row(key, content, onPress).setSelected(on)");
        c.code("cards.endRows()");
        c.end();
    }

    /** Follows a drag, like the preview of a mod would. */
    private static void showFirst(UiRowContent row, List<String> order) {
        shownFirst = order.getFirst();
        row.withInfo(text(shownFirst));
    }

    private static void row(GalleryCards c, String name, String code, UiRowContent content) {
        row(c, "row-" + name, code, content, name.equals(c.screen.get("row", "In a slot")),
                () -> c.screen.set("row", name));
    }

    private static void row(
            GalleryCards c, String key, String code, UiRowContent content, boolean selected, Runnable change) {
        UiRow row = c.cards.row(key, content, _ -> c.screen.edit(change)).setSelected(selected);
        if (c.showsCode()) {
            content.withInfo(text(code));
        } else {
            row.setTooltip(Tooltip.create(text(code)));
        }
    }
}
