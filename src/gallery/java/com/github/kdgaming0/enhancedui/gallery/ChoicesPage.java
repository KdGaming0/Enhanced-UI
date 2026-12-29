package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.THEME;
import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.layout.UiSidebar;
import com.github.kdgaming0.enhancedui.popup.UiPopupMenu.Item;
import com.github.kdgaming0.enhancedui.widget.UiButton;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import com.github.kdgaming0.enhancedui.widget.UiSegmentedControl.Segment;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

/** Choosing from a list, from two options to hundreds, and everything else that opens a popup. */
final class ChoicesPage {

    private static final List<String> COLORS =
            List.of("White", "Yellow", "Orange", "Red", "Pink", "Purple", "Blue", "Cyan", "Green", "Brown", "Black");

    private ChoicesPage() {}

    static void build(GalleryCards c) {
        GalleryScreen screen = c.screen;
        UiSidebar cards = c.cards;

        c.begin("Pick one");
        c.row("Segments", "segments", "cards.segments(key, name, x, w, …)", "One of 2 to 5 options.",
                () -> cards.segments("segments", text("Segments"), c.x, c.w,
                        List.of(new Segment(text("Left")), new Segment(text("Center")), new Segment(text("Right"))),
                        screen.get("segments", 0), picked -> screen.set("segments", picked)));
        c.row("One is empty", "segments-dimmed", "new Segment(text, tooltip, true)", "", () -> cards.segments(
                "segments-dimmed", text("One is empty"), c.x, c.w,
                List.of(new Segment(text("Front"), text("Every option can have a tooltip."), false),
                        new Segment(text("Back"), text("Greyed out, since nothing is set there yet."), true)),
                screen.get("segments-dimmed", 0), picked -> screen.set("segments-dimmed", picked)));
        c.row("Dropdown", "dropdown", "cards.dropdown(current, key, items)", "One of up to about 8 options.",
                () -> cards.dropdown(text(screen.get("dropdown", "Name")), "dropdown", c.w, () ->
                        List.of("Name", "Newest", "Oldest").stream().map(name -> option(c, "dropdown", "Name", name)).toList()));
        c.row("With examples", "dropdown-hints", "Item.option(…).withHint(example)",
                "Shows what each option does, for names that do not say enough.",
                () -> cards.dropdown(text(screen.get("dropdown-hints", "Full")), "dropdown-hints", c.w, () -> List.of(
                        option(c, "dropdown-hints", "Full", "Full").withHint(text("1,250,000")),
                        option(c, "dropdown-hints", "Full", "Short").withHint(text("1.25M")))));
        net.minecraft.world.item.Item item = screen.get("picker", Items.APPLE);
        // cards.picker(...) does the same, but is always as wide as the card
        c.row("Picker", "picker", "cards.picker(current, key, openPicker)",
                "One of many options. Looks like a dropdown, but opens a dialog with search.",
                () -> cards.button(Variant.NEUTRAL, Things.name(item), c.x, c.w, "picker",
                        () -> screen.open(Things.picker(screen, item, picked -> screen.set("picker", picked)))).asDropdown());
        c.end();

        c.begin("Pick several");
        Set<String> chosen = screen.get("checklist", Set.of("Red"));
        c.row("Checklist", "checklist", "cards.checklist(summary, x, w, key, …)",
                "Several options at once. Stays open until a click outside.",
                () -> cards.checklist(countOf(chosen), c.x, c.w, "checklist", () -> checks(c)));
        c.end();

        c.begin("Menus of actions");
        c.row("Actions", "actions", "openActions(button, items)", "Several actions that do not all need a button.", () -> {
            UiButton[] button = new UiButton[1];
            button[0] = cards.button(Variant.NEUTRAL, text("Actions"), c.x, 80, "actions",
                    () -> screen.openActions(button[0], actions())).asDropdown();
        });
        c.row("Right-click menu", "right-click", "openMenuAt(mouseX, mouseY, items)",
                "The same actions, for something in a list or preview.", 24,
                () -> c.add("right-click", new RightClickArea(THEME, c.x, cards.y, c.w, 24, text("Right-click here"),
                        event -> screen.openMenuAt(event.x(), event.y(), actions()))));
        c.end();

        c.begin("Colors");
        c.row("Color", "color", "cards.color(color, x, w, key, preview)",
                "Any color. Changes show right away, and Esc takes them back.",
                () -> cards.color(screen.get("color", 0xFF55AAFF), c.x, c.w, "color",
                        color -> screen.setLive("color", color)));
        c.row("With opacity", "color-opacity", "cards.color(color, true, x, w, key, …)",
                "A color that can be see-through, such as a background.",
                () -> cards.color(screen.get("color-opacity", 0x80AA00AA), true, c.x, c.w, "color-opacity",
                        color -> screen.setLive("color-opacity", color)));
        c.row("Not set", "color-none", "button.withoutColor(UiTexts.NONE)",
                "Says so while there is no color, instead of showing a wrong one.",
                () -> colorOrNone(c, "color-none", screen.get("color-none", null)));
        c.end();
    }

    private static Item option(GalleryCards c, String key, String initial, String name) {
        return Item.option(text(name), name.equals(c.screen.get(key, initial)),
                () -> c.screen.edit(() -> c.screen.set(key, name)));
    }

    private static Component countOf(Set<String> chosen) {
        return chosen.isEmpty() ? UiTexts.NONE : text(chosen.size() == 1 ? "1 color" : chosen.size() + " colors");
    }

    private static List<Item> checks(GalleryCards c) {
        Set<String> chosen = c.screen.get("checklist", Set.of("Red"));
        return COLORS.stream().map(name -> Item.check(text(name), chosen.contains(name), () -> {
            Set<String> changed = new TreeSet<>(chosen);
            if (!changed.remove(name)) {
                changed.add(name);
            }
            c.screen.edit(() -> c.screen.set("checklist", Set.copyOf(changed)));
        })).toList();
    }

    /** Every kind of entry, named after what it is. */
    private static List<Item> actions() {
        return List.of(
                Item.action(text("Action"), () -> {}),
                Item.action(text("With a shortcut"), () -> {}).withHint(text("Ctrl+D")),
                Item.submenu(text("Submenu"), List.of(
                        Item.action(text("First"), () -> {}), Item.action(text("Second"), () -> {}))),
                Item.submenu(text("Empty submenu"), List.of()),
                Item.action(text("Disabled"), () -> {}).enabledIf(false).withHint(text("Reason")),
                Item.action(text("Muted"), () -> {}).asMuted(),
                Item.action(UiTexts.DELETE, () -> {}).asDanger().withDivider());
    }

    /** {@code cards.color} always has a color. This one is null if none is set. */
    private static void colorOrNone(GalleryCards c, String key, Integer color) {
        UiButton[] button = new UiButton[1];
        button[0] = c.cards.button(Variant.NEUTRAL, Component.empty(), c.x, c.w, key, () -> c.screen.openColorPicker(
                button[0], color != null ? color : 0xFFFFFFFF, false, picked -> c.screen.setLive(key, picked)));
        if (color != null) {
            button[0].withColor(color);
        } else {
            button[0].withoutColor(UiTexts.NONE);
        }
    }
}
