package net.nikenmar.compactf3plus.neoforge;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.nikenmar.compactf3plus.config.BoolOption;
import net.nikenmar.compactf3plus.config.HudOptions;
import net.nikenmar.compactf3plus.config.IntOption;
import net.nikenmar.compactf3plus.config.ListOption;
import net.nikenmar.compactf3plus.config.Option;

import java.util.Collections;
import java.util.List;

/**
 * Builds the NeoForge client config from {@link HudOptions} and binds every option to its
 * spec value. Produces {@code compactf3plus-client.toml} with the same sections and keys
 * as the single-loader builds, so existing files keep their settings.
 */
final class NeoForgeConfig {

    static ModConfigSpec build() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        Option.Section current = null;
        for (Option option : HudOptions.all()) {
            if (option.section != current) {
                if (current != null)
                    builder.pop();
                builder.comment(option.section.comment).push(option.section.key);
                current = option.section;
            }
            builder.comment(option.comment);
            if (option instanceof BoolOption bool) {
                ModConfigSpec.BooleanValue value = builder.define(bool.key, bool.defaultValue);
                bool.bind(value::get, value::set);
            } else if (option instanceof IntOption integer) {
                ModConfigSpec.IntValue value = builder.defineInRange(integer.key, integer.defaultValue,
                        integer.min, integer.max);
                integer.bind(value::get, value::set);
            } else if (option instanceof ListOption list) {
                ModConfigSpec.ConfigValue<List<? extends String>> value = builder.defineListAllowEmpty(list.key,
                        list.defaultValue, () -> "", element -> element instanceof String);
                list.bind(() -> Collections.unmodifiableList(value.get()), value::set);
            }
        }
        if (current != null)
            builder.pop();

        ModConfigSpec spec = builder.build();
        HudOptions.setSaver(spec::save);
        return spec;
    }

    private NeoForgeConfig() {
    }
}
