package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.widget.UiRowContent;

/** Where to start: what each part is for. */
final class OverviewPage {

    private OverviewPage() {}

    static void build(GalleryCards c) {
        c.begin("About");
        c.cards.paragraph(text("Every part of the library, with the code that makes it. Hover over a part to see "
                + "when to use it. Click the grey code to copy it."));
        c.end();

        c.begin("What do you need?", text("Use this"));
        need(c, "A button that does something", "Button", Page.BUTTONS);
        need(c, "On or off", "Switch", Page.VALUES);
        need(c, "A small number", "Stepper", Page.VALUES);
        need(c, "A large number", "Slider", Page.VALUES);
        need(c, "Some text", "Text field", Page.VALUES);
        c.cards.endRows();
        c.cards.divider();
        need(c, "One of 2 to 5 options", "Segments", Page.CHOICES);
        need(c, "One of up to 8 options", "Dropdown", Page.CHOICES);
        need(c, "One of many options", "Picker", Page.CHOICES);
        need(c, "Several options at once", "Checklist", Page.CHOICES);
        need(c, "Any color", "Color picker", Page.CHOICES);
        need(c, "A menu of actions", "Popup menu", Page.CHOICES);
        c.cards.endRows();
        c.cards.divider();
        need(c, "A few entries", "Rows", Page.ROWS);
        need(c, "Entries in your own order", "Reorder rows", Page.ROWS);
        need(c, "Hundreds of entries", "Virtual list", Page.LONG_LIST);
        need(c, "Hundreds of items", "Item grid", Page.ITEM_GRID);
        need(c, "Groups of settings", "Cards", Page.CARDS);
        need(c, "A question before deleting", "Confirm dialog", Page.DIALOGS);
        need(c, "A window for something new", "Dialog", Page.DIALOGS);
        need(c, "A whole menu to start from", "Example menu", Page.DIALOGS);
        need(c, "Colors, surfaces and icons", "Theme", Page.THEME);
        c.cards.endRows();
        c.end();
    }

    private static void need(GalleryCards c, String need, String part, Page page) {
        c.cards.row("need-" + part, new UiRowContent(text(need)).withInfo(text(part)), _ -> c.screen.show(page));
    }
}
