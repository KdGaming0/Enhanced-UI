package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.THEME;
import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.widget.UiButton;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Everything {@link UiButton} can look like. */
final class ButtonsPage {

    private static final int W = 80;

    private ButtonsPage() {}

    static void build(GalleryCards c) {
        c.begin("Kinds");
        button(c, "Neutral", "neutral", Variant.NEUTRAL, text("Neutral"), W, "cards.button(NEUTRAL, text, x, w, …)",
                "For every action that is not the main one.", _ -> {});
        button(c, "Primary", "primary", Variant.PRIMARY, UiTexts.SAVE, W, "cards.button(PRIMARY, text, x, w, …)",
                "The main action, in gold. Use at most one in a menu.", _ -> {});
        button(c, "Danger", "danger", Variant.DANGER, UiTexts.DELETE, W, "cards.button(DANGER, text, x, w, …)",
                "Deletes or resets something.", _ -> {});
        c.row("Slot", "slot", "new UiButton(theme, SLOT, …).withItem(item)",
                "An item slot that can be clicked, such as to choose its item.", UiTheme.SLOT_SIZE,
                () -> c.add("slot", new UiButton(THEME, Variant.SLOT, c.x, c.cards.y, UiTheme.SLOT_SIZE,
                        UiTheme.SLOT_SIZE, text("Slot"), () -> {}).withItem(new ItemStack(Items.DIAMOND_SWORD))));
        c.end();

        c.begin("States");
        button(c, "Disabled", "disabled", Variant.NEUTRAL, text("Disabled"), W, "button.active = false",
                "Cannot be used right now. The tooltip can say why.", button -> button.active = false);
        button(c, "Disabled if", "active-when", Variant.NEUTRAL, UiTexts.UNDO, W, "button.activeWhen(this::canUndo)",
                "Checks by itself whether it can be used. This one can once something on this page was changed.",
                button -> button.activeWhen(c.screen::canUndo));
        boolean pressed = c.screen.get("selected", true);
        c.row("Pressed in", "selected", "button.setSelected(on)",
                "A switch that looks the same when on and off, such as an icon.", () -> c.cards.iconButton(
                        Variant.NEUTRAL, "grid", text("Grid"), c.x, "selected",
                        () -> c.screen.edit(() -> c.screen.set("selected", !pressed))).setSelected(pressed));
        boolean on = c.screen.get("switched-on", true);
        c.row("Switched on", "switched-on", "button.setSwitchedOn(on)",
                "A switch whose text already says whether it is on, so only the text is gold.", () -> c.cards.button(
                        Variant.NEUTRAL, on ? text("Shown") : text("Hidden"), c.x, W, "switched-on",
                        () -> c.screen.edit(() -> c.screen.set("switched-on", !on))).setSwitchedOn(on));
        button(c, "Not needed yet", "emphasized", Variant.PRIMARY, UiTexts.SAVE, W, "button.setEmphasized(false)",
                "A main action that is not gold right now, such as when there is nothing to save.",
                button -> button.setEmphasized(false));
        c.end();

        c.begin("Contents");
        button(c, "Icon", "icon", Variant.NEUTRAL, text("Copy"), UiTheme.CONTROL_H,
                "cards.iconButton(NEUTRAL, \"copy\", name, x, …)", "A small action beside something. Needs a tooltip.",
                button -> button.withIcon(THEME.icon("copy")));
        button(c, "Icon and text", "icon-text", Variant.NEUTRAL, text("Refresh"), W,
                "button.withIconAndText(theme.icon(\"refresh\"))", "An action that is easier to find with an icon.",
                button -> button.withIconAndText(THEME.icon("refresh")));
        button(c, "Item", "item", Variant.NEUTRAL, text("Compass"), UiTheme.CONTROL_H, "button.withItem(item)",
                "Something that can be shown as an item. Needs a tooltip.",
                button -> button.withItem(new ItemStack(Items.COMPASS)));
        button(c, "Item and text", "item-text", Variant.NEUTRAL, text("Compass"), W, "button.withItem(item)",
                "The same button, but wide enough for its text.",
                button -> button.withItem(new ItemStack(Items.COMPASS)));
        button(c, "Picture", "picture", Variant.NEUTRAL, UiTexts.THEME, UiTheme.CONTROL_H, "button.withPicture(theme.modeIcon())",
                "An icon with colors of its own.", button -> button.withPicture(THEME.modeIcon()));
        button(c, "Opens a list", "as-dropdown", Variant.NEUTRAL, text("Current one"), W, "button.asDropdown()",
                "For anything that opens a list. See Choices.", UiButton::asDropdown);
        c.end();
    }

    private static void button(
            GalleryCards c, String name, String key, Variant variant, Component text, int w, String code, String use,
            Consumer<UiButton> look) {
        c.row(name, key, code, use, () -> look.accept(c.cards.button(variant, text, c.x, w, key, () -> {})));
    }
}
