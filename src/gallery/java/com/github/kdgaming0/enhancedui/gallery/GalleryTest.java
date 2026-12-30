package com.github.kdgaming0.enhancedui.gallery;

import com.github.kdgaming0.enhancedui.UiScreen;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiThemeMode;
import com.github.kdgaming0.enhancedui.dialog.UiConfirm;
import com.github.kdgaming0.enhancedui.dialog.UiPicker;
import com.github.kdgaming0.enhancedui.widget.UiButton;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

/** Uses the gallery with a real mouse and keyboard, and saves pictures of it. */
public final class GalleryTest implements FabricClientGameTest {

    private static final int SCALE = 2;
    private static final int FIRST_COLOR = 0xFF55AAFF;

    private ClientGameTestContext context;
    private TestInput input;
    private GalleryScreen gallery;

    @Override
    public void runTest(ClientGameTestContext testContext) {
        context = testContext;
        input = context.getInput();
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(SCALE));
        input.resizeWindow(1280, 720);
        try (TestSingleplayerContext _ = context.worldBuilder().create()) {
            context.waitTicks(20);
            input.pressKey(InputConstants.KEY_G);
            context.waitTicks(2);
            check(shown() instanceof GalleryScreen, "G opens the gallery");
            pictures();
            input.resizeWindow(1280, 720);
            pages();
            removedAreaLosesFocus();
            reorder();
            reorderWithKeys();
            reorderInSmallWindow();
            itemGrid();
            sliderIsOneUndoStep();
            sliderCanBeDraggedAgain();
            undoDuringDrag();
            escCancelsSlider();
            escClosesPopupFirst();
            checklistStaysOpen();
            rightClickMenu();
            submenus();
            backAndForward();
            colorPickerOpensAgain();
            pasteColor();
            colorWithoutUndo();
            noColorWithoutUndo();
            popupHidesTooltip();
            typing();
            clickElsewhereEndsFocus();
            cardsStayInPlace();
            listWithKeys();
            tabKeepsFocus();
            pickerWithKeys();
            narration();
            dialogs();
            searchDialogWithKeys();
            unsavedChanges();
            context.setScreen(() -> null);
        }
        System.out.println("GALLERY all checks passed");
    }

    // ── Pictures ───────────────────────────────────────────────────────────────

    private void pictures() {
        for (UiThemeMode mode : UiThemeMode.values()) {
            GalleryScreen.mode = mode;
            for (Page page : Page.values()) {
                open(page);
                picturesOf(mode.name().toLowerCase() + "-" + page.name().toLowerCase());
            }
        }
        GalleryScreen.mode = UiThemeMode.TRANSPARENT;
        popupPicture(Page.CHOICES, "dropdown-hints");
        popupPicture(Page.CHOICES, "checklist");
        popupPicture(Page.CHOICES, "picker");
        popupPicture(Page.CHOICES, "actions");
        popupPicture(Page.CHOICES, "color-opacity");
        popupPicture(Page.DIALOGS, "confirm");
        popupPicture(Page.DIALOGS, "confirm-danger");
        popupPicture(Page.DIALOGS, "dialog-own");
        popupPicture(Page.DIALOGS, "dialog-search");
        popupPicture(Page.DIALOGS, "example-menu");
        open(Page.VALUES);
        moveTo(find("slider-mark"), 0.5);
        context.waitTicks(15);
        picture("tooltip");
        for (int w : new int[] {854, 640}) {
            input.resizeWindow(w, 480);
            for (Page page : Page.values()) {
                open(page);
                picture("small-" + w / SCALE + "x240-" + page.name().toLowerCase());
            }
            popupPicture(Page.DIALOGS, "example-menu", "small-" + w / SCALE + "x240-example-menu");
        }
    }

    /** One picture for each screenful, so that all of a page can be seen. */
    private void picturesOf(String name) {
        picture(name);
        int page = 2;
        while (gallery.cards() != null) {
            int before = cardsScroll();
            scrollCards(before + gallery.cards().getHeight() - 20);
            if (cardsScroll() == before) {
                return;
            }
            picture(name + "-" + page++);
        }
    }

    private void popupPicture(Page page, String key) {
        popupPicture(page, key, "open-" + key);
    }

    private void popupPicture(Page page, String key, String name) {
        open(page);
        click(key);
        picture(name);
    }

    private void picture(String name) {
        context.waitTicks(2);
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix()
                .withDestinationDir(Path.of(System.getProperty("gallery.output"))));
    }

    // ── The gallery itself ─────────────────────────────────────────────────────

    private void pages() {
        open(Page.OVERVIEW);
        click("page-VALUES");
        check(is(g -> g.page() == Page.VALUES), "a click opens a page");
        click("toggle");
        click("page-CHOICES");
        check(is(g -> !g.canUndo()), "undo only takes back what was changed on this page");
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(is(g -> g.page() == Page.OVERVIEW) && shown() == gallery, "the back button goes to the overview");
        pressMouse(InputConstants.MOUSE_BUTTON_5);
        check(is(g -> g.page() == Page.CHOICES), "the forward button goes to the page again");
        click("page-OVERVIEW");
        click("need-Slider");
        check(is(g -> g.page() == Page.VALUES && !on(g)), "the overview opens the page of a part, as it was left");
        click("page-ROWS");
        String clipboard = context.computeOnClient(minecraft -> minecraft.keyboardHandler.getClipboard());
        click("code");
        String copied = context.computeOnClient(minecraft -> minecraft.keyboardHandler.getClipboard());
        context.runOnClient(minecraft -> minecraft.keyboardHandler.setClipboard(clipboard)); // It is the real one.
        check(copied.startsWith(".withInfo("), "a click on code copies it");
    }

    private void removedAreaLosesFocus() {
        open(Page.VALUES);
        click("stepper");
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(is(g -> g.page() == Page.OVERVIEW && g.getFocused() == null), "cards that are gone do not keep the focus");
    }

    // ── Reordering and grids ───────────────────────────────────────────────────

    private static List<String> order(GalleryScreen g) {
        return g.get("order", RowsPage.ORDER);
    }

    /** Scrolls the list of the rows page into view, and moves the mouse to an entry of it. */
    private AbstractWidget reorderList() {
        AbstractWidget list = find("order");
        context.runOnClient(_ -> gallery.cards().scrollTo(list.getY(), list.getHeight()));
        return list;
    }

    private void moveToRow(AbstractWidget list, double row) {
        double rowH = (double) list.getHeight() / RowsPage.ORDER.size();
        input.setCursorPos((list.getX() + 40) * SCALE, (list.getY() + rowH * (row + 0.5)) * SCALE);
        context.waitTick();
    }

    private void reorder() {
        open(Page.ROWS);
        AbstractWidget list = reorderList();
        moveToRow(list, 0);
        holdMouse();
        moveToRow(list, 1);
        moveToRow(list, 2);
        picture("open-reorder");
        check(is(g -> order(g).equals(RowsPage.ORDER)), "a drag changes nothing until the mouse is released");
        check(is(_ -> RowsPage.shownFirst.equals("Second")), "but a preview follows it");
        releaseMouse();
        check(is(g -> order(g).equals(List.of("Second", "Third", "First", "Fourth", "Fifth"))), "a drag moves an entry");
        undoKey();
        check(is(g -> order(g).equals(RowsPage.ORDER) && !g.canUndo()), "a whole drag is one undo step");

        list = reorderList();
        moveToRow(list, 0);
        holdMouse();
        moveToRow(list, 3);
        input.pressKey(InputConstants.KEY_ESCAPE);
        releaseMouse();
        check(shown() == gallery && is(g -> order(g).equals(RowsPage.ORDER) && g.get("opened", "").isEmpty()),
                "Esc only cancels the drag");
        check(is(_ -> RowsPage.shownFirst.equals("First")), "and takes back the preview");
        moveToRow(list, 0);
        holdMouse();
        moveToRow(list, 3);
        check(is(_ -> RowsPage.shownFirst.equals("Second")), "the preview follows the next drag");
        context.runOnClient(_ -> gallery.refresh());
        check(is(_ -> RowsPage.shownFirst.equals("First")), "a rebuild during a drag takes it back too");
        releaseMouse();
        check(is(g -> order(g).equals(RowsPage.ORDER)), "and nothing is moved after that");
        list = reorderList();

        moveToRow(list, 1);
        pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        check(is(g -> g.get("opened", "").equals("Second")), "a click without a drag opens the entry");
        context.runOnClient(_ -> gallery.keyPressed(key(InputConstants.KEY_DOWN, InputConstants.MOD_ALT)));
        context.runOnClient(_ -> gallery.keyPressed(key(InputConstants.KEY_DOWN, InputConstants.MOD_ALT)));
        check(is(g -> order(g).equals(List.of("First", "Third", "Fourth", "Second", "Fifth"))),
                "Alt and the arrow keys move it");
    }

    private void reorderWithKeys() {
        open(Page.ROWS);
        tabTo("order");
        input.pressKey(InputConstants.KEY_DOWN);
        input.pressKey(InputConstants.KEY_DOWN);
        context.waitTick();
        List<String> thirdMoved = List.of("First", "Second", "Fourth", "Third", "Fifth");
        for (int i = 0; i < 2; i++) {
            context.runOnClient(_ -> gallery.keyPressed(key(InputConstants.KEY_DOWN, InputConstants.MOD_ALT)));
            check(is(g -> order(g).equals(thirdMoved)), i == 0 ? "keys move an entry" : "after Undo, they move the same one");
            undoKey();
            check(is(g -> order(g).equals(RowsPage.ORDER)), "Undo takes it back");
        }
    }

    /** The list is only partly in view here. */
    private void reorderInSmallWindow() {
        input.resizeWindow(640, 480);
        open(Page.ROWS);
        AbstractWidget list = find("order");
        int hidden = list.getHeight() / 2;
        context.runOnClient(_ -> gallery.cards().setScrollAmount(
                list.getY() + gallery.cards().scrollAmount() + hidden - gallery.cards().getY() - gallery.cards().getHeight()));
        context.waitTick();
        int scroll = cardsScroll();
        moveToRow(list, 0);
        holdMouse();
        check(cardsScroll() == scroll, "a click does not scroll the list away from the mouse");
        input.setCursorPos((list.getX() + 40) * SCALE, 478);
        context.waitTicks(20);
        check(cardsScroll() > scroll, "a drag to the edge scrolls");
        releaseMouse();
        check(is(g -> order(g).getLast().equals("First")), "so an entry can be dragged to a place that was not in view");
        input.resizeWindow(1280, 720);
    }

    private void itemGrid() {
        open(Page.ITEM_GRID);
        click("search");
        input.typeChars("compass");
        context.waitTick();
        check(value(g -> g.itemGrid.list.entries().size()) == 1, "the grid is searched while typing");
        AbstractWidget list = gallery.itemGrid.list;
        input.setCursorPos((list.getX() + 9) * SCALE, (list.getY() + 9) * SCALE);
        pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        check(is(g -> g.itemGrid.selectedName().getString().equals("Compass")), "a click selects an item");
        picture("open-item-grid");
    }

    // ── Behavior ───────────────────────────────────────────────────────────────

    private static int volume(GalleryScreen g) {
        return g.get("slider-mark", 100);
    }

    private static boolean on(GalleryScreen g) {
        return g.get("toggle", true);
    }

    private static int color(GalleryScreen g) {
        return g.get("color", FIRST_COLOR);
    }

    private void sliderIsOneUndoStep() {
        open(Page.VALUES);
        AbstractWidget slider = find("slider-mark");
        moveTo(slider, 0.2);
        holdMouse();
        moveTo(slider, 0.3);
        context.waitTick();
        moveTo(slider, 0.6);
        context.waitTick();
        releaseMouse();
        int dragged = value(GalleryTest::volume);
        check(dragged > 100, "a drag moves the slider, was " + dragged);
        undoKey();
        check(value(GalleryTest::volume) == 100, "one undo takes back a whole drag");
        check(is(g -> !g.canUndo()), "a drag is only one step");
        click("redo");
        check(value(GalleryTest::volume) == dragged, "the redo button works");
    }

    /** Before 26.4, clicking what already has the focus takes it away for a moment, which must not end the drag. */
    private void sliderCanBeDraggedAgain() {
        open(Page.VALUES);
        AbstractWidget slider = find("slider");
        for (double end : new double[] {0.7, 0.2}) {
            moveTo(slider, 0.5);
            holdMouse();
            int pressed = value(g -> g.get("slider", 40));
            moveTo(slider, end);
            context.waitTick();
            releaseMouse();
            int dragged = value(g -> g.get("slider", 40));
            check(end > 0.5 ? dragged > pressed : dragged < pressed, "a slider is dragged to " + end + ", was " + dragged);
        }
    }

    private void undoDuringDrag() {
        open(Page.VALUES);
        click("toggle");
        moveTo(find("slider-mark"), 0.2);
        holdMouse();
        check(value(GalleryTest::volume) != 100, "a slider is dragged");
        undoKey();
        check(is(g -> volume(g) == 100 && !on(g)), "undo during a drag only takes back the drag");
        releaseMouse();
        undoKey();
        check(is(g -> on(g) && !g.canUndo() && g.canRedo()), "the history is still right after that");
        click("toggle");
        context.runOnClient(_ -> gallery.keyPressed(controlZ(InputConstants.MOD_ALT)));
        check(is(g -> !on(g)), "AltGr+Z is not a shortcut");
    }

    private void escCancelsSlider() {
        open(Page.VALUES);
        for (String key : List.of("slider-mark", "slider-mixed")) {
            moveTo(find(key), 0.1);
            holdMouse();
            moveTo(find(key), 0.3);
            context.waitTick();
            check(is(g -> g.get(key, null) != null), "a slider is dragged");
            press(InputConstants.KEY_ESCAPE);
            check(shown() == gallery && is(g -> g.get(key, null) == null), "Esc only takes back the drag");
            releaseMouse();
            check(is(g -> g.get(key, null) == null && !g.canUndo()), "which leaves nothing to undo");
        }
    }

    private void escClosesPopupFirst() {
        open(Page.CHOICES);
        click("dropdown");
        check(is(g -> g.isPopupOpen()), "a dropdown opens");
        press(InputConstants.KEY_ESCAPE);
        check(is(g -> !g.isPopupOpen()) && shown() == gallery, "Esc only closes the dropdown");
        click("dropdown");
        input.pressKey(InputConstants.KEY_DOWN);
        press(InputConstants.KEY_RETURN);
        check(is(g -> g.get("dropdown", "Name").equals("Newest")), "arrow keys and Enter choose from a dropdown");
        click("color");
        press(InputConstants.KEY_ESCAPE);
        check(is(g -> !g.isPopupOpen() && color(g) == FIRST_COLOR), "Esc keeps the old color");
    }

    private void checklistStaysOpen() {
        open(Page.CHOICES);
        click("checklist");
        input.pressKey(InputConstants.KEY_DOWN);
        input.pressKey(InputConstants.KEY_RETURN);
        input.pressKey(InputConstants.KEY_DOWN);
        press(InputConstants.KEY_RETURN);
        check(is(g -> g.isPopupOpen() && g.get("checklist", Set.of()).size() == 3), "a checklist stays open for more choices");
        press(InputConstants.KEY_ESCAPE);
        check(find("checklist").getMessage().getString().equals("3 colors"), "the button shows the result once it closes");
    }

    private void rightClickMenu() {
        open(Page.CHOICES);
        click("right-click");
        check(is(g -> !g.isPopupOpen()), "a left click does not open a right-click menu");
        moveTo(find("right-click"), 0.5);
        pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        check(is(g -> g.isPopupOpen()), "a right click does");
        picture("open-right-click");
    }

    private void submenus() {
        open(Page.CHOICES);
        click("actions");
        for (int i = 0; i < 3; i++) {
            input.pressKey(InputConstants.KEY_DOWN);
        }
        input.pressKey(InputConstants.KEY_RIGHT);
        press(InputConstants.KEY_RETURN);
        check(is(g -> g.isPopupOpen()), "an empty submenu does nothing");
        input.pressKey(InputConstants.KEY_UP);
        input.pressKey(InputConstants.KEY_RIGHT);
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(is(g -> g.isPopupOpen()), "the back button first closes a submenu");
        input.pressMouse(InputConstants.MOUSE_BUTTON_5);
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(is(g -> g.isPopupOpen()), "the forward button opens a submenu again");
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(is(g -> !g.isPopupOpen()), "the back button then closes the menu");
        input.pressMouse(InputConstants.MOUSE_BUTTON_5);
        input.pressMouse(InputConstants.MOUSE_BUTTON_5);
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(is(g -> g.isPopupOpen()), "the forward button opens a menu and then its submenu");
    }

    private void colorPickerOpensAgain() {
        open(Page.CHOICES);
        click("color");
        typeColor("#2040C0");
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(is(g -> !g.isPopupOpen() && color(g) == 0xFF2040C0), "the back button keeps the color");
        input.pressMouse(InputConstants.MOUSE_BUTTON_5);
        press(InputConstants.KEY_DOWN);
        int color = value(g -> color(g));
        check(color != 0xFF2040C0 && (color & 0xFF) > 0xB0 && (color >> 16 & 0xFF) < 0x30,
                "the forward button opens the picker with that color, was " + Integer.toHexString(color));
        check(find("color").getMessage().getString().equalsIgnoreCase(String.format("#%06X", color & 0xFFFFFF)),
                "the button shows changes made after that");
        press(InputConstants.KEY_ESCAPE);
        check(is(g -> color(g) == 0xFF2040C0), "Esc then restores the color it was opened with");
    }

    private void pasteColor() {
        String clipboard = context.computeOnClient(minecraft -> minecraft.keyboardHandler.getClipboard());
        open(Page.CHOICES);
        click("color");
        paste("#80FF0000");
        check(is(g -> color(g) == FIRST_COLOR), "a code with opacity is not cut to another color");
        press(InputConstants.KEY_ESCAPE);
        click("color");
        paste(" #2040C0 ");
        check(is(g -> color(g) == 0xFF2040C0), "a code with spaces around it can be pasted");
        press(InputConstants.KEY_ESCAPE);
        context.runOnClient(minecraft -> minecraft.keyboardHandler.setClipboard(clipboard)); // It is the real one.
    }

    private void paste(String text) {
        context.runOnClient(minecraft -> {
            minecraft.keyboardHandler.setClipboard(text);
            gallery.keyPressed(key(InputConstants.KEY_V, InputConstants.MOD_CONTROL));
        });
        context.waitTick();
    }

    /** A menu without {@link UiScreen#history}. */
    private static final class NoUndoScreen extends UiScreen {

        private static final int OLD = 0xFFF5C842;
        private int color = OLD;
        /** Null for none. */
        private Integer optional;
        private boolean showsTooltip;

        private NoUndoScreen() {
            super(GalleryScreen.THEME, Component.literal("No undo"), null);
        }

        @Override
        protected void build() {
            UiButton[] button = new UiButton[1];
            button[0] = add("color", new UiButton(theme(), UiButton.Variant.NEUTRAL, 20, 20, 100, 16, Component.empty(),
                    () -> openColorPicker(button[0], color, false, picked -> color = picked)).withColor(color));
            UiButton[] other = new UiButton[1];
            other[0] = add("optional", new UiButton(theme(), UiButton.Variant.NEUTRAL, 20, 50, 100, 16, Component.empty(),
                    () -> openColorPicker(other[0], optional != null ? optional : 0xFFFFFFFF, false,
                            picked -> optional = picked, () -> optional = null)));
            other[0].setTooltip(Tooltip.create(Component.literal("Covers the picker")));
            if (optional != null) {
                other[0].withColor(optional);
            } else {
                other[0].withoutColor(UiTexts.NONE);
            }
        }

        /** The game only draws the tooltip after the whole screen. */
        @Override
        protected void renderInFront(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
            try {
                Field tooltip = GuiGraphicsExtractor.class.getDeclaredField("deferredTooltip");
                tooltip.setAccessible(true);
                showsTooltip = tooltip.get(graphics) != null;
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
    }

    private NoUndoScreen openNoUndo() {
        NoUndoScreen screen = context.computeOnClient(_ -> new NoUndoScreen());
        context.setScreen(() -> screen);
        input.setCursorPos(2, 2);
        context.waitTick();
        return screen;
    }

    private void noColorWithoutUndo() {
        NoUndoScreen screen = openNoUndo();
        click(screen, "optional");
        press(InputConstants.KEY_ESCAPE);
        check(context.computeOnClient(_ -> screen.optional == null), "Esc right away does not set a color");
        click(screen, "optional");
        typeColor("#2040C0");
        press(InputConstants.KEY_ESCAPE);
        check(context.computeOnClient(_ -> screen.optional == null), "Esc goes back to no color");
        check(screen.controls().find("optional").getMessage().equals(UiTexts.NONE), "the button says so");
        click(screen, "optional");
        typeColor("#2040C0");
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        pressMouse(InputConstants.MOUSE_BUTTON_5);
        typeColor("#C04020");
        check(context.computeOnClient(_ -> screen.optional == 0xFFC04020), "the forward button opens the picker again");
        press(InputConstants.KEY_ESCAPE);
        check(context.computeOnClient(_ -> screen.optional != null && screen.optional == 0xFF2040C0),
                "Esc then goes back to the color that was kept");
    }

    private void popupHidesTooltip() {
        NoUndoScreen screen = openNoUndo();
        for (int i = 0; i < 5 && !screen.controls().find("optional").isFocused(); i++) {
            press(InputConstants.KEY_TAB);
        }
        context.waitTicks(15);
        check(context.computeOnClient(_ -> screen.showsTooltip), "a button reached with Tab shows its tooltip");
        press(InputConstants.KEY_RETURN);
        context.waitTicks(15);
        check(context.computeOnClient(_ -> screen.isPopupOpen() && !screen.showsTooltip), "it does not cover the popup");
        picture("open-with-keyboard");
        press(InputConstants.KEY_ESCAPE);
        context.waitTicks(15);
        check(context.computeOnClient(_ -> screen.showsTooltip), "it is back once the popup closes");
    }

    private void colorWithoutUndo() {
        NoUndoScreen screen = openNoUndo();
        click(screen, "color");
        typeColor("#2040C0");
        check(context.computeOnClient(_ -> screen.color) == 0xFF2040C0, "a color is shown while choosing it");
        check(screen.controls().find("color").getMessage().getString().equalsIgnoreCase("#2040C0"), "its button shows it too");
        press(InputConstants.KEY_ESCAPE);
        check(context.computeOnClient(_ -> screen.color) == NoUndoScreen.OLD, "Esc keeps the old color without undo as well");
    }

    private void typeColor(String hex) {
        input.pressKey(InputConstants.KEY_TAB);
        for (int i = 0; i < hex.length(); i++) {
            input.pressKey(InputConstants.KEY_BACKSPACE);
        }
        input.typeChars(hex);
        context.waitTick();
    }

    private void backAndForward() {
        open(Page.OVERVIEW);
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(shown() == gallery, "the back button never leaves to the game");
        open(Page.CHOICES);
        click("dropdown");
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(is(g -> !g.isPopupOpen() && g.page() == Page.CHOICES), "the back button first closes a popup");
        pressMouse(InputConstants.MOUSE_BUTTON_5);
        check(is(g -> g.isPopupOpen()), "the forward button opens it again");
        input.pressKey(InputConstants.KEY_ESCAPE);
        click("picker");
        pressMouse(InputConstants.MOUSE_BUTTON_4);
        check(shown() == gallery, "the back button closes a dialog");
        pressMouse(InputConstants.MOUSE_BUTTON_5);
        check(shown() instanceof UiPicker<?>, "the forward button opens a dialog again");
    }

    private void typing() {
        open(Page.VALUES);
        click("field");
        input.typeChars("Farm");
        context.waitTick();
        check(is(g -> g.get("field", "").equals("Farm")), "typing in a card works");
        undoKey();
        check(is(g -> g.get("field", "").isEmpty()), "typing is one undo step");
        press(InputConstants.KEY_ESCAPE);
        check(shown() == gallery && !find("field").isFocused(), "Esc leaves a text field first");
        open(Page.LONG_LIST);
        click("search");
        input.typeChars("199");
        context.waitTick();
        check(value(g -> g.longList.list.entries().size()) == 12, "the list is searched while typing"); // 199, 1199 and 1990 to 1999
        input.typeChars("x");
        picture("nothing-found");
    }

    private void clickElsewhereEndsFocus() {
        open(Page.VALUES);
        click("field");
        input.setCursorPos(2, 2);
        input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        input.typeChars("x");
        context.waitTick();
        check(is(g -> g.get("field", "").isEmpty()), "a click outside of the cards ends typing in them");
        open(Page.LONG_LIST);
        click("search");
        clickEntry(0);
        press(InputConstants.KEY_DOWN);
        check(value(g -> g.longList.selected) == 1, "arrow keys go to a clicked list and no longer to the search field");
    }

    private void cardsStayInPlace() {
        input.resizeWindow(854, 480); // So that there is enough to scroll
        open(Page.CARDS);
        click("amount");
        AbstractWidget slider = find("amount");
        scrollCards(cardsScroll()
                + slider.getY() + slider.getHeight() - gallery.cards().getY() + 1);
        int scroll = cardsScroll();
        check(slider.getY() + slider.getHeight() <= gallery.cards().getY(), "the slider is scrolled out of view");
        click("Play a sound");
        check(is(g -> !g.get("Play a sound", true)), "another control is clicked");
        check(cardsScroll() == scroll, "the cards do not jump back to the slider");
        input.resizeWindow(1280, 720);
    }

    private void listWithKeys() {
        open(Page.LONG_LIST);
        check(value(g -> g.longList.selected) == 4, "an entry is selected at first");
        clickEntry(2);
        check(value(g -> g.longList.selected) == 2, "a click selects an entry");
        for (int i = 0; i < 20; i++) {
            input.pressKey(InputConstants.KEY_DOWN);
        }
        context.waitTick();
        check(value(g -> g.longList.selected) == 22, "arrow keys go on from there");
        int scroll = value(g -> (int) g.longList.list.scrollAmount());
        check(scroll > 0, "the list follows the selection");
        context.runOnClient(_ -> gallery.refresh());
        check(value(g -> (int) g.longList.list.scrollAmount()) == scroll, "a rebuild keeps the scroll position");
    }

    private void clickEntry(int index) {
        AbstractWidget list = gallery.longList.list;
        input.setCursorPos((list.getX() + 40) * SCALE, (list.getY() + LongListPage.ROW_H * index + 10) * SCALE);
        pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }

    private void tabTo(String key) {
        for (int i = 0; i < 40 && !find(key).isFocused(); i++) {
            input.pressKey(InputConstants.KEY_TAB);
        }
        check(find(key).isFocused(), "Tab reaches " + key);
    }

    private void tabKeepsFocus() {
        open(Page.VALUES);
        tabTo("toggle");
        press(InputConstants.KEY_RETURN);
        check(is(g -> !on(g)), "Enter presses it");
        check(find("toggle").isFocused(), "it keeps the focus although it was rebuilt");
        press(InputConstants.KEY_TAB);
        check(find("stepper").isFocused(), "Tab skips the code and what is disabled");
    }

    private void pickerWithKeys() {
        open(Page.CHOICES);
        tabTo("picker");
        press(InputConstants.KEY_RETURN);
        check(shown() instanceof UiPicker<?>, "Enter opens a dialog");
        input.typeChars("Compass");
        press(InputConstants.KEY_RETURN);
        check(shown() == gallery && is(g -> g.get("picker", Items.APPLE) == Items.COMPASS),
                "its search field has the focus at once, and Enter picks the only match");
        check(find("picker").getMessage().getString().equals("Compass"), "the button shows what was picked");
    }

    private void narration() {
        open(Page.VALUES);
        check(is(g -> g.cards().getNarratables().contains(find("slider"))), "the narrator knows the controls in the cards");
    }

    private void dialogs() {
        open(Page.DIALOGS);
        click("confirm");
        press(InputConstants.KEY_RETURN);
        check(shown() == gallery && is(g -> g.get("answer", "").equals("Replaced")), "Enter confirms a question");
        click("confirm-danger");
        press(InputConstants.KEY_RETURN);
        check(shown() instanceof UiConfirm, "Enter does not confirm deleting");
        press(InputConstants.KEY_ESCAPE);
        check(shown() == gallery, "Esc cancels");
        click("dialog-own");
        press(InputConstants.KEY_RETURN);
        check(shown() instanceof ExampleDialog, "nothing is made without a name");
        input.typeChars("Ores");
        press(InputConstants.KEY_RETURN);
        check(shown() == gallery && is(g -> g.get("answer", "").equals("Created: Ores")), "Enter makes it once it has a name");
        click("dialog-search");
        input.typeChars("Apple");
        context.waitTick();
        check(shown() instanceof ExampleSearchDialog, "a dialog with a search opens");
    }

    private void searchDialogWithKeys() {
        open(Page.DIALOGS);
        click("dialog-search");
        ExampleSearchDialog dialog = (ExampleSearchDialog) shown();
        String before = context.computeOnClient(_ -> dialog.info().getString());
        input.pressKey(InputConstants.KEY_TAB);
        press(InputConstants.KEY_TAB); // The second row
        press(InputConstants.KEY_RETURN);
        check(shown() == dialog && !context.computeOnClient(_ -> dialog.info().getString()).equals(before), "Enter ticks a row");
        press(InputConstants.KEY_RETURN);
        check(shown() == dialog && context.computeOnClient(_ -> dialog.info().getString()).equals(before),
                "Enter again unticks the same row, and does not close the dialog");
        press(InputConstants.KEY_ESCAPE);
    }

    private void unsavedChanges() {
        open(Page.DIALOGS);
        click("example-menu");
        check(shown() instanceof ExampleMenu, "the example menu opens");
        ExampleMenu menu = (ExampleMenu) shown();
        click(menu, "showName");
        press(InputConstants.KEY_ESCAPE);
        check(shown() instanceof UiConfirm, "closing asks about unsaved changes");
        picture("open-unsaved");
        press(InputConstants.KEY_ESCAPE);
        check(shown() == menu && context.computeOnClient(_ -> !menu.settings().showName()), "Keep editing keeps the changes");
        click(menu, "undo");
        press(InputConstants.KEY_ESCAPE);
        check(shown() == gallery, "nothing to ask after undoing everything");
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private void open(Page page) {
        gallery = context.computeOnClient(_ -> new GalleryScreen(page));
        context.setScreen(() -> gallery);
        input.setCursorPos(2, 2);
        context.waitTick();
    }

    private AbstractWidget find(String key) {
        return gallery.controls().find(key);
    }

    private void moveTo(AbstractWidget widget, double across) {
        input.setCursorPos((widget.getX() + widget.getWidth() * across) * SCALE, (widget.getY() + widget.getHeight() / 2.0) * SCALE);
    }

    private void click(String key) {
        click(gallery, key);
    }

    /** Scrolls it into view first, like someone using it. */
    private void click(UiScreen screen, String key) {
        AbstractWidget widget = screen.controls().find(key);
        if (screen == gallery && gallery.cards() != null && gallery.cards().children().contains(widget)) {
            int below = widget.getY() + widget.getHeight() - gallery.cards().getY() - gallery.cards().getHeight();
            if (below > 0) {
                scrollCards(cardsScroll() + below);
            }
        }
        moveTo(widget, 0.5);
        pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }

    private void press(int key) {
        input.pressKey(key);
        context.waitTick();
    }

    private void pressMouse(int button) {
        input.pressMouse(button);
        context.waitTick();
    }

    private void holdMouse() {
        input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private void releaseMouse() {
        input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private int cardsScroll() {
        return value(g -> (int) g.cards().scrollAmount());
    }

    private void scrollCards(double amount) {
        context.runOnClient(_ -> gallery.cards().setScrollAmount(amount));
        context.waitTick();
    }

    private void undoKey() {
        // Sent directly, since the test input leaves out that Ctrl is held.
        context.runOnClient(_ -> gallery.keyPressed(controlZ(0)));
        context.waitTick();
    }

    private static KeyEvent controlZ(int otherModifiers) {
        return key(InputConstants.KEY_Z, InputConstants.MOD_CONTROL | otherModifiers);
    }

    private static KeyEvent key(int key, int modifiers) {
        int letter = key == InputConstants.KEY_Z ? 'z' : key == InputConstants.KEY_V ? 'v' : 0;
        //? if >=26.4 {
        return new KeyEvent(key, letter, modifiers, false);
        //?} else if >=26.3 {
        /*return new KeyEvent(key, letter, modifiers);
        *///?} else {
        /*return new KeyEvent(key, 0, modifiers);
        *///?}
    }

    private Screen shown() {
        return context.computeOnClient(minecraft -> { return minecraft.gui.screen(); });
    }

    private boolean is(Predicate<GalleryScreen> condition) {
        return context.computeOnClient(_ -> condition.test(gallery));
    }

    private int value(ToIntFunction<GalleryScreen> value) {
        return context.computeOnClient(_ -> value.applyAsInt(gallery));
    }

    private static void check(boolean condition, String what) {
        if (!condition) {
            throw new AssertionError("Failed: " + what);
        }
        System.out.println("GALLERY ok: " + what);
    }
}
