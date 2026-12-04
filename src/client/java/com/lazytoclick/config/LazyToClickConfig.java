package com.lazytoclick.config;

public class LazyToClickConfig {
    private boolean enabled = true;
    private int delay = 2;
    private DelayUnit delayUnit = DelayUnit.TICKS;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getDelay() {
        return delay;
    }

    public void setDelay(int delay) {
        this.delay = Math.max(1, Math.min(100, delay));
    }

    public DelayUnit getDelayUnit() {
        return delayUnit;
    }

    public void setDelayUnit(DelayUnit delayUnit) {
        this.delayUnit = delayUnit == null ? DelayUnit.TICKS : delayUnit;
    }

    public void validate() {
        if (delay < 1) {
            delay = 1;
        } else if (delay > 100) {
            delay = 100;
        }
        delayUnit = DelayUnit.parse(delayUnit == null ? null : delayUnit.name());
    }
}
