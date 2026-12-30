package com.github.kdgaming0.enhancedui.layout;

import com.github.kdgaming0.enhancedui.UiScreen;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.widget.UiButton;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * Places the top row of buttons of a menu, from both ends towards the middle. Add the ones at the right from
 * right to left. When space runs out, ask {@link #space} before adding what can also be reached elsewhere.
 */
public final class UiToolbar {

    /** Where the rest of the menu starts. */
    public static final int HEIGHT = 28;
    public static final int MARGIN = 6;

    private static final int SIZE = UiTheme.LARGE_CONTROL_H;
    private static final int GROUP_GAP = 6;

    public enum Side {
        LEFT,
        RIGHT
    }

    private final UiScreen screen;
    private int left;
    private int right;

    public UiToolbar(UiScreen screen) {
        this(screen, 0, screen.width);
    }

    /** For a menu that does not use the whole width of a big screen. */
    public UiToolbar(UiScreen screen, int x, int w) {
        this.screen = screen;
        this.left = x + MARGIN;
        this.right = x + w - MARGIN;
    }

    /** How much is left between both ends. */
    public int space() {
        return right - left;
    }

    /** Where the next button at the left starts. */
    public int left() {
        return left;
    }

    /** Where the next button at the right ends. */
    public int right() {
        return right;
    }

    /** Separates groups of buttons. */
    public UiToolbar gap(Side side) {
        take(side, GROUP_GAP, 0);
        return this;
    }

    /** At least {@code minWidth} wide, so that buttons beside each other can have the same width. */
    public UiButton button(Side side, String key, Variant variant, Component text, int minWidth, Runnable onPress) {
        int w = Math.max(minWidth, UiButton.widthFor(screen.getFont(), text));
        return place(side, key, variant, text, w, 2, screen.tip(key), onPress);
    }

    /** A square button for an icon, item or picture, which is not set yet. {@code name} is narrated. */
    public UiButton square(Side side, String key, Component name, Runnable onPress) {
        return place(side, key, Variant.NEUTRAL, name, SIZE, 1, screen.tip(key), onPress);
    }

    /** Undo and Redo, for a menu with {@code UiScreen.history}. */
    public void history(Side side) {
        if (side == Side.RIGHT) {
            redo(side);
            undo(side);
        } else {
            undo(side);
            redo(side);
        }
    }

    private void undo(Side side) {
        UiButton button = place(side, "undo", Variant.NEUTRAL, UiTexts.UNDO, SIZE, 1, UiTexts.UNDO_TIP, screen::undo)
                .withIcon(screen.theme().icon("undo"));
        button.activeWhen(screen::canUndo);
        button.setSilent(); // It plays its own sound.
    }

    private void redo(Side side) {
        UiButton button = place(side, "redo", Variant.NEUTRAL, UiTexts.REDO, SIZE, 1, UiTexts.REDO_TIP, screen::redo)
                .withIcon(screen.theme().icon("redo"));
        button.activeWhen(screen::canRedo);
        button.setSilent();
    }

    /** Shows the current theme. {@code onPress} has to save {@code theme.mode().next()} in the config. */
    public void theme(Side side, Runnable onPress) {
        place(side, "theme", Variant.NEUTRAL, UiTexts.THEME, SIZE, 1, UiTexts.themeTip(screen.theme().mode()),
                () -> screen.edit(onPress)).withPicture(screen.theme().modeIcon());
    }

    private UiButton place(
            Side side, String key, Variant variant, Component name, int w, int gap, Component tip, Runnable onPress) {
        int x = take(side, w, gap);
        UiButton button = screen.add(key, new UiButton(screen.theme(), variant, x, MARGIN, w, SIZE, name, onPress));
        if (tip != null) {
            button.setTooltip(Tooltip.create(tip));
        }
        return button;
    }

    private int take(Side side, int w, int gap) {
        if (side == Side.LEFT) {
            int x = left;
            left += w + gap;
            return x;
        }
        int x = right - w;
        right = x - gap;
        return x;
    }
}
