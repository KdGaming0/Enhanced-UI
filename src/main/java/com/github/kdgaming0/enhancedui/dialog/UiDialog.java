package com.github.kdgaming0.enhancedui.dialog;

import com.github.kdgaming0.enhancedui.UiScreen;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.layout.UiModal;
import com.github.kdgaming0.enhancedui.widget.UiButton;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** A framed window with Cancel and a confirm button at the bottom. */
public abstract class UiDialog extends UiScreen {

    private static final int MIN_BUTTON_W = 43;
    /** What the title and the buttons take up. */
    protected static final int CHROME_H = UiModal.HEADER_H + UiTheme.GAP + UiTheme.CONTROL_H + UiModal.PADDING;

    private final int maxWidth;
    private UiModal frame;
    private UiButton confirmButton;

    protected UiDialog(UiTheme theme, Component title, Screen parent, int maxWidth) {
        super(theme, title, parent);
        this.maxWidth = maxWidth;
    }

    /** Adds what is between the title and the buttons. */
    protected abstract void buildContent(int x, int y, int w, int h);

    /** How high the content wants to be. It gets less on a small screen. */
    protected abstract int contentHeight(int w);

    /** Applies the choice. The dialog closes by itself. */
    protected abstract void confirm();

    protected abstract Component confirmText();

    protected Component cancelText() {
        return CommonComponents.GUI_CANCEL;
    }

    protected Variant confirmVariant() {
        return Variant.PRIMARY;
    }

    /** Shown at the right end of the title. */
    protected Component info() {
        return Component.empty();
    }

    protected boolean canConfirm() {
        return true;
    }

    /** Why {@link #canConfirm} is false, as the tooltip of the confirm button, or null for none. */
    protected Component confirmProblem() {
        return null;
    }

    /** Enter, also while typing. */
    protected void onEnter() {
        confirmAndClose();
    }

    @Override
    protected final void build() {
        int w = Math.min(width - 16, maxWidth);
        int innerW = w - 2 * UiModal.PADDING;
        frame = UiModal.centered(width, height, w, Math.min(height - 16, contentHeight(innerW) + CHROME_H));
        int x = frame.x() + UiModal.PADDING;
        int footerY = frame.y() + frame.h() - UiModal.PADDING - UiTheme.CONTROL_H;
        int confirmW = Math.max(MIN_BUTTON_W, UiButton.widthFor(font, confirmText()));
        int cancelW = Math.max(MIN_BUTTON_W, UiButton.widthFor(font, cancelText()));
        int confirmX = x + innerW - confirmW;
        int top = frame.y() + UiModal.HEADER_H;
        // First, so that Tab goes through them from top to bottom
        buildContent(x, top, innerW, footerY - UiTheme.GAP - top);
        add("cancel", new UiButton(theme(), Variant.NEUTRAL, confirmX - cancelW - 1, footerY, cancelW,
                UiTheme.CONTROL_H, cancelText(), this::onClose));
        confirmButton = add("confirm", new UiButton(theme(), confirmVariant(), confirmX, footerY, confirmW,
                UiTheme.CONTROL_H, confirmText(), this::confirmAndClose));
        updateConfirm();
    }

    /** Call this when {@link #canConfirm} may have changed. */
    protected final void updateConfirm() {
        if (confirmButton == null) {
            return; // Still building the content
        }
        confirmButton.active = canConfirm();
        Component problem = confirmButton.active ? null : confirmProblem();
        confirmButton.setTooltip(problem != null ? Tooltip.create(problem) : null);
    }

    protected void confirmAndClose() {
        if (canConfirm()) {
            confirm();
            leave();
        }
    }

    @Override
    protected void renderBehind(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        frame.render(graphics, theme(), font, title, info());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isPopupOpen() && event.isConfirmation() && focusedWidget() == null) {
            onEnter();
            return true;
        }
        return super.keyPressed(event);
    }

    /** Closes at once, even while typing, since there is little to lose. */
    @Override
    protected void endTyping(KeyEvent event) {
        if (event.isEscape()) {
            onClose();
        } else {
            onEnter();
        }
    }
}
