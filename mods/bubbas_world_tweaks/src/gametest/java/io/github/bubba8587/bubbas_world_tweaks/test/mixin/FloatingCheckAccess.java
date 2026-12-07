// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The server's floating-kick check, for the held-aloft tests: its flag, its count, and the player tick that counts. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface FloatingCheckAccess {
	@Accessor("clientIsFloating")
	void bwtTest$setClientIsFloating(boolean floating);

	@Accessor("aboveGroundTickCount")
	int bwtTest$aboveGroundTickCount();

	@Invoker("tickPlayer")
	boolean bwtTest$tickPlayer();
}
