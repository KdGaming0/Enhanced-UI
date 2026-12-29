package com.github.kdgaming0.enhancedui.dialog;

import com.github.kdgaming0.enhancedui.UiGraphic;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.widget.UiRow;
import com.github.kdgaming0.enhancedui.widget.UiRowContent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Picks one thing from a long list, with search and groups. Up to about eight choices fit a dropdown instead. */
public final class UiPicker<T> extends UiSearchDialog {

    /** {@code info} is shown on the right. {@code picture} may be null. */
    public record Choice<T>(T value, Component name, Component info, UiGraphic picture) {

        public Choice(T value, Component name) {
            this(value, name, Component.empty(), null);
        }
    }

    public record Group<T>(Component name, List<Choice<T>> choices) {}

    private final List<Group<T>> groups;
    private final Component count;
    private final Consumer<T> onPick;
    private final Map<T, UiRow> rows = new LinkedHashMap<>();
    private T selected;
    private boolean opened;

    /** {@code current} may be null, or something that is no longer in the list. */
    public UiPicker(
            UiTheme theme, Screen parent, Component title, Component searchHint, List<Group<T>> groups, T current,
            Consumer<T> onPick) {
        super(theme, title, parent, searchHint);
        this.groups = List.copyOf(groups);
        this.count = Component.literal(String.valueOf(groups.stream().mapToInt(group -> group.choices().size()).sum()));
        this.selected = current;
        this.onPick = onPick;
    }

    @Override
    protected void onBuilt() {
        UiRow current = rows.get(selected);
        if (!opened && current != null) {
            scrollTo(current);
        }
        opened = true;
    }

    @Override
    protected void addRows() {
        rows.clear();
        for (Group<T> group : groups) {
            boolean wholeGroup = matches(group.name()); // Searching for a group shows everything in it.
            List<Choice<T>> matching = group.choices().stream()
                    .filter(choice -> wholeGroup || matches(choice.name()))
                    .toList();
            if (!matching.isEmpty()) {
                addGroup(group.name());
                matching.forEach(this::addChoice);
                addGap();
            }
        }
    }

    private void addChoice(Choice<T> choice) {
        UiRowContent content = new UiRowContent(choice.name()).withInfo(choice.info());
        if (choice.picture() != null) {
            content.withPicture(choice.picture());
        }
        UiRow row = addRow(content, doubleClick -> {
            // Two quick clicks on different rows also count as a double click.
            boolean confirms = doubleClick && choice.value().equals(selected);
            select(choice.value());
            if (confirms) {
                confirmAndClose();
            }
        });
        rows.put(choice.value(), row.setSelected(choice.value().equals(selected)));
    }

    private void select(T value) {
        selected = value;
        rows.forEach((rowValue, row) -> row.setSelected(rowValue.equals(value)));
        updateConfirm();
    }

    /** Picks the only match, so typing a name and pressing Enter is enough. */
    @Override
    protected void onEnter() {
        if (rows.size() == 1) {
            select(rows.keySet().iterator().next());
        }
        super.onEnter();
    }

    @Override
    protected Component info() {
        return count;
    }

    /** False while the current one is missing, so it is not saved again by accident. */
    @Override
    protected boolean canConfirm() {
        return selected != null && groups.stream().anyMatch(
                group -> group.choices().stream().anyMatch(choice -> choice.value().equals(selected)));
    }

    @Override
    protected void confirm() {
        onPick.accept(selected);
    }

    @Override
    protected Component confirmText() {
        return UiTexts.SELECT;
    }
}
