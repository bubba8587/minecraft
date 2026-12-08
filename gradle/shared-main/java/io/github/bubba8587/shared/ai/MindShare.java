// dte:A4
package io.github.bubba8587.shared.ai;

import java.util.function.Function;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Publishes this mod's tracked minds to test code through Fabric's object share, key "<modid>:minds", and forgets them on server stop. */
final class MindShare {
	private MindShare() {
	}

	static void publish() {
		Function<Object, String> describe = Phases::describe;
		FabricLoader.getInstance().getObjectShare().putIfAbsent("@MOD_ID@:minds", describe);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Phases.clearAll());
	}
}
