package com.github.kdgaming0.enhancedui;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Words that every menu uses, so the same action has the same name everywhere. Texts of one mod stay in that mod. */
public final class UiTexts {

    public static final Component SAVE = text("save");
    public static final Component RESET = text("reset");
    public static final Component DELETE = text("delete");
    public static final Component SELECT = text("select");
    public static final Component ON = text("on");
    public static final Component OFF = text("off");
    public static final Component NONE = text("none");
    /** The value of several things at once, if they differ. */
    public static final Component MIXED = text("mixed");
    public static final Component EXPORT = text("export");
    public static final Component IMPORT = text("import");
    /** What a button says for a moment after copying something. */
    public static final Component COPIED = text("copied");
    public static final Component NOTHING_FOUND = text("nothing_found");

    public static final Component UNDO = text("undo");
    public static final Component UNDO_TIP = text("undo.tip");
    public static final Component REDO = text("redo");
    public static final Component REDO_TIP = text("redo.tip");
    public static final Component THEME = text("theme");

    public static final Component DISCARD = text("discard");
    public static final Component DISCARD_TITLE = text("discard.title");
    public static final Component DISCARD_MESSAGE = text("discard.message");
    public static final Component KEEP_EDITING = text("discard.keep_editing");

    private UiTexts() {}

    /** Names the current theme, and the one a click switches to. */
    public static Component themeTip(UiThemeMode mode) {
        return text("theme.tip." + mode.name().toLowerCase(Locale.ROOT));
    }

    private static Component text(String key) {
        return Component.translatable("enhanced_ui." + key);
    }
}
