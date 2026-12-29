package com.github.kdgaming0.enhancedui.dialog;

import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Asks before something that cannot be undone. Where Undo exists, do not ask. */
public final class UiConfirm extends UiDialog {

    private static final int MAX_W = 240;
    private static final int LINE_H = 10;

    private final Component message;
    private final Component confirmText;
    private final Component cancelText;
    private final Variant variant;
    private final Runnable onConfirm;
    private List<FormattedCharSequence> lines = List.of();
    private int textX;
    private int textY;

    /** {@code onConfirm} runs after going back to {@code parent}, so it can open another screen. */
    public UiConfirm(
            UiTheme theme, Screen parent, Component title, Component message, Component confirmText,
            Component cancelText, Variant variant, Runnable onConfirm) {
        super(theme, title, parent, MAX_W);
        this.message = message;
        this.confirmText = confirmText;
        this.cancelText = cancelText;
        this.variant = variant;
        this.onConfirm = onConfirm;
    }

    /** For deleting or resetting something. */
    public static UiConfirm danger(
            UiTheme theme, Screen parent, Component title, Component message, Component confirmText, Runnable onConfirm) {
        return new UiConfirm(
                theme, parent, title, message, confirmText, CommonComponents.GUI_CANCEL, Variant.DANGER, onConfirm);
    }

    @Override
    protected int contentHeight(int w) {
        lines = font.split(message, w - 2);
        return lines.size() * LINE_H + UiTheme.GAP;
    }

    @Override
    protected void buildContent(int x, int y, int w, int h) {
        textX = x + 1;
        textY = y;
    }

    @Override
    protected void renderBehind(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.renderBehind(graphics, mouseX, mouseY);
        for (int i = 0; i < lines.size(); i++) {
            graphics.text(font, lines.get(i), textX, textY + i * LINE_H, theme().colors().textMuted(),
                    theme().colors().textShadow());
        }
    }

    @Override
    protected Component confirmText() {
        return confirmText;
    }

    @Override
    protected Component cancelText() {
        return cancelText;
    }

    @Override
    protected Variant confirmVariant() {
        return variant;
    }

    /** Never deletes something because of a key that was meant for the menu. */
    @Override
    protected void onEnter() {
        if (variant != Variant.DANGER) {
            confirmAndClose();
        }
    }

    @Override
    protected void confirm() {}

    @Override
    protected void confirmAndClose() {
        leave();
        onConfirm.run();
    }

    @Override
    public Component getNarrationMessage() {
        return CommonComponents.joinForNarration(title, message);
    }
}
