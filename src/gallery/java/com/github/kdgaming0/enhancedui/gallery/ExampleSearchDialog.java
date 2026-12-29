package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.THEME;
import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.dialog.UiSearchDialog;
import com.github.kdgaming0.enhancedui.widget.UiRowContent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/** A dialog that picks several things from a long list. */
final class ExampleSearchDialog extends UiSearchDialog {

    private final Set<Item> chosen;
    private final Consumer<Set<Item>> onPick;

    ExampleSearchDialog(Screen parent, Set<Item> chosen, Consumer<Set<Item>> onPick) {
        super(THEME, text("Choose items"), parent, text("Search items…"));
        this.chosen = new HashSet<>(chosen);
        this.onPick = onPick;
    }

    @Override
    protected void addRows() {
        for (Things.Kind kind : Things.KINDS) {
            List<Item> matching = kind.items().stream().filter(item -> matches(Things.name(item))).toList();
            if (!matching.isEmpty()) {
                addGroup(text(kind.name()));
                matching.forEach(this::addItem);
                addGap();
            }
        }
    }

    private void addItem(Item item) {
        addRow(new UiRowContent(Things.name(item)).withCheckBox(), _ -> {
            if (!chosen.remove(item)) {
                chosen.add(item);
            }
            rebuildList(true);
        }).setSelected(chosen.contains(item));
    }

    @Override
    protected Component info() {
        return text(chosen.size() + " chosen");
    }

    @Override
    protected Component confirmText() {
        return UiTexts.SELECT;
    }

    @Override
    protected void confirm() {
        onPick.accept(Set.copyOf(chosen));
    }
}
