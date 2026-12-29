package com.github.kdgaming0.enhancedui.gallery;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/** Opens the gallery with G, which can be changed in Controls. */
public final class GalleryMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "Open the Enhanced UI gallery", InputConstants.KEY_G,
                KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (key.consumeClick()) {
                minecraft.gui.setScreen(new GalleryScreen());
            }
        });
    }
}
