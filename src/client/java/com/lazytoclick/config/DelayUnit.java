package com.lazytoclick.config;

public enum DelayUnit {
    TICKS("Ticks"),
    MILLISECONDS("Milliseconds");

    private final String displayName;

    DelayUnit(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static DelayUnit parse(String value) {
        if (value == null) {
            return TICKS;
        }
        for (DelayUnit unit : values()) {
            if (unit.name().equalsIgnoreCase(value.trim())) {
                return unit;
            }
        }
        return TICKS;
    }
}
