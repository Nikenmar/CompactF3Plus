package net.nikenmar.compactf3plus.config;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A list of strings, such as the HUD line order. */
public final class ListOption extends Option {
    public final List<String> defaultValue;
    private List<String> memoryValue;
    private Supplier<List<String>> getter = () -> memoryValue;
    private Consumer<List<String>> setter = value -> memoryValue = value;

    ListOption(Section section, String key, List<String> defaultValue, String... comment) {
        super(section, key, comment);
        this.defaultValue = List.copyOf(defaultValue);
        this.memoryValue = this.defaultValue;
    }

    public List<String> get() {
        return getter.get();
    }

    public void set(List<String> value) {
        setter.accept(List.copyOf(value));
    }

    /** Hands storage over to a platform config system. */
    public void bind(Supplier<List<String>> getter, Consumer<List<String>> setter) {
        this.getter = getter;
        this.setter = setter;
    }

    @Override
    public void resetToDefault() {
        set(defaultValue);
    }
}
