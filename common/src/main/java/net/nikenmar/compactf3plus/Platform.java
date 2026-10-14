package net.nikenmar.compactf3plus;

import io.netty.channel.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.network.Connection;

/**
 * The few things shared code needs that Vanilla keeps private. NeoForge and Forge both
 * patch in public accessors for them; Fabric reaches them through accessor mixins.
 * Common code is compiled against plain Vanilla precisely so a loader-only method cannot
 * slip in unnoticed and break the other loaders.
 */
public interface Platform {

    /** The Netty channel behind a connection, or null if there is none. */
    Channel channel(Connection connection);

    /** The frustum the level was last rendered with, or null before the first frame. */
    Frustum frustum(Minecraft mc);
}
