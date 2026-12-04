package com.lazytoclick.controller;

import com.lazytoclick.Debug;
import com.lazytoclick.config.ConfigManager;
import com.lazytoclick.config.DelayUnit;
import com.lazytoclick.config.LazyToClickConfig;
import com.lazytoclick.detection.GreenHighlightDetector;
import com.lazytoclick.detection.GreenHighlightDetector.Detection;
import com.lazytoclick.detection.GreenHighlightDetector.HighlightedSlot;
import com.lazytoclick.selection.HighlightSelector;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Consumes the latest visual detection result and performs at most one native slot click.
 */
public final class AutoClickController {
    private static int tickCounter = 0;
    private static int nextAllowedTick = 0;
    private static long nextAllowedTimeMillis = 0L;
    private static long lastProcessedFrameId = -1L;
    private static int lastSyncId = -1;
    private static boolean awaitingFreshDetection = false;

    private AutoClickController() {
    }

    public static void onClientTick(MinecraftClient client) {
        tickCounter++;
        LazyToClickConfig config = ConfigManager.get();
        if (!config.isEnabled()) {
            reset();
            Debug.log("automation disabled; no clicks");
            return;
        }
        if (client.player == null || client.interactionManager == null) {
            reset();
            Debug.log("client not ready; no clicks");
            return;
        }
        if (!(client.currentScreen instanceof HandledScreen<?> screen)) {
            reset();
            return;
        }

        ScreenHandler handler = screen.getScreenHandler();
        if (handler == null || handler.syncId != lastSyncId) {
            // Detection belongs to a different/closed container; never reuse it.
            HighlightSelector.clear();
            lastProcessedFrameId = -1L;
            lastSyncId = handler == null ? -1 : handler.syncId;
            awaitingFreshDetection = false;
            Debug.log("screen changed; waiting for fresh detection");
            return;
        }

        Detection detection = GreenHighlightDetector.getCurrent();
        if (detection.frameId() <= lastProcessedFrameId) {
            Debug.log("waiting for fresh render frame; frame=" + detection.frameId());
            return;
        }
        lastProcessedFrameId = detection.frameId();

        if (awaitingFreshDetection) {
            awaitingFreshDetection = false;
            Debug.log("fresh detection received after previous click");
        }

        if (detection.isEmpty()) {
            HighlightSelector.clear();
            Debug.log("screen=" + detection.screenType() + " greenSlots=0; no click");
            return;
        }

        HighlightedSlot target = HighlightSelector.select(detection);
        if (target == null) {
            Debug.log("no eligible target; highlight unchanged or invalid");
            return;
        }

        long remaining = remainingDelayMillis(config);
        if (remaining > 0) {
            Debug.log("click delayed; remaining=" + remaining + "ms");
            return;
        }

        Slot slot = handler.getSlot(target.slotId());
        if (slot == null || slot.id != target.slotId() || !handler.slots.contains(slot)) {
            Debug.log("skip click: slot " + target.slotId() + " is not in the current screen handler");
            return;
        }
        if (!handler.getCursorStack().isEmpty()) {
            Debug.log("skip click: cursor stack occupied");
            return;
        }

        int syncId = handler.syncId;
        try {
            Debug.log("CLICK DISPATCHED screen=" + detection.screenType()
                    + " syncId=" + syncId + " slotId=" + target.slotId()
                    + " handlerSlotId=" + slot.id
                    + " position=(" + target.x() + "," + target.y() + ")"
                    + " greenSlots=" + detection.slots().size());
            client.interactionManager.clickSlot(syncId, slot.id, 0, SlotActionType.PICKUP, client.player);
            HighlightSelector.markClicked(detection.signature());
            awaitingFreshDetection = true;
            scheduleNextClick(config);
            Debug.log("click complete; next permitted in " + remainingDelayMillis(config) + "ms");
        } catch (Exception e) {
            Debug.log("click failed for slot " + slot.id + ": " + e.getMessage());
        }
    }

    private static void scheduleNextClick(LazyToClickConfig config) {
        if (config.getDelayUnit() == DelayUnit.TICKS) {
            nextAllowedTick = tickCounter + config.getDelay();
        } else {
            nextAllowedTimeMillis = System.currentTimeMillis() + config.getDelay();
        }
    }

    private static long remainingDelayMillis(LazyToClickConfig config) {
        if (config.getDelayUnit() == DelayUnit.TICKS) {
            return Math.max(0L, (long) (nextAllowedTick - tickCounter) * 50L);
        }
        return Math.max(0L, nextAllowedTimeMillis - System.currentTimeMillis());
    }

    public static void reset() {
        HighlightSelector.clear();
        GreenHighlightDetector.clear();
        lastProcessedFrameId = -1L;
        lastSyncId = -1;
        awaitingFreshDetection = false;
        nextAllowedTick = 0;
        nextAllowedTimeMillis = 0L;
    }
}
