package com.lazytoclick.detection;

import com.lazytoclick.Debug;
import com.lazytoclick.config.ConfigManager;
import com.lazytoclick.gui.HandledScreenAccessor;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Detects green slot overlays by observing the rectangle draw operations that mods use
 * to highlight slots (NotEnoughFakepixel draws a 16x16 solid green rect per slot).
 *
 * <p>No framebuffer reads, no GL calls, no item-color sampling, and no rendering changes.</p>
 */
public final class GreenHighlightDetector {
    private static final Set<DrawnRect> frameRects = new LinkedHashSet<>();
    private static boolean capturing = false;
    private static long frameCounter = 0L;
    private static Detection current = Detection.EMPTY;

    private GreenHighlightDetector() {
    }

    public record HighlightedSlot(int slotId, int x, int y, int column, int row) {
    }

    public record Detection(long frameId, int syncId, String screenType,
                            List<HighlightedSlot> slots, String signature) {
        public static final Detection EMPTY = new Detection(-1, -1, "none", List.of(), "");

        public boolean isEmpty() {
            return slots.isEmpty();
        }
    }

    private record DrawnRect(int x1, int y1, int x2, int y2, int color) {
    }

    /** Starts a fresh capture for this render frame. Called before the screen renders. */
    public static void beginFrame(HandledScreen<?> screen) {
        frameRects.clear();
        capturing = ConfigManager.get().isEnabled() && screen != null;
    }

    /** Called by the DrawContext mixin for every rectangle draw. */
    public static void recordDraw(int x1, int y1, int x2, int y2, int color) {
        if (!capturing) {
            return;
        }
        int nx1 = Math.min(x1, x2);
        int ny1 = Math.min(y1, y2);
        int nx2 = Math.max(x1, x2);
        int ny2 = Math.max(y1, y2);
        long area = (long) (nx2 - nx1) * (ny2 - ny1);
        if (area <= 0 || area > 250_000L) {
            return;
        }
        frameRects.add(new DrawnRect(nx1, ny1, nx2, ny2, color));
    }

    /** Finishes the frame and publishes the current detection snapshot. */
    public static void endFrame(HandledScreen<?> screen) {
        if (!capturing || screen == null) {
            capturing = false;
            frameRects.clear();
            return;
        }
        capturing = false;
        frameCounter++;
        int fillCount = frameRects.size();
        try {
            current = detect(screen);
        } catch (Exception e) {
            Debug.log("detection failed: " + e.getMessage());
            current = new Detection(frameCounter, -1, screen.getClass().getSimpleName(), List.of(), "");
        }
        frameRects.clear();

        Debug.log("screen=" + current.screenType()
                + " fills=" + fillCount
                + " detected=" + current.slots().size()
                + " slots=" + format(current.slots()));
    }

    public static Detection getCurrent() {
        return current;
    }

    public static void clear() {
        frameRects.clear();
        capturing = false;
        current = Detection.EMPTY;
    }

    private static Detection detect(HandledScreen<?> screen) {
        int originX = ((HandledScreenAccessor) screen).lazytoclick$getX();
        int originY = ((HandledScreenAccessor) screen).lazytoclick$getY();
        List<DrawnRect> rects = new ArrayList<>(frameRects);

        List<HighlightedSlot> found = new ArrayList<>();
        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot == null) {
                continue;
            }
            int x = originX + slot.x;
            int y = originY + slot.y;
            double score = scoreSlot(x, y, rects);
            if (score >= 0.35) {
                found.add(new HighlightedSlot(slot.id, x, y, x, y));
            }
        }

        found.sort(Comparator.comparingInt(HighlightedSlot::x).thenComparingInt(HighlightedSlot::y));
        StringBuilder signature = new StringBuilder();
        for (HighlightedSlot slot : found) {
            if (signature.length() > 0) {
                signature.append('|');
            }
            signature.append(slot.slotId()).append(':').append(slot.x()).append(':').append(slot.y());
        }

        return new Detection(frameCounter, screen.getScreenHandler().syncId,
                screen.getClass().getSimpleName(), List.copyOf(found), signature.toString());
    }

    private static double scoreSlot(int slotX, int slotY, List<DrawnRect> rects) {
        int sx2 = slotX + 16;
        int sy2 = slotY + 16;
        double best = 0.0;

        for (DrawnRect rect : rects) {
            double green = greenStrength(rect.color());
            if (green <= 0.0) {
                continue;
            }

            int ox1 = Math.max(slotX, rect.x1());
            int oy1 = Math.max(slotY, rect.y1());
            int ox2 = Math.min(sx2, rect.x2());
            int oy2 = Math.min(sy2, rect.y2());
            int ow = ox2 - ox1;
            int oh = oy2 - oy1;
            if (ow <= 0 || oh <= 0) {
                continue;
            }

            int overlap = ow * oh;
            double slotCoverage = overlap / 256.0;
            double rectArea = Math.max(1.0, (double) (rect.x2() - rect.x1()) * (rect.y2() - rect.y1()));
            double rectCoverage = overlap / rectArea;
            if (slotCoverage < 0.75 || rectCoverage < 0.55) {
                continue;
            }

            double score = green * (0.35 + slotCoverage + 0.30 * rectCoverage);
            if (score > best) {
                best = score;
            }
        }
        return best;
    }

    private static double greenStrength(int argb) {
        int a = (argb >>> 24) & 0xFF;
        if (a < 40) {
            return 0.0;
        }
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        int dominance = g - Math.max(r, b);
        if (g < 100 || dominance < 35) {
            return 0.0;
        }

        float[] hsb = Color.RGBtoHSB(r, g, b, null);
        if (hsb[0] < 0.16f || hsb[0] > 0.50f || hsb[1] < 0.18f || hsb[2] < 0.25f) {
            return 0.0;
        }
        return (dominance / 255.0) * 0.50 + hsb[1] * 0.25 + hsb[2] * 0.25;
    }

    private static String format(List<HighlightedSlot> slots) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < slots.size(); i++) {
            HighlightedSlot slot = slots.get(i);
            if (i > 0) {
                out.append(", ");
            }
            out.append(slot.slotId()).append("@(").append(slot.x()).append(',').append(slot.y()).append(')');
        }
        return out.append(']').toString();
    }
}
