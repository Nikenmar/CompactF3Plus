package net.nikenmar.compactf3plus.config;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class BoolOption extends Option {
    public final boolean defaultValue;
    private boolean memoryValue;
    private BooleanSupplier getter = () -> memoryValue;
    private Consumer<Boolean> setter = value -> memoryValue = value;

    BoolOption(Section section, String key, boolean defaultValue, String... comment) {
        super(section, key, comment);
        this.defaultValue = defaultValue;
        this.memoryValue = defaultValue;
    }

    public boolean get() {
        return getter.getAsBoolean();
    }

    public void set(boolean value) {
        setter.accept(value);
    }

    /** Hands storage over to a platform config system. */
    public void bind(BooleanSupplier getter, Consumer<Boolean> setter) {
        this.getter = getter;
        this.setter = setter;
    }

    @Override
    public void resetToDefault() {
        set(defaultValue);
    }
}
