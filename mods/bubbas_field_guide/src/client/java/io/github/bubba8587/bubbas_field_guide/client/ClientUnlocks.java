package io.github.bubba8587.bubbas_field_guide.client;

import java.util.function.Predicate;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.Identifier;

/**
 * Which advancements this player has done, as the client knows them: the server sends every done advancement, display or
 * not, hidden or not (vanilla's AdvancementVisibilityEvaluator shows a node once it is done).
 */
public final class ClientUnlocks {
	private ClientUnlocks() {
	}

	public static Predicate<Identifier> done(Minecraft minecraft) {
		ClientPacketListener connection = minecraft.getConnection();
		if (connection == null) {
			return id -> false;
		}
		ClientAdvancements advancements = connection.getAdvancements();
		return id -> {
			AdvancementHolder holder = advancements.get(id);
			AdvancementProgress progress = holder == null ? null : advancements.progress().get(holder);
			return progress != null && progress.isDone();
		};
	}
}
