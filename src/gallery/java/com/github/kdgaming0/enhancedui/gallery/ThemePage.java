package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.THEME;
import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiColor;
import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.UiTheme.Colors;
import com.github.kdgaming0.enhancedui.UiThemeMode;
import com.github.kdgaming0.enhancedui.widget.UiSegmentedControl.Segment;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.resources.Identifier;

/** What everything is made of: colors, surfaces and icons, in the theme chosen here. */
final class ThemePage {

    private static final List<String> ICONS = List.of(
            "back", "check", "copy", "edit", "gear", "grid", "redo", "refresh", "reset", "share", "trash", "undo");
    private static final int SWATCH_W = 18;
    private static final int SURFACE_H = 2 * UiTheme.SLOT_SIZE;

    private ThemePage() {}

    static void build(GalleryCards c) {
        c.begin("Theme");
        c.row("Theme", "mode", "new UiTheme(() -> Config.menuTheme)", "", () -> c.cards.segments(
                "mode", text("Theme"), c.x, c.w,
                List.of(new Segment(text("Dark")), new Segment(text("Light")), new Segment(text("Transparent"))),
                THEME.mode().ordinal(), picked -> GalleryScreen.mode = UiThemeMode.values()[picked]));
        c.end();

        c.begin("Colors");
        color(c, "Text", "text", "Titles, labels and buttons", Colors::text);
        color(c, "Strong text", "textStrong", "Hovered text and values", Colors::textStrong);
        color(c, "Muted text", "textMuted", "Information and hints", Colors::textMuted);
        color(c, "Faint text", "textFaint", "Disabled, or nothing set", Colors::textFaint);
        color(c, "Selected text", "textSelected", "Selected, and the main action", Colors::textSelected);
        color(c, "Accent", "accent", "Gold lines and borders", Colors::accent);
        color(c, "Danger", "danger", "Deleting", Colors::danger);
        color(c, "Line", "line", "Dividers", Colors::line);
        color(c, "Hovered row", "hoverFill", "Over a hovered row", Colors::hoverFill);
        color(c, "Cover", "cover", "Over a disabled item", Colors::cover);
        c.end();

        c.begin("Surfaces");
        surface(c, "Panel", "theme.panel()", "Frame of a dialog", THEME::panel);
        surface(c, "Card", "theme.card()", "Cards and buttons", THEME::card);
        surface(c, "Popup", "theme.popupCard()", "Anything on top of other controls, so never see-through", THEME::popupCard);
        surface(c, "Hovered card", "theme.cardHover()", "Drawn over a hovered card or button", THEME::cardHover);
        surface(c, "Main action", "theme.cardSelected()", "The main action", THEME::cardSelected);
        surface(c, "Pressed in", "theme.inset()", "Whatever is chosen or switched on", THEME::inset);
        surface(c, "Slots", "theme.slot()", "Items. Repeats when drawn larger", THEME::slot);
        surface(c, "Placeholder", "theme.placeholder()", "Something that is not there yet", THEME::placeholder);
        surface(c, "Selection", "theme.selection", "Around whatever has the keyboard focus", () -> THEME.selection);
        surface(c, "Selected", "theme.outlineSelected", "Around something selected in a preview", () -> THEME.outlineSelected);
        surface(c, "Hovered", "theme.outlineHover", "Around something hovered in a preview", () -> THEME.outlineHover);
        surface(c, "Empty", "theme.outlineEmpty", "Around something empty in a preview", () -> THEME.outlineEmpty);
        c.end();

        c.begin("Icons");
        for (String icon : ICONS) {
            String key = "icon-" + icon;
            Identifier sprite = THEME.icon(icon);
            c.row(icon, key, "theme.icon(\"" + icon + "\")", "White, and colored while drawing", () -> c.add(key,
                    new Sample(THEME, c.x, c.cards.y, UiTheme.ICON_SIZE, UiTheme.ICON_SIZE, text(icon),
                            (graphics, _, x, y, _, _) ->
                                    THEME.drawIcon(graphics, sprite, x, y, THEME.colors().text()))));
        }
        c.row("Theme", "icon-mode", "theme.modeIcon()", "The current theme, in its own colors", () -> c.add("icon-mode",
                new Sample(THEME, c.x, c.cards.y, UiTheme.ICON_SIZE, UiTheme.ICON_SIZE, text("Theme"),
                        (graphics, _, x, y, w, h) -> UiDraw.sprite(graphics, THEME.modeIcon(), x, y, w, h))));
        c.end();
    }

    private static void color(GalleryCards c, String name, String method, String use, ToIntFunction<Colors> color) {
        c.row(name, method, "theme.colors()." + method + "()", use, () -> c.add(method, new Sample(
                THEME, c.x, c.cards.y, c.w, UiTheme.CONTROL_H, text(name), (graphics, font, x, y, _, h) -> {
                    int shown = color.applyAsInt(THEME.colors());
                    graphics.fill(x, y + 2, x + SWATCH_W, y + h - 2, shown);
                    THEME.drawText(graphics, font, text(UiColor.toHex(shown, shown >>> 24 != 0xFF)), x + SWATCH_W + 5,
                            UiDraw.textY(y, h), THEME.colors().textMuted());
                })));
    }

    private static void surface(GalleryCards c, String name, String code, String use, Supplier<Identifier> sprite) {
        c.row(name, code, code, use, SURFACE_H, () -> c.add(code, new Sample(
                THEME, c.x, c.cards.y, 4 * UiTheme.SLOT_SIZE, SURFACE_H, text(name),
                (graphics, _, x, y, w, h) -> UiDraw.sprite(graphics, sprite.get(), x, y, w, h))));
    }
}
