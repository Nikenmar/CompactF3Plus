package net.nikenmar.compactf3plus.config;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class IntOption extends Option {
    public final int defaultValue;
    public final int min;
    public final int max;
    private int memoryValue;
    private IntSupplier getter = () -> memoryValue;
    private IntConsumer setter = value -> memoryValue = value;

    IntOption(Section section, String key, int defaultValue, int min, int max, String... comment) {
        super(section, key, comment);
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
        this.memoryValue = defaultValue;
    }

    public int get() {
        return getter.getAsInt();
    }

    /** Clamped, so a hand-edited file or a stray slider value can never go out of range. */
    public void set(int value) {
        setter.accept(Math.max(min, Math.min(max, value)));
    }

    /** Hands storage over to a platform config system. */
    public void bind(IntSupplier getter, IntConsumer setter) {
        this.getter = getter;
        this.setter = setter;
    }

    @Override
    public void resetToDefault() {
        set(defaultValue);
    }
}
