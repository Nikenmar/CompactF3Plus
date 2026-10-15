package net.nikenmar.compactf3plus.mixin;

import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The Netty channel the ~TPS estimator listens on; vanilla keeps it private. */
@Mixin(Connection.class)
public interface ConnectionAccessor {

    @Accessor("channel")
    Channel compactf3plus$channel();
}
