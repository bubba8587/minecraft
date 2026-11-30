// dte:A2
package io.github.bubba8587.shared.test.mixin;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test isolation (specs/quality.md "Test isolation"): clock and weather stand still on the game test server. */
@Mixin(GameTestServer.class)
abstract class FrozenClockMixin {
	@Inject(method = "startTests", at = @At("HEAD"))
	private void sharedTest$freezeClock(ServerLevel level, CallbackInfo ci) {
		MinecraftServer server = level.getServer();
		server.getGlobalGameRules().set(GameRules.ADVANCE_TIME, false, server);
		server.getGlobalGameRules().set(GameRules.ADVANCE_WEATHER, false, server);
		server.setWeatherParameters(12000, 0, false, false);
	}
}
