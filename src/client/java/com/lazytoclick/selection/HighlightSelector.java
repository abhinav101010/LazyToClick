package com.lazytoclick.selection;

import com.lazytoclick.Debug;
import com.lazytoclick.detection.GreenHighlightDetector.Detection;
import com.lazytoclick.detection.GreenHighlightDetector.HighlightedSlot;

/**
 * Picks one target from the current visual detection result. It stores no slot IDs or
 * coordinates as targets; the only remembered value is the signature of the highlight
 * that was last clicked, so an unchanged highlight is never clicked twice.
 */
public final class HighlightSelector {
    private static String lastClickedSignature = "";

    private HighlightSelector() {
    }

    public static HighlightedSlot select(Detection detection) {
        if (detection == null || detection.isEmpty()) {
            clear();
            return null;
        }
        if (detection.signature().equals(lastClickedSignature)) {
            Debug.log("selector: unchanged highlight " + detection.signature() + " ignored");
            return null;
        }

        int leftmostColumn = Integer.MAX_VALUE;
        for (HighlightedSlot slot : detection.slots()) {
            leftmostColumn = Math.min(leftmostColumn, slot.column());
        }

        HighlightedSlot chosen = null;
        for (HighlightedSlot slot : detection.slots()) {
            if (slot.column() != leftmostColumn) {
                continue;
            }
            if (chosen == null || slot.row() < chosen.row()) {
                chosen = slot;
            }
        }

        if (chosen != null) {
            Debug.log("selector: selected slot=" + chosen.slotId()
                    + " position=(" + chosen.x() + "," + chosen.y() + ")"
                    + " column=" + chosen.column() + " row=" + chosen.row()
                    + " signature=" + detection.signature());
        }
        return chosen;
    }

    /** Called only after a click has actually been dispatched. */
    public static void markClicked(String signature) {
        lastClickedSignature = signature == null ? "" : signature;
    }

    /** Called when no highlight is currently visible or when the screen closes. */
    public static void clear() {
        lastClickedSignature = "";
    }
}
