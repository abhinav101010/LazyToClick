package com.lazytoclick;

import com.lazytoclick.config.ConfigManager;
import com.lazytoclick.controller.AutoClickController;
import com.lazytoclick.detection.GreenHighlightDetector;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LazyToClickClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("LazyToClick");

    @Override
    public void onInitializeClient() {
        ConfigManager.load();
        ClientTickEvents.END_CLIENT_TICK.register(AutoClickController::onClientTick);

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof HandledScreen<?>)) {
                return;
            }
            ScreenEvents.beforeRender(screen).register((rendered, context, mouseX, mouseY, delta) -> {
                if (rendered instanceof HandledScreen<?> handled) {
                    GreenHighlightDetector.beginFrame(handled);
                }
            });
            ScreenEvents.afterRender(screen).register((rendered, context, mouseX, mouseY, delta) -> {
                if (rendered instanceof HandledScreen<?> handled) {
                    GreenHighlightDetector.endFrame(handled);
                }
            });
            ScreenEvents.remove(screen).register(removed -> AutoClickController.reset());
        });

        LOGGER.info("LazyToClick initialized. Config: {}", ConfigManager.getConfigPath());
    }
}
