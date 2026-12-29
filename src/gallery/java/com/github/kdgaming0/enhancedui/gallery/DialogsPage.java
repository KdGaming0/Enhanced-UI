package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.THEME;
import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.dialog.UiConfirm;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Windows on top of a menu, and a whole menu to start from. */
final class DialogsPage {

    private static final Component OPEN = text("Open");

    private DialogsPage() {}

    static void build(GalleryCards c) {
        GalleryScreen screen = c.screen;

        c.begin("Questions", text(screen.get("answer", "")));
        dialog(c, "Confirm", "confirm", "new UiConfirm(theme, this, title, …)",
                "Asks before something large that is not deleting.",
                () -> new UiConfirm(THEME, screen, text("Replace all colors?"),
                        text("This replaces the colors of all 12 items with the ones you copied."), text("Replace"),
                        CommonComponents.GUI_CANCEL, Variant.PRIMARY, () -> answer(screen, "Replaced")));
        dialog(c, "Delete", "confirm-danger", "UiConfirm.danger(theme, this, title, …)",
                "Asks before deleting something that Undo cannot bring back. Enter does not confirm it.",
                () -> UiConfirm.danger(THEME, screen, text("Delete this list?"),
                        text("This deletes the list and the 12 items in it. This cannot be undone."), UiTexts.DELETE,
                        () -> answer(screen, "Deleted")));
        c.end();

        c.begin("Windows");
        Item item = screen.get("item", Items.APPLE);
        dialog(c, "Picker", "dialog-picker", "new UiPicker<>(theme, this, title, …)",
                "Picks one thing from a long list.",
                () -> Things.picker(screen, item, picked -> screen.set("item", picked)));
        dialog(c, "Your own", "dialog-own", "class MyDialog extends UiDialog",
                "A window with anything in it, such as for making something new.",
                () -> new ExampleDialog(screen, name -> screen.set("answer", "Created: " + name)));
        Set<Item> items = screen.get("items", Set.of(Items.BREAD));
        dialog(c, "With a search", "dialog-search", "class MyDialog extends UiSearchDialog",
                "A list with search that does more than picking one thing. This one picks several.",
                () -> new ExampleSearchDialog(screen, items, picked -> screen.set("items", picked)));
        c.end();

        c.begin("A whole menu");
        c.cards.paragraph(text("A small menu with a preview, undo, and a question about unsaved changes. Copy "
                + "ExampleMenu to start a new one."));
        dialog(c, "Example menu", "example-menu", "class MyMenu extends UiScreen", "Opens the example.",
                () -> new ExampleMenu(screen));
        c.end();
    }

    private static void dialog(GalleryCards c, String name, String key, String code, String use, Supplier<Screen> dialog) {
        c.row(name, key, code, use, () -> c.cards.button(Variant.NEUTRAL, OPEN, c.x, 60, key,
                () -> c.screen.open(dialog.get())));
    }

    /** A question is answered after going back to the menu, so that shows the result right away. */
    private static void answer(GalleryScreen screen, String answer) {
        screen.edit(() -> screen.set("answer", answer));
    }
}
