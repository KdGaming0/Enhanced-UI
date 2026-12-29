package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.layout.UiSidebar;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** Lays out a page: each row has the name of a part, the part itself, and the code that makes it. */
final class GalleryCards {

    private static final int LABEL_W = 92;
    private static final int SMALL_LABEL_W = 80;
    private static final int CONTROL_W = 150;
    private static final int CODE_GAP = 10;
    /** With less room, the code is in the tooltip instead. */
    private static final int MIN_CODE_W = 140;

    final GalleryScreen screen;
    /** The real builder, for making the parts exactly like a mod does. */
    final UiSidebar cards;
    /** Where the part in a row starts, and how wide it can be. */
    final int x;
    final int w;

    private final Font font;
    private final int labelW;
    /** 0 if there is no room for the code. */
    private final int codeW;

    GalleryCards(GalleryScreen screen, UiSidebar cards) {
        this.screen = screen;
        this.cards = cards;
        this.font = screen.getFont();
        int room = cards.w - LABEL_W - CONTROL_W - CODE_GAP;
        codeW = room >= MIN_CODE_W ? room : 0;
        labelW = cards.w - LABEL_W >= CONTROL_W ? LABEL_W : SMALL_LABEL_W;
        x = cards.x + labelW;
        w = Math.min(CONTROL_W, cards.w - labelW);
    }

    boolean showsCode() {
        return codeW > 0;
    }

    void begin(String title) {
        begin(title, Component.empty());
    }

    void begin(String title, Component info) {
        cards.beginCard(text(title), info);
        cards.setLabelWidth(labelW);
    }

    void end() {
        cards.endCard();
    }

    /** {@code part} adds the control with this key. {@code use} says when to use it, as its tooltip. */
    void row(String name, String key, String code, String use, Runnable part) {
        row(name, key, code, use, UiTheme.CONTROL_H, part);
    }

    void row(String name, String key, String code, String use, int height, Runnable part) {
        screen.explain(key, tip(use, code));
        cards.label(UiDraw.fitText(font, text(name), labelW - 4), height);
        part.run();
        if (showsCode()) {
            cards.add("code", new CodeText(screen.theme(), x + CONTROL_W + CODE_GAP,
                    cards.y + (height - CodeText.H) / 2, codeW, code));
        }
        cards.nextRow(height);
    }

    Component tip(String use, String code) {
        return showsCode() ? text(use) : text(use + "\n").append(text(code).withStyle(ChatFormatting.GRAY));
    }

    /** A line with only code, as wide as the card. */
    void code(String code) {
        cards.add("code", new CodeText(screen.theme(), cards.x, cards.y, cards.w, code).withSurface());
        cards.nextRow(CodeText.H);
    }

    /** For parts that {@link UiSidebar} has no method for. It sets the tooltip of the others by itself. */
    <T extends AbstractWidget> T add(String key, T widget) {
        widget.setTooltip(Tooltip.create(screen.tip(key)));
        return cards.add(key, widget);
    }
}
