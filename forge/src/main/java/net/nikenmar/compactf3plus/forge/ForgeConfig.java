package net.nikenmar.compactf3plus.forge;

import net.minecraftforge.common.ForgeConfigSpec;
import net.nikenmar.compactf3plus.config.BoolOption;
import net.nikenmar.compactf3plus.config.HudOptions;
import net.nikenmar.compactf3plus.config.IntOption;
import net.nikenmar.compactf3plus.config.Option;

/**
 * Builds the Forge client config from {@link HudOptions}: the same
 * {@code compactf3plus-client.toml} layout the NeoForge build writes.
 */
final class ForgeConfig {

    static ForgeConfigSpec build() {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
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
                ForgeConfigSpec.BooleanValue value = builder.define(bool.key, bool.defaultValue);
                bool.bind(value::get, value::set);
            } else if (option instanceof IntOption integer) {
                ForgeConfigSpec.IntValue value = builder.defineInRange(integer.key, integer.defaultValue,
                        integer.min, integer.max);
                integer.bind(value::get, value::set);
            }
        }
        if (current != null)
            builder.pop();

        ForgeConfigSpec spec = builder.build();
        HudOptions.setSaver(spec::save);
        return spec;
    }

    private ForgeConfig() {
    }
}
