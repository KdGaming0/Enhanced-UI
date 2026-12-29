package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiGraphic;
import com.github.kdgaming0.enhancedui.dialog.UiPicker;
import com.github.kdgaming0.enhancedui.dialog.UiPicker.Choice;
import com.github.kdgaming0.enhancedui.dialog.UiPicker.Group;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Items to fill the examples with. */
final class Things {

    record Kind(String name, List<Item> items) {}

    static final List<Kind> KINDS = List.of(
            new Kind("Food", List.of(Items.APPLE, Items.BREAD, Items.CARROT, Items.POTATO, Items.COOKIE,
                    Items.MELON_SLICE, Items.COOKED_BEEF, Items.PUMPKIN_PIE)),
            new Kind("Tools", List.of(Items.IRON_PICKAXE, Items.DIAMOND_SWORD, Items.BOW, Items.FISHING_ROD,
                    Items.SHEARS, Items.COMPASS, Items.CLOCK, Items.SPYGLASS)),
            new Kind("Blocks", List.of(Items.OAK_LOG, Items.STONE, Items.BRICKS, Items.BOOKSHELF, Items.CHEST,
                    Items.FURNACE, Items.HAY_BLOCK, Items.GLOWSTONE)),
            new Kind("Redstone", List.of(Items.REDSTONE, Items.LEVER, Items.REPEATER, Items.COMPARATOR,
                    Items.HOPPER, Items.PISTON, Items.OBSERVER, Items.TARGET)));

    static final List<Item> ALL = KINDS.stream().flatMap(kind -> kind.items().stream()).toList();

    private Things() {}

    static Component name(Item item) {
        return new ItemStack(item).getHoverName();
    }

    static UiGraphic graphic(Item item) {
        return UiGraphic.of(new ItemStack(item));
    }

    static UiPicker<Item> picker(Screen parent, Item current, Consumer<Item> onPick) {
        List<Group<Item>> groups = KINDS.stream()
                .map(kind -> new Group<>(text(kind.name()), kind.items().stream()
                        .map(item -> new Choice<>(item, name(item), Component.empty(), graphic(item)))
                        .toList()))
                .toList();
        return new UiPicker<>(GalleryScreen.THEME, parent, text("Choose an item"), text("Search items…"), groups,
                current, onPick);
    }
}
