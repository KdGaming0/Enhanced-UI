package com.github.kdgaming0.enhancedui.widget;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiGraphic;
import com.github.kdgaming0.enhancedui.UiText;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.UiTheme.Colors;
import java.util.function.ToIntFunction;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * How every entry of a list looks: something at the start, a name, information at the right end, and maybe a
 * second line below. Put it in a {@link UiRow}, or draw it from the {@code Rows} of a {@code UiVirtualList}.
 */
public final class UiRowContent {

    private static final int BOX = UiTheme.CHECK_BOX_SIZE;
    private static final int PADDING = 3;
    private static final int TEXT_GAP = 6;
    /** What the text on the left keeps before the information beside it is cut. */
    private static final int MIN_LEFT_W = 40;
    private static final Component PLUS = Component.literal("+");

    private enum Lead {
        NONE(0),
        SLOT(UiTheme.SLOT_SIZE + 5),
        PICTURE(UiTheme.ICON_SIZE + 7),
        CHECK_BOX(BOX + 7),
        ADD(BOX + 7);

        /** How much space it takes up. */
        final int w;

        Lead(int w) {
            this.w = w;
        }
    }

    private final UiText name;
    private final UiText info = new UiText(Component.empty());
    private ToIntFunction<Colors> infoColor = Colors::textMuted;
    /** The second line, or null if there is none. */
    private UiText detail;
    private UiText detailInfo;
    private ToIntFunction<Colors> detailColor = Colors::textMuted;
    private Lead lead = Lead.NONE;
    private UiGraphic graphic;

    public UiRowContent(Component name) {
        this.name = new UiText(name);
    }

    // ── What it shows ──────────────────────────────────────────────────────────

    /** Starts with an item or image in a slot. */
    public UiRowContent withSlot(UiGraphic item) {
        lead = Lead.SLOT;
        graphic = item;
        return this;
    }

    /** Starts with an item or image without a slot. */
    public UiRowContent withPicture(UiGraphic picture) {
        lead = Lead.PICTURE;
        graphic = picture;
        return this;
    }

    /** Starts with a check box, which is ticked while the row is selected. */
    public UiRowContent withCheckBox() {
        lead = Lead.CHECK_BOX;
        return this;
    }

    /** Starts with a plus sign, for an entry that adds something to the list. */
    public UiRowContent asAdd() {
        lead = Lead.ADD;
        return this;
    }

    public UiRowContent withInfo(Component text) {
        return withInfo(text, Colors::textMuted);
    }

    /** All texts can be changed every frame. */
    public UiRowContent withInfo(Component text, ToIntFunction<Colors> color) {
        info.set(text);
        infoColor = color;
        return this;
    }

    /** Adds a second line. {@code rightText} is at its right end. */
    public UiRowContent withDetail(Component text, ToIntFunction<Colors> color, Component rightText) {
        if (detail == null) {
            detail = new UiText(text);
            detailInfo = new UiText(rightText);
        }
        detail.set(text);
        detailInfo.set(rightText);
        detailColor = color;
        return this;
    }

    public Component name() {
        return name.get();
    }

    public int height() {
        return detail != null ? 24 : lead == Lead.SLOT ? UiTheme.SLOT_SIZE : UiTheme.CONTROL_H;
    }

    /** Whether some text did not fit the last time it was drawn, so that a tooltip can show it. */
    public boolean isCut() {
        return name.isCut() || info.isCut() || (detail != null && (detail.isCut() || detailInfo.isCut()));
    }

    // ── Drawing ────────────────────────────────────────────────────────────────

    public void render(
            GuiGraphicsExtractor graphics, UiTheme theme, Font font, int x, int y, int w, int h, boolean hovered,
            boolean selected) {
        Colors colors = theme.colors();
        if (hovered) {
            graphics.fill(x, y, x + w, y + h, colors.hoverFill());
        }
        renderLead(graphics, theme, font, x, y, h, selected);
        int left = x + (lead == Lead.NONE ? PADDING : lead.w);
        int right = x + w - PADDING;
        int nameColor = selected ? colors.textSelected() : hovered ? colors.textStrong() : colors.text();
        int firstY = detail != null ? y + (h - 18) / 2 : UiDraw.textY(y, h);
        renderLine(graphics, theme, font, name, nameColor, info, infoColor.applyAsInt(colors), left, right, firstY);
        if (detail != null) {
            renderLine(graphics, theme, font, detail, detailColor.applyAsInt(colors), detailInfo, colors.textMuted(),
                    left, right, firstY + 10);
        }
    }

    private static void renderLine(
            GuiGraphicsExtractor graphics, UiTheme theme, Font font, UiText text, int color, UiText end, int endColor,
            int left, int right, int y) {
        int room = right - left;
        int kept = Math.min(MIN_LEFT_W, text.fullWidth(font));
        int endW = end.fit(font, room - kept - TEXT_GAP).width();
        text.fit(font, endW > 0 ? room - endW - TEXT_GAP : room);
        theme.drawText(graphics, font, text, left, y, color);
        if (endW > 0) {
            theme.drawText(graphics, font, end, right - endW, y, endColor);
        }
    }

    private void renderLead(
            GuiGraphicsExtractor graphics, UiTheme theme, Font font, int x, int y, int h, boolean selected) {
        int boxY = y + (h - BOX) / 2;
        switch (lead) {
            case SLOT -> {
                int slotY = y + (h - UiTheme.SLOT_SIZE) / 2;
                UiDraw.sprite(graphics, theme.slot(), x, slotY, UiTheme.SLOT_SIZE, UiTheme.SLOT_SIZE);
                graphic.draw(graphics, x + 1, slotY + 1);
            }
            case PICTURE -> graphic.draw(graphics, x + 2, y + (h - UiTheme.ICON_SIZE) / 2);
            case CHECK_BOX -> theme.drawCheckBox(graphics, x + 2, boxY, selected);
            case ADD -> {
                UiDraw.sprite(graphics, theme.card(), x + 2, boxY, BOX, BOX);
                theme.drawCenteredText(graphics, font, PLUS, x + 2, boxY, BOX, BOX, theme.colors().text());
            }
            case NONE -> {}
        }
    }
}
