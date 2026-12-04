package com.lazytoclick;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Off by default; enable with the JVM property -Dlazytoclick.debug=true. */
public final class Debug {
    private static final Logger LOGGER = LoggerFactory.getLogger("LazyToClick");
    public static final boolean ENABLED = Boolean.getBoolean("lazytoclick.debug");

    private Debug() {
    }

    public static void log(String message) {
        if (ENABLED) {
            LOGGER.info("[LazyToClick] {}", message);
        }
    }
}
