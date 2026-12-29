package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.THEME;
import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiGraphic;
import com.github.kdgaming0.enhancedui.UiHistory;
import com.github.kdgaming0.enhancedui.UiScreen;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.layout.UiScrollArea;
import com.github.kdgaming0.enhancedui.layout.UiSidebar;
import com.github.kdgaming0.enhancedui.layout.UiToolbar;
import com.github.kdgaming0.enhancedui.layout.UiToolbar.Side;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * A complete menu as a mod would make it: settings in cards at the right, and a preview of them at the left. Copy this
 * to start a new one.
 */
final class ExampleMenu extends UiScreen {

    /** Everything that can be changed here. Immutable, so {@link UiHistory} can keep every version for Undo. */
    record Settings(boolean showName, String name, int color, int slots) {

        Settings withShowName(boolean v) { return new Settings(v, name, color, slots); }
        Settings withName(String v) { return new Settings(showName, v, color, slots); }
        Settings withColor(int v) { return new Settings(showName, name, v, slots); }
        Settings withSlots(int v) { return new Settings(showName, name, color, v); }
    }

    /** A mod reads and writes its config instead. */
    private static Settings saved = new Settings(true, "", 0xFF55AAFF, 6);

    private static final int COLUMNS = 3;
    private static final int MAX_SLOTS = 12;

    private final UiHistory<Settings> history = new UiHistory<>(saved, 100);
    private final List<UiGraphic> items = Things.ALL.stream().limit(MAX_SLOTS).map(Things::graphic).toList();
    /** Where the preview is. */
    private int previewW;

    ExampleMenu(Screen parent) {
        super(THEME, text("Example menu"), parent);
    }

    Settings settings() {
        return history.current();
    }

    @Override
    protected UiHistory<?> history() {
        return history;
    }

    @Override
    protected boolean hasUnsavedChanges() {
        return history.isDirty();
    }

    @Override
    public Component tip(String key) {
        return switch (key) {
            case "showName" -> text("Shows the name above the items.");
            case "color" -> text("The color of the name.");
            case "slots" -> text("How many items are shown.");
            default -> null;
        };
    }

    @Override
    protected void build() {
        UiToolbar toolbar = new UiToolbar(this);
        toolbar.button(Side.RIGHT, "save", Variant.PRIMARY, UiTexts.SAVE, 50, () -> {
            saved = settings();
            leave();
        });
        toolbar.button(Side.RIGHT, "cancel", Variant.NEUTRAL, CommonComponents.GUI_CANCEL, 50, this::onClose);
        toolbar.gap(Side.RIGHT);
        toolbar.history(Side.RIGHT);
        toolbar.gap(Side.RIGHT);
        toolbar.theme(Side.RIGHT, () -> GalleryScreen.mode = THEME.mode().next());

        int sidebarW = Math.min(UiSidebar.DEFAULT_W, width * 11 / 20);
        previewW = width - sidebarW;
        UiScrollArea area = new UiScrollArea(
                THEME, previewW, UiToolbar.HEIGHT, sidebarW, height - UiToolbar.HEIGHT, text("Settings"));
        UiSidebar cards = new UiSidebar(this, area);
        buildName(cards);
        buildItems(cards);
        cards.finish();
        addArea("settings", area);
    }

    private void buildName(UiSidebar cards) {
        cards.beginCard(text("Name"), Component.empty());
        cards.label(text("Show"));
        cards.toggle(settings().showName(), "showName", on -> history.push(settings().withShowName(on)));
        cards.nextRow();
        cards.label(text("Name"));
        cards.field(text("Name"), cards.controlX(), cards.controlW(), text("Farming items"), 20, settings().name(), "name",
                typed -> history.pushTyping("name", settings().withName(typed)));
        cards.nextRow();
        cards.label(text("Color"));
        cards.color(settings().color(), color -> history.replaceCurrent(settings().withColor(color)));
        cards.nextRow();
        cards.endCard();
    }

    private void buildItems(UiSidebar cards) {
        cards.beginCard(text("Items"), Component.empty());
        cards.label(text("Amount"));
        cards.slider(text("Amount"), cards.controlX(), cards.controlW(), 1, MAX_SLOTS, "slots",
                () -> settings().slots(), slots -> history.replaceCurrent(settings().withSlots(slots)));
        cards.nextRow();
        cards.endCard();
    }

    @Override
    protected void renderBehind(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Settings shown = settings();
        int rows = (shown.slots() + COLUMNS - 1) / COLUMNS;
        int x = (previewW - COLUMNS * UiTheme.SLOT_SIZE) / 2;
        int y = (height + UiToolbar.HEIGHT - rows * UiTheme.SLOT_SIZE) / 2;
        for (int i = 0; i < shown.slots(); i++) {
            int slotX = x + i % COLUMNS * UiTheme.SLOT_SIZE;
            int slotY = y + i / COLUMNS * UiTheme.SLOT_SIZE;
            UiDraw.sprite(graphics, THEME.slot(), slotX, slotY, UiTheme.SLOT_SIZE, UiTheme.SLOT_SIZE);
            items.get(i).draw(graphics, slotX + 1, slotY + 1);
        }
        if (shown.showName()) {
            Component name = shown.name().isEmpty() ? text("Unnamed") : text(shown.name());
            UiDraw.centeredText(graphics, font, name, UiToolbar.MARGIN, y - 16, previewW - 2 * UiToolbar.MARGIN, 12, shown.color());
        }
    }
}
