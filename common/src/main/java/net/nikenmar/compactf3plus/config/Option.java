package net.nikenmar.compactf3plus.config;

/**
 * One setting, declared once in {@link HudOptions} and stored wherever the platform
 * decides. Until a platform binds it to its own config system, an option keeps its value
 * in memory, which is exactly what a plain-file backend (Fabric's JSON) wants.
 */
public abstract sealed class Option permits BoolOption, IntOption, ListOption {
    public final Section section;
    public final String key;
    /** One entry per comment line, as written into the config file. */
    public final String[] comment;

    Option(Section section, String key, String... comment) {
        this.section = section;
        this.key = key;
        this.comment = comment;
    }

    /** The comment as one paragraph, for tooltips. */
    public String description() {
        return String.join(" ", comment);
    }

    public abstract void resetToDefault();

    /** Config file sections, in file order. The names match the pre-multiloader TOML keys. */
    public enum Section {
        SECTIONS("sections", "HUD Section Toggles"),
        VISUALS("visuals", "Visual Settings"),
        POSITION("position", "HUD Position"),
        ORDER("order", "HUD Line Order");

        public final String key;
        public final String comment;

        Section(String key, String comment) {
            this.key = key;
            this.comment = comment;
        }
    }
}
