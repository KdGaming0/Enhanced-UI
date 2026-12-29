package com.github.kdgaming0.enhancedui.popup;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * Something that opens on top of a screen. While it is open, {@code UiScreen} draws it last and sends it all
 * input. To add a new kind, implement this and pass it to {@code UiScreen.showPopup}.
 */
public interface UiPopup {

    boolean isOpen();

    /** Closes it and keeps what was changed. */
    void close();

    /** Is drawn above everything else. */
    void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

    /** Also gets clicks outside of it, which usually close it. */
    void mouseClicked(MouseButtonEvent event, boolean doubleClick);

    default void mouseDragged(MouseButtonEvent event, double dragX, double dragY) {}

    default void mouseReleased() {}

    default void mouseScrolled(double amount) {}

    /** Esc has to close it. */
    void keyPressed(KeyEvent event);

    default void charTyped(CharacterEvent event) {}

    /** Closes only its innermost part, such as a submenu. Returns what opens that again, or null if there is none. */
    default Runnable closeInner() {
        return null;
    }
}
