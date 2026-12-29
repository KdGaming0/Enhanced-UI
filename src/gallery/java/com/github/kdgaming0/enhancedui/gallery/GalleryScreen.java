package com.github.kdgaming0.enhancedui.gallery;

import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiHistory;
import com.github.kdgaming0.enhancedui.UiScreen;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.UiThemeMode;
import com.github.kdgaming0.enhancedui.layout.UiScrollArea;
import com.github.kdgaming0.enhancedui.layout.UiSidebar;
import com.github.kdgaming0.enhancedui.layout.UiToolbar;
import com.github.kdgaming0.enhancedui.layout.UiToolbar.Side;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import com.github.kdgaming0.enhancedui.widget.UiRowContent;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Shows every part of the library with the code that makes it, one {@link Page} at a time. When adding a new part,
 * add it to a page. {@link ExampleMenu} is what a menu in a mod looks like; this one is only for looking around.
 */
public final class GalleryScreen extends UiScreen {

    static UiThemeMode mode = UiThemeMode.TRANSPARENT;
    static final UiTheme THEME = new UiTheme(() -> mode);

    private static final int PAGES_W = 106;
    private static final int SMALL_PAGES_W = 84;
    /** Screens narrower than this only show the names of the pages. */
    private static final int SMALL_SCREEN_W = 420;

    /** What was changed on each page, by the key of the control. A mod would use a record, like {@link ExampleMenu}. */
    private final Map<Page, UiHistory<Map<String, Object>>> histories = new EnumMap<>(Page.class);
    private final Map<String, Component> tips = new HashMap<>();
    final LongListPage longList = new LongListPage(this);
    final ItemGridPage itemGrid = new ItemGridPage(this);
    /** The pages without cards. */
    private final Map<Page, FullPage> fullPages = Map.of(Page.LONG_LIST, longList, Page.ITEM_GRID, itemGrid);
    private Page page;
    private UiScrollArea cards;
    private boolean titleFits;

    public GalleryScreen() {
        this(Page.OVERVIEW);
    }

    GalleryScreen(Page page) {
        super(THEME, text("Enhanced UI gallery"), null);
        this.page = page;
    }

    static MutableComponent text(String text) {
        return Component.literal(text);
    }

    Page page() {
        return page;
    }

    void show(Page next) {
        page = next;
        refresh();
    }

    /** Opens a dialog or another menu. */
    void open(Screen screen) {
        minecraft.gui.setScreen(screen);
    }

    // ── What the examples are set to ───────────────────────────────────────────

    @Override
    protected UiHistory<Map<String, Object>> history() {
        return histories.computeIfAbsent(page, _ -> new UiHistory<>(Map.of(), 100));
    }

    /** What the control with this key is set to, or {@code initial} if it was not changed yet. */
    @SuppressWarnings("unchecked")
    <T> T get(String key, T initial) {
        return (T) history().current().getOrDefault(key, initial);
    }

    /** Changes it as one undo step. */
    void set(String key, Object value) {
        history().push(with(key, value));
    }

    /** Changes it while a slider is dragged or the color picker is open. */
    void setLive(String key, Object value) {
        history().replaceCurrent(with(key, value));
    }

    /** Typing in the same field is one undo step. */
    void setTyped(String key, String value) {
        history().pushTyping(key, with(key, value));
    }

    private Map<String, Object> with(String key, Object value) {
        Map<String, Object> changed = new HashMap<>(history().current());
        changed.put(key, value);
        return Map.copyOf(changed);
    }

    // ── Widgets ────────────────────────────────────────────────────────────────

    /** Sets what {@link #tip} gives for a control that is about to be added. */
    void explain(String key, Component tip) {
        tips.put(key, tip);
    }

    @Override
    public Component tip(String key) {
        return tips.get(key);
    }

    @Override
    protected void build() {
        tips.clear();
        UiToolbar toolbar = new UiToolbar(this);
        toolbar.button(Side.RIGHT, "done", Variant.NEUTRAL, CommonComponents.GUI_DONE, 50, this::onClose);
        toolbar.gap(Side.RIGHT);
        toolbar.history(Side.RIGHT);
        toolbar.gap(Side.RIGHT);
        toolbar.theme(Side.RIGHT, () -> mode = mode.next());
        titleFits = font.width(title) + 4 <= toolbar.space();

        boolean small = width < SMALL_SCREEN_W;
        int pagesW = small ? SMALL_PAGES_W : PAGES_W;
        buildPages(pagesW, small);

        int x = UiToolbar.MARGIN + pagesW;
        FullPage full = fullPages.get(page);
        if (full != null) {
            cards = null;
            full.build(x, UiToolbar.HEIGHT + 2, width - x - UiToolbar.MARGIN, height - UiToolbar.HEIGHT - 8);
            return;
        }
        cards = new UiScrollArea(THEME, x, UiToolbar.HEIGHT, width - x, height - UiToolbar.HEIGHT, text(page.title));
        UiSidebar sidebar = new UiSidebar(this, cards);
        page.build.accept(new GalleryCards(this, sidebar));
        sidebar.finish();
        addArea(page.name(), cards);
    }

    private void buildPages(int w, boolean small) {
        UiScrollArea area = new UiScrollArea(
                THEME, UiToolbar.MARGIN, UiToolbar.HEIGHT, w, height - UiToolbar.HEIGHT, text("Pages"));
        UiSidebar list = new UiSidebar(this, area);
        list.beginCard();
        for (Page shown : Page.values()) {
            UiRowContent content = new UiRowContent(text(shown.title));
            if (!small) {
                content.withPicture(Things.graphic(shown.item));
            }
            list.row("page-" + shown.name(), content, _ -> show(shown)).setSelected(shown == page);
        }
        list.endRows();
        list.endCard();
        list.finish();
        addArea("pages", area);
    }

    /** The mouse back button goes to the overview, and the forward button to the page again. */
    @Override
    protected Runnable closeInner() {
        if (page == Page.OVERVIEW) {
            return null;
        }
        Page left = page;
        show(Page.OVERVIEW);
        return () -> show(left);
    }

    /** The cards of the page, or null on a {@link FullPage}. */
    UiScrollArea cards() {
        return cards;
    }

    @Override
    protected void renderBehind(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (titleFits) {
            UiDraw.text(graphics, font, title, UiToolbar.MARGIN + 2,
                    UiDraw.textY(UiToolbar.MARGIN, UiTheme.LARGE_CONTROL_H), UiTheme.ON_DARK.textStrong());
        }
        FullPage full = fullPages.get(page);
        if (full != null) {
            full.renderBehind(graphics);
        }
    }
}
