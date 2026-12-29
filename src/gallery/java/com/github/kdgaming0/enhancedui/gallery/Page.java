package com.github.kdgaming0.enhancedui.gallery;

import java.util.function.Consumer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The pages of the gallery, in the order of the list at the left. To add one, add it here. */
enum Page {
    OVERVIEW("Overview", Items.BOOK, OverviewPage::build),
    BUTTONS("Buttons", Items.STONE_BUTTON, ButtonsPage::build),
    VALUES("Values", Items.COMPARATOR, ValuesPage::build),
    CHOICES("Choices", Items.HOPPER, ChoicesPage::build),
    ROWS("Rows", Items.CHEST, RowsPage::build),
    /** Fills the whole page with one list instead of cards, see {@link LongListPage}. */
    LONG_LIST("Long list", Items.BOOKSHELF, _ -> {}),
    /** The same, see {@link ItemGridPage}. */
    ITEM_GRID("Item grid", Items.DIAMOND, _ -> {}),
    CARDS("Cards", Items.PAPER, CardsPage::build),
    DIALOGS("Dialogs", Items.OAK_SIGN, DialogsPage::build),
    THEME("Theme", Items.PAINTING, ThemePage::build);

    final String title;
    final Item item;
    final Consumer<GalleryCards> build;

    Page(String title, Item item, Consumer<GalleryCards> build) {
        this.title = title;
        this.item = item;
        this.build = build;
    }
}
