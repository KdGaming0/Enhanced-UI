package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.layout.UiSidebar;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import java.util.List;

/** How a menu is put together: cards, what goes in them besides controls, and the buttons at the top. */
final class CardsPage {

    private CardsPage() {}

    static void build(GalleryCards c) {
        UiSidebar cards = c.cards;

        c.begin("Card with a title", text("Information"));
        cards.paragraph(text("Groups settings that belong together. The information at the right is optional."));
        c.code("cards.beginCard(title, info)");
        c.code("cards.endCard()");
        c.end();

        cards.beginCard();
        cards.paragraph(text("A card without a title, for something that explains itself."));
        c.code("cards.beginCard()");
        c.end();

        c.begin("Inside a card");
        cards.group(text("Group"), text("A heading with a line about it."));
        c.code("cards.group(title, explanation)");
        cards.divider();
        cards.paragraph(text("A paragraph is wrapped to the width of the card, however long it is. Explain settings "
                + "in their tooltips instead, and use this only for what everyone has to read."));
        c.code("cards.paragraph(text)");
        cards.divider();
        c.code("cards.divider()");
        c.end();

        c.begin("Rows of settings");
        cards.label(text("Label"));
        cards.toggle(c.screen.get("label", true), "label", on -> c.screen.set("label", on));
        cards.nextRow();
        cards.label(text("Another"));
        cards.slider(text("Another"), cards.controlX(), cards.controlW(), 0, 100, "amount",
                () -> c.screen.get("amount", 40), value -> c.screen.setLive("amount", value));
        cards.nextRow();
        c.code("cards.label(text)");
        c.code("cards.nextRow()");
        c.end();

        c.begin("Longer labels");
        cards.setLabelWidth(150);
        for (String label : List.of("Show the name of the item", "Play a sound")) {
            cards.label(text(label));
            cards.toggle(c.screen.get(label, true), label, on -> c.screen.set(label, on));
            cards.nextRow();
        }
        c.code("cards.setLabelWidth(150)");
        c.end();

        c.begin("Several in one row");
        int gap = 2;
        int w = (Math.min(cards.w, 300) - 2 * gap) / 3;
        List<String> names = List.of("One", "Two", "Three");
        for (int i = 0; i < names.size(); i++) {
            cards.button(Variant.NEUTRAL, text(names.get(i)), cards.x + i * (w + gap), w, names.get(i), () -> {});
        }
        cards.nextRow();
        c.code("cards.button(NEUTRAL, text, cards.x + i * (w + 2), w, …)");
        c.end();

        c.begin("Buttons at the top");
        cards.paragraph(text("The toolbar places them from both ends, like in this menu. Add the ones at the right "
                + "from right to left."));
        c.code("new UiToolbar(this)");
        c.code("toolbar.button(Side.RIGHT, key, PRIMARY, text, 60, onPress)");
        c.code("toolbar.square(Side.LEFT, key, name, onPress).withItem(item)");
        c.code("toolbar.history(Side.RIGHT)");
        c.code("toolbar.theme(Side.RIGHT, onPress)");
        c.code("toolbar.gap(Side.RIGHT)");
        c.end();
    }
}
