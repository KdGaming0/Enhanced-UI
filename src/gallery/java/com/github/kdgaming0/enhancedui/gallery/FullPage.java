package com.github.kdgaming0.enhancedui.gallery;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A page with one large list instead of cards. */
interface FullPage {

    void build(int x, int y, int w, int h);

    void renderBehind(GuiGraphicsExtractor graphics);
}
