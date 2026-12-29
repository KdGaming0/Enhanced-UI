package com.github.kdgaming0.enhancedui.widget;

import com.github.kdgaming0.enhancedui.UiText;
import com.github.kdgaming0.enhancedui.UiTheme;
import java.time.Duration;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Base of the {@code ui} widgets. Hides the rendering differences between Minecraft versions, and
 * leaves keyboard focus alone when clicked, so a screen's shortcuts keep working. Extend this for a new one.
 */
public abstract class UiWidget extends AbstractWidget {

    public static final Duration TOOLTIP_DELAY = Duration.ofMillis(350);

    protected final UiTheme theme;
    protected final Font font = Minecraft.getInstance().font;
    /** Its message, cut to fit. */
    private final UiText label;
    private BooleanSupplier activeWhen;
    private boolean silent;

    protected UiWidget(UiTheme theme, int x, int y, int w, int h, Component message) {
        super(x, y, w, h, message);
        this.theme = theme;
        this.label = new UiText(message);
        setTooltipDelay(TOOLTIP_DELAY);
    }

    /** All a new widget has to do, besides reacting to {@link #onClick} and {@link #keyPressed}. */
    protected abstract void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

    protected final UiText label() {
        label.set(getMessage());
        return label;
    }

    /** Asks every frame whether this can be used, such as Undo. */
    public final void activeWhen(BooleanSupplier condition) {
        activeWhen = condition;
        active = condition.getAsBoolean();
    }

    private void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (activeWhen != null) {
            active = activeWhen.getAsBoolean();
        }
        render(graphics, mouseX, mouseY);
        handleCursor(graphics);
    }

    //? if >=26.4 {
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        draw(graphics, graphics.mouseX(), graphics.mouseY());
    }
    //?} else {
    /*@Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        draw(graphics, mouseX, mouseY);
    }
    *///?}

    /** The field is not public in every Minecraft version. */
    public final void setShown(boolean shown) {
        visible = shown;
    }

    /** Takes back a drag that is going on, for Esc. Returns whether there was one. */
    public boolean cancelDrag() {
        return false;
    }

    /**
     * Called when this replaces {@code old} after a rebuild and gets its keyboard focus. Takes over what only that one
     * knew, such as which entry of a list the keyboard is at. It can be another kind of widget.
     */
    public void continueFrom(UiWidget old) {}

    /** Turns off the click sound, for actions that play their own. */
    public void setSilent() {
        silent = true;
    }

    @Override
    public void playDownSound(SoundManager soundManager) {
        playClick();
    }

    final void playClick() {
        if (!silent) {
            playClickSound();
        }
    }

    /** Runs {@code press} if the key is one that clicks a focused button. */
    protected final boolean pressWithKey(KeyEvent event, Runnable press) {
        if (!isActive() || !event.isSelection()) {
            return false;
        }
        playClick();
        press.run();
        return true;
    }

    public static void playClickSound() {
        playClickSound(1.0f);
    }

    public static void playClickSound(float pitch) {
        Minecraft.getInstance()
                .getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch, 0.25f));
    }

    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
