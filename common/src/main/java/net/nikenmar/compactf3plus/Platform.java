package net.nikenmar.compactf3plus;

import io.netty.channel.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.network.Connection;

/**
 * The few things shared code needs from the loader: what Vanilla keeps private (NeoForge
 * patches in public accessors for it; Fabric reaches it through accessor mixins), and the
 * loader's own list of mods.
 * Common code is compiled against plain Vanilla precisely so a loader-only method cannot
 * slip in unnoticed and break the other loader.
 */
public interface Platform {

    /** The Netty channel behind a connection, or null if there is none. */
    Channel channel(Connection connection);

    /** The frustum the level was last rendered with, or null before the first frame. */
    Frustum frustum(Minecraft mc);

    /** The display name of the loaded mod with this id, or null if no mod has it. */
    String modName(String modId);
}
