package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.layout.UiSidebar;
import com.github.kdgaming0.enhancedui.widget.UiSlider;
import com.github.kdgaming0.enhancedui.widget.UiTextField;

/** Controls for one setting: on or off, a number, or text. */
final class ValuesPage {

    private ValuesPage() {}

    static void build(GalleryCards c) {
        GalleryScreen screen = c.screen;
        UiSidebar cards = c.cards;

        c.begin("On or off");
        c.row("Switch", "toggle", "cards.toggle(on, key, onToggle)", "One setting that is on or off.",
                () -> cards.toggle(screen.get("toggle", true), "toggle", on -> screen.set("toggle", on)));
        c.row("Disabled", "toggle-off", "toggle.active = false", "A setting that does nothing right now.",
                () -> cards.toggle(false, "toggle-off", _ -> {}).active = false);
        c.end();

        c.begin("Numbers");
        c.row("Stepper", "stepper", "cards.stepper(name, x, value, 0, 9, 1, …)", "A number with a small range.",
                () -> cards.stepper(text("Stepper"), c.x, screen.get("stepper", 3), 0, 9, 1, "stepper",
                        value -> screen.set("stepper", value)));
        c.row("Slider", "slider", "cards.slider(name, x, w, 0, 100, …)",
                "A number with a large range. A whole drag is one undo step.", () -> slider(c, "slider", 40, 100));
        c.row("With a mark", "slider-mark", ".withMark(100).withValueText(…)",
                "Marks a special value, such as 100% if it can go higher, and writes it with a unit.",
                () -> slider(c, "slider-mark", 100, 200).withMark(100).withValueText(value -> text(value + "%")));
        c.row("Mixed", "slider-mixed", ".withMixed()",
                "Several things with different values are edited at once. Dragging it gives all the same one.",
                () -> slider(c, "slider-mixed", UiSlider.MIXED, 100).withMixed());
        c.row("Disabled", "slider-off", "slider.active = false", "A setting that does nothing right now.",
                () -> slider(c, "slider-off", 40, 100).active = false);
        c.end();

        c.begin("Text");
        c.row("Text field", "field", "cards.field(name, x, w, hint, 20, value, …)",
                "Some text. The grey hint stays until something is typed.",
                () -> cards.field(text("Text field"), c.x, c.w, text("Type a name…"), 20, screen.get("field", ""),
                        "field", typed -> screen.setTyped("field", typed)));
        c.row("Can be cleared", "field-clear", "new UiTextField(…, hint, true)",
                "For searching, and other text that is often removed again.", () -> {
                    UiTextField field = c.add("field-clear", new UiTextField(
                            c.x, cards.y, c.w, UiTheme.CONTROL_H, text("Search"), text("Search…"), true));
                    field.setValue(screen.get("field-clear", "Diamond"));
                    field.setResponder(typed -> screen.setTyped("field-clear", typed));
                });
        c.row("Not possible", "field-invalid", "field.setInvalid(true)",
                "Red while the text cannot be used. This one only accepts numbers.", () -> {
                    String value = screen.get("field-invalid", "12a");
                    UiTextField[] field = new UiTextField[1];
                    field[0] = cards.field(text("Number"), c.x, c.w, text("Number"), 9, value, "field-invalid", typed -> {
                        screen.setTyped("field-invalid", typed);
                        field[0].setInvalid(!isNumber(typed));
                    });
                    field[0].setInvalid(!isNumber(value));
                });
        c.row("Disabled", "field-off", "field.active = false", "Text that cannot be changed right now.", () -> {
            UiTextField field = cards.field(
                    text("Disabled"), c.x, c.w, text("Nothing"), 20, "Cannot be changed", "field-off", _ -> {});
            field.setEditable(false);
            field.active = false;
        });
        c.end();
    }

    private static UiSlider slider(GalleryCards c, String key, int initial, int max) {
        return c.cards.slider(text("Slider"), c.x, c.w, 0, max, key,
                () -> c.screen.get(key, initial), value -> c.screen.setLive(key, value));
    }

    private static boolean isNumber(String text) {
        return !text.isEmpty() && text.chars().allMatch(Character::isDigit);
    }
}
