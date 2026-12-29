package com.github.kdgaming0.enhancedui.gallery;

import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.THEME;
import static com.github.kdgaming0.enhancedui.gallery.GalleryScreen.text;

import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.dialog.UiDialog;
import com.github.kdgaming0.enhancedui.widget.UiTextField;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A dialog that makes something new. Nothing is made before Create, which needs a name. */
final class ExampleDialog extends UiDialog {

    private final Consumer<String> onCreate;
    private String name = "";

    ExampleDialog(Screen parent, Consumer<String> onCreate) {
        super(THEME, text("New list"), parent, 200);
        this.onCreate = onCreate;
    }

    @Override
    protected int contentHeight(int w) {
        return UiTheme.CONTROL_H + UiTheme.GAP;
    }

    @Override
    protected void buildContent(int x, int y, int w, int h) {
        UiTextField field = new UiTextField(x, y, w, UiTheme.CONTROL_H, text("Name"), text("Farming items"), false);
        field.setValue(name);
        field.setResponder(typed -> {
            name = typed;
            updateConfirm();
        });
        add("name", field);
        setInitialFocus(field);
    }

    @Override
    protected boolean canConfirm() {
        return !name.isBlank();
    }

    @Override
    protected Component confirmProblem() {
        return text("Needs a name");
    }

    @Override
    protected Component confirmText() {
        return text("Create");
    }

    @Override
    protected void confirm() {
        onCreate.accept(name.trim());
    }
}
