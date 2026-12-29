package com.github.kdgaming0.enhancedui;

/** The looks a {@link UiTheme} can have. Each has a folder of textures with the same names. */
public enum UiThemeMode {
    DARK,
    LIGHT,
    TRANSPARENT;

    public UiThemeMode next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
