package com.github.kdgaming0.enhancedui;

import com.github.kdgaming0.enhancedui.dialog.UiConfirm;
import com.github.kdgaming0.enhancedui.layout.UiControls;
import com.github.kdgaming0.enhancedui.popup.UiColorPicker;
import com.github.kdgaming0.enhancedui.popup.UiPopup;
import com.github.kdgaming0.enhancedui.popup.UiPopupMenu;
import com.github.kdgaming0.enhancedui.popup.UiPopupMenu.Item;
import com.github.kdgaming0.enhancedui.widget.UiButton;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import com.github.kdgaming0.enhancedui.widget.UiWidget;
import com.mojang.blaze3d.platform.InputConstants;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Base of every menu, which makes them all behave the same: popups, keyboard focus, Undo and Redo, the back and
 * forward buttons of the mouse, Esc, and the question about unsaved changes. A menu adds its widgets in
 * {@link #build}, and calls {@link #edit} or {@link #refresh} when something changed that they show.
 */
public abstract class UiScreen extends Screen {

    private static final Duration NEVER = Duration.ofMillis(Long.MAX_VALUE);

    /** Where closing this goes, or null for the game. */
    protected final Screen parent;

    private final UiTheme theme;
    private final UiControls<AbstractWidget> controls = new UiControls<>();
    private final Map<String, AbstractScrollArea> areas = new LinkedHashMap<>();
    /** How far each area was scrolled, also for ones that are not shown right now. */
    private final Map<String, Double> scrolls = new HashMap<>();

    private final UiPopupMenu menu;
    private UiPopup popup;
    /** Opens the current popup again. */
    private Runnable reopenPopup;
    /** Runs once the current popup has been closed by the user, or null. */
    private Runnable onPopupClosed;
    private boolean popupGetsInput;
    /** Whether {@link #refresh} was called by a popup that stayed open, and has to happen once it closes. */
    private boolean refreshWaits;
    /** What {@link #goBack} left, the last one first. Doing anything else clears it. */
    private final Deque<Runnable> forward = new ArrayDeque<>();
    private boolean goingBack;

    protected UiScreen(UiTheme theme, Component title, Screen parent) {
        super(title);
        this.theme = theme;
        this.parent = parent;
        this.menu = new UiPopupMenu(theme);
    }

    // ── For menus to override ──────────────────────────────────────────────────

    /** Adds all widgets, from the current state. Called again for every {@link #refresh}. */
    protected abstract void build();

    /** Called after {@link #build}, once areas are scrolled to where they were. */
    protected void onBuilt() {}

    /** Draws behind the widgets. The world is already darkened. */
    protected void renderBehind(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}

    /** Draws in front of the widgets, but behind an open popup. */
    protected void renderInFront(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}

    /** The tooltip of the control with this key, or null for none. */
    public Component tip(String key) {
        return null;
    }

    /** What Ctrl+Z, Ctrl+Y and their buttons use, or null if there is no undo. */
    protected UiHistory<?> history() {
        return null;
    }

    /** Applies the state of {@link #history} after Undo, Redo or a live change that was taken back. */
    protected void onHistoryMoved() {}

    /** Whether closing this would lose something, so it has to ask first. */
    protected boolean hasUnsavedChanges() {
        return false;
    }

    /** Closes what is selected or open in this menu, and returns what opens it again. Null if there is nothing. */
    protected Runnable closeInner() {
        return null;
    }

    // ── Widgets ────────────────────────────────────────────────────────────────

    @Override
    protected final void init() {
        closePopup();
        areas.forEach((key, area) -> scrolls.put(key, area.scrollAmount()));
        areas.clear();
        controls.clear();
        build();
        areas.forEach((key, area) -> area.setScrollAmount(scrolls.getOrDefault(key, 0.0)));
        onBuilt();
    }

    /** Adds a widget. {@code key} finds it again after a rebuild, so that it keeps the keyboard focus. */
    public <T extends AbstractWidget> T add(String key, T widget) {
        controls.add(key, widget);
        return addRenderableWidget(widget);
    }

    /**
     * Adds something that scrolls, which keeps its position for as long as this screen exists. {@code key} says
     * what is in it, so use another one for other content in the same place. Fill it before {@link #build} ends.
     */
    public <T extends AbstractScrollArea> T addArea(String key, T area) {
        areas.put(key, area);
        return addRenderableWidget(area);
    }

    /** Makes a change and shows the result. */
    public void edit(Runnable change) {
        change.run();
        refresh();
    }

    /**
     * Rebuilds all widgets. One reached with Tab keeps its focus. Input in a popup that stays open, such as a
     * checklist, can call this too: the rebuild then waits until the popup closes, since it would close it.
     */
    public final void refresh() {
        refresh(false);
    }

    /** {@code keepTyping} also keeps the focus on a text field. */
    protected final void refresh(boolean keepTyping) {
        refreshWaits = popupGetsInput && isPopupOpen();
        if (refreshWaits) {
            return;
        }
        AbstractWidget focused = focusedWidget();
        UiControls.Place place =
                focused != null && (keepTyping || !(focused instanceof EditBox)) ? controls.placeOf(focused) : null;
        String focusedArea = areas.entrySet().stream()
                .filter(entry -> entry.getValue() == getFocused())
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        clearWidgets();
        clearFocus();
        init();
        if (place != null && (focusedArea == null || areas.containsKey(focusedArea))) {
            AbstractWidget rebuilt = controls.at(place);
            focus(rebuilt);
            if (rebuilt instanceof UiWidget widget && focused instanceof UiWidget old) {
                widget.continueFrom(old);
            }
        } else if (focusedArea != null && focused == null && areas.containsKey(focusedArea)) {
            setFocused(areas.get(focusedArea)); // A list without widgets of its own
        }
    }

    /** Vanilla calls this for a new window size and after another screen closes, and would move the focus. */
    @Override
    protected final void rebuildWidgets() {
        refresh();
    }

    /** Vanilla would move on from what {@link #build} has focused when the screen was opened with the keyboard. */
    @Override
    protected void setInitialFocus() {
        if (getFocused() == null) {
            super.setInitialFocus();
        }
    }

    public final UiTheme theme() {
        return theme;
    }

    public final UiControls<AbstractWidget> controls() {
        return controls;
    }

    /** The one with the keyboard focus, also inside an area. Null if there is none. */
    protected final AbstractWidget focusedWidget() {
        GuiEventListener focused = getFocused();
        while (focused instanceof ContainerEventHandler container) {
            focused = container.getFocused();
        }
        return focused instanceof AbstractWidget widget && !areas.containsValue(widget) ? widget : null;
    }

    protected final void focus(AbstractWidget control) {
        if (control == null) {
            return;
        }
        if (children().contains(control)) {
            setFocused(control);
            return;
        }
        for (AbstractScrollArea area : areas.values()) {
            if (area instanceof ContainerEventHandler container && container.children().contains(control)) {
                setFocused(area);
                container.setFocused(control);
            }
        }
    }

    /**
     * Ignores widgets that are no longer shown. Vanilla focuses a clicked widget after its handler has
     * run, which would otherwise leave keyboard input going to one the handler has replaced.
     */
    @Override
    public void setFocused(GuiEventListener listener) {
        if (listener == null || children().contains(listener)) {
            super.setFocused(listener);
        }
    }

    /**
     * Vanilla does nothing if an area has the focus but none of its widgets, such as after a click on a stepper. The
     * area would then keep getting the keyboard input after it was removed.
     */
    @Override
    public void clearFocus() {
        super.clearFocus();
        setFocused(null);
    }

    // ── Popups ─────────────────────────────────────────────────────────────────

    /** Opens a list below a button. */
    public final void openMenu(AbstractWidget anchor, List<Item> items) {
        showAt(menu, anchor, button -> menu.open(font, button, items, width, height), null);
    }

    /** Like {@link #openMenu}, for actions, see {@link UiPopupMenu#openActions}. */
    public final void openActions(AbstractWidget anchor, List<Item> items) {
        showAt(menu, anchor, button -> menu.openActions(font, button, items, width, height), null);
    }

    /** Opens a right-click menu. */
    public final void openMenuAt(double mouseX, double mouseY, List<Item> items) {
        showPopup(menu, () -> menu.openAt(font, (int) mouseX, (int) mouseY, items, width, height), null);
    }

    /** For choosing several things, see {@link UiPopupMenu#openChecklist}. The widgets are rebuilt once it closes. */
    public final void openChecklist(AbstractWidget anchor, Supplier<List<Item>> items) {
        showAt(menu, anchor, button -> menu.openChecklist(font, button, items, width, height), this::refresh);
    }

    /**
     * {@code preview} gets every color while the picker is open, and a {@link UiButton} shows it. All of it is one
     * undo step.
     */
    public final void openColorPicker(AbstractWidget anchor, int color, boolean withOpacity, IntConsumer preview) {
        openColorPicker(anchor, color, withOpacity, preview, () -> preview.accept(color));
    }

    /**
     * For when no color may be set yet, and {@code color} is only where the picker starts. {@code restore} removes the
     * color again after Esc. It is only used without {@link #history}, which restores everything by itself.
     */
    public final void openColorPicker(
            AbstractWidget anchor, int color, boolean withOpacity, IntConsumer preview, Runnable restore) {
        UiColorPicker picker = new UiColorPicker(theme, anchor.getMessage());
        Integer[] current = {null}; // What was picked, or null as long as nothing was
        showAt(picker, anchor, button -> {
            Integer before = current[0]; // The color from last time if the forward button of the mouse opens it again
            beginLive();
            picker.open(button, before != null ? before : color, withOpacity, new UiColorPicker.Listener() {
                @Override
                public void onChange(int picked) {
                    current[0] = picked;
                    if (button instanceof UiButton shown) {
                        shown.setColor(picked);
                    }
                    preview.accept(picked);
                }

                @Override
                public void onClose(boolean keep) {
                    boolean changed = !Objects.equals(current[0], before);
                    if (!keep) {
                        current[0] = before;
                        if (changed && history() == null) { // Nothing else restores it.
                            if (before != null) {
                                preview.accept(before);
                            } else {
                                restore.run();
                            }
                        }
                    }
                    endLive(keep);
                }
            }, width, height);
        }, this::refresh);
    }

    /** {@code open} gets the button to open it at, which is another one than {@code anchor} after a rebuild. */
    private void showAt(UiPopup newPopup, AbstractWidget anchor, Consumer<AbstractWidget> open, Runnable onClosed) {
        UiControls.Place place = controls.placeOf(anchor);
        showPopup(newPopup, () -> {
            AbstractWidget rebuilt = place != null ? controls.at(place) : null;
            open.accept(rebuilt != null ? rebuilt : anchor);
        }, onClosed);
    }

    /**
     * Shows a popup of any kind. {@code open} opens it, and is kept for the forward button of the mouse.
     * {@code onClosed} runs after the user has closed it, and may be null.
     */
    public final void showPopup(UiPopup newPopup, Runnable open, Runnable onClosed) {
        closePopup();
        open.run();
        popup = newPopup;
        onPopupClosed = onClosed;
        reopenPopup = () -> showPopup(newPopup, open, onClosed);
    }

    private void closePopup() {
        if (popup != null) {
            UiPopup closing = popup;
            popup = null;
            closing.close();
        }
    }

    public final boolean isPopupOpen() {
        return popup != null && popup.isOpen();
    }

    /** Sends input to the open popup, if there is one. */
    private boolean toPopup(Consumer<UiPopup> input) {
        if (!isPopupOpen()) {
            return false;
        }
        UiPopup used = popup;
        Runnable onClosed = onPopupClosed;
        popupGetsInput = true;
        input.accept(used);
        popupGetsInput = false;
        if (popup == used && !used.isOpen()) { // The input can also have opened another one.
            popup = null;
            if (onClosed != null) {
                onClosed.run();
            }
            if (refreshWaits) {
                refresh();
            }
        }
        return true;
    }

    // ── Undo ───────────────────────────────────────────────────────────────────

    public final boolean canUndo() {
        return history() != null && history().canUndo();
    }

    public final boolean canRedo() {
        return history() != null && history().canRedo();
    }

    private boolean isLive() {
        return history() != null && history().beforeLive() != null;
    }

    /** During a live change, such as a drag, this only takes that back. */
    public final void undo() {
        if (canUndo() || isLive()) {
            history().undo();
            onHistoryMoved();
            UiWidget.playClickSound(0.9f);
            refresh(true);
        }
    }

    public final void redo() {
        if (canRedo() && !isLive()) {
            history().redo();
            onHistoryMoved();
            UiWidget.playClickSound(1.15f);
            refresh(true);
        }
    }

    /** Everything until {@link #endLive} is one undo step, such as a drag. Change it with {@link UiHistory#replaceCurrent}. */
    public final void beginLive() {
        if (history() != null) {
            history().beginLive();
        }
    }

    public final void endLive(boolean keep) {
        if (history() != null) {
            history().endLive(keep);
            if (!keep) {
                onHistoryMoved();
            }
        }
    }

    // ── Rendering ──────────────────────────────────────────────────────────────

    //? if >=26.4 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        beforeWidgets(graphics, graphics.mouseX(), graphics.mouseY());
        if (isPopupOpen()) {
            graphics.extractWithoutMouse(() -> withoutTooltip(() -> super.extractRenderState(graphics)));
        } else {
            super.extractRenderState(graphics);
        }
        afterWidgets(graphics, graphics.mouseX(), graphics.mouseY());
    }
    //?} else {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        beforeWidgets(graphics, mouseX, mouseY);
        if (isPopupOpen()) {
            withoutTooltip(() -> super.extractRenderState(graphics, belowPopup(mouseX), belowPopup(mouseY), partialTick));
        } else {
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        }
        afterWidgets(graphics, mouseX, mouseY);
    }
    *///?}

    /** With the keyboard, vanilla shows the tooltip of the focused widget, which would cover the popup opened from it. */
    private void withoutTooltip(Runnable draw) {
        AbstractWidget focused = focusedWidget();
        if (focused != null) {
            focused.setTooltipDelay(NEVER);
        }
        draw.run();
        if (focused != null) {
            focused.setTooltipDelay(UiWidget.TOOLTIP_DELAY);
        }
    }

    private void beforeWidgets(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.fill(0, 0, width, height, UiTheme.SCRIM);
        renderBehind(graphics, belowPopup(mouseX), belowPopup(mouseY));
    }

    private void afterWidgets(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        renderInFront(graphics, belowPopup(mouseX), belowPopup(mouseY));
        if (isPopupOpen()) {
            graphics.nextStratum(); // Above everything else
            popup.render(graphics, mouseX, mouseY);
        }
    }

    /** A mouse position for what is below an open popup, which does not see the mouse. */
    private int belowPopup(int mouse) {
        return isPopupOpen() ? Integer.MIN_VALUE : mouse;
    }

    // ── Input ──────────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_4) {
            goBack();
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_5) {
            if (!forward.isEmpty()) { // Also with an open popup, whose submenu can be the next one.
                forward.pop().run();
            }
            return true;
        }
        forward.clear();
        if (toPopup(open -> open.mouseClicked(event, doubleClick))) {
            return true;
        }
        if (!(getFocused() instanceof ContainerEventHandler area) || !area.isMouseOver(event.x(), event.y())) {
            setFocused(null); // Clicking anything else ends typing. An area does this for clicks inside it.
        }
        boolean handled = super.mouseClicked(event, doubleClick);
        if (handled && getFocused() == null) {
            focusClickedList(event);
        }
        return handled;
    }

    /** A click in a list often rebuilds the widgets, and the arrow keys should go on from there in the new list. */
    private void focusClickedList(MouseButtonEvent event) {
        for (AbstractScrollArea area : areas.values()) {
            if (!(area instanceof ContainerEventHandler) && area.isMouseOver(event.x(), event.y())) {
                setFocused(area);
            }
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return toPopup(open -> open.mouseDragged(event, dragX, dragY)) || super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        toPopup(UiPopup::mouseReleased);
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return toPopup(open -> open.mouseScrolled(scrollY)) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return toPopup(open -> open.charTyped(event)) || super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        forward.clear();
        if (toPopup(open -> open.keyPressed(event))) {
            return true;
        }
        // Windows reports AltGr as Ctrl and Alt, and some keyboards type letters with it.
        if (event.hasControlDown() && !event.hasAltDown() && history() != null) {
            int letter = letterOf(event);
            if (letter == 'y' || (letter == 'z' && event.hasShiftDown())) {
                redo();
                return true;
            }
            if (letter == 'z') {
                undo();
                return true;
            }
        }
        if (focusedWidget() instanceof EditBox field && (event.isEscape() || event.isConfirmation())) {
            // On 26.4 a field reached with the arrow keys needs Enter to start typing.
            if (event.isEscape() || !field.keyPressed(event)) {
                endTyping(event);
            }
            return true;
        }
        if (event.isEscape() && focusedWidget() instanceof UiWidget widget && widget.cancelDrag()) {
            return true;
        }
        return super.keyPressed(event);
    }

    /** After Esc or Enter in a text field. */
    protected void endTyping(KeyEvent event) {
        setFocused(null);
    }

    /** The lower-case letter on the key, for shortcuts. Its position has other letters on other keyboard layouts. */
    protected static int letterOf(KeyEvent event) {
        //? if >=26.3 {
        return Character.toLowerCase(event.shortcutKey());
        //?} else {
        /*return Character.toLowerCase(event.key());
        *///?}
    }

    // ── Closing ────────────────────────────────────────────────────────────────

    /** The back button of the mouse goes up one level: a submenu, a popup, what is open in this menu, this menu. */
    private void goBack() {
        if (isPopupOpen()) {
            Runnable reopenInner = popup.closeInner();
            if (reopenInner != null) {
                forward.push(reopenInner);
            } else {
                forward.push(reopenPopup);
                toPopup(UiPopup::close);
            }
            return;
        }
        Runnable reopen = closeInner();
        if (reopen != null) {
            forward.push(reopen);
        } else if (parent != null) { // Never by accident back into the game
            goingBack = true;
            onClose();
            goingBack = false;
        }
    }

    /** Esc and Cancel. Asks first if there are unsaved changes. */
    @Override
    public void onClose() {
        if (hasUnsavedChanges()) {
            minecraft.gui.setScreen(new UiConfirm(theme, this, UiTexts.DISCARD_TITLE, UiTexts.DISCARD_MESSAGE,
                    UiTexts.DISCARD, UiTexts.KEEP_EDITING, Variant.DANGER, this::leave));
        } else {
            leave();
        }
    }

    /** Closes this without asking, such as after saving. */
    protected void leave() {
        if (goingBack && parent instanceof UiScreen screen) {
            screen.forward.push(() -> minecraft.gui.setScreen(this));
        }
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
