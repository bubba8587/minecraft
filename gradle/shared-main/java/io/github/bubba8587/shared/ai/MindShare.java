// dte:A4
package io.github.bubba8587.shared.ai;

import java.util.function.Function;

import net.fabricmc.loader.api.FabricLoader;

/** Publishes this mod's tracked minds to test code through Fabric's object share, key "<modid>:minds". */
final class MindShare {
	private MindShare() {
	}

	static void publish() {
		Function<Object, String> describe = Phases::describe;
		FabricLoader.getInstance().getObjectShare().putIfAbsent("@MOD_ID@:minds", describe);
	}
}
