// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** "SIFT" shown as a quiet title to a player who walks out to the end of the dissolving south stub (specs/totems-artifacts/the-beginning.md). */
public final class BeginningSiftHint {
	private static final Set<UUID> INSIDE = new HashSet<>();
	private static final Map<UUID, Long> LAST_SHOWN = new HashMap<>();
	private static @Nullable BlockPos stubEnd;

	private BeginningSiftHint() {
	}

	/** The last piece of the south stub on the deck line, read from the canonical layout. */
	public static synchronized BlockPos stubEnd() {
		if (stubEnd == null) {
			int deck = BeginningTuning.PLAZA_Y;
			stubEnd = BeginningSanctuaryBuilder.sanctuaryLayout().keySet().stream()
					.filter(p -> p.getX() == 0 && p.getZ() > BeginningTuning.PLAZA_RADIUS
							&& p.getY() <= deck && p.getY() >= deck - BeginningTuning.SIFT_HINT_STUB_DROP)
					.max(java.util.Comparator.comparingInt(BlockPos::getZ))
					.orElse(new BlockPos(0, deck, BeginningTuning.PLAZA_RADIUS));
		}
		return stubEnd;
	}

	/** The box round the stub's end that counts as having walked out to it. */
	public static AABB zone() {
		BlockPos end = stubEnd();
		int r = BeginningTuning.SIFT_HINT_RADIUS;
		return new AABB(end.getX() - r, end.getY() - r, end.getZ() - r, end.getX() + 1 + r, end.getY() + 1 + r, end.getZ() + 1 + r);
	}

	/** Periodic check in The Beginning. */
	public static void tick(ServerLevel level) {
		if (level.getGameTime() % BeginningTuning.SIFT_HINT_CHECK_TICKS == 0) {
			check(level, level.getGameTime());
		}
	}

	/** Shows the title to players who have just come into the zone and are off cooldown; returns them. */
	public static List<ServerPlayer> check(ServerLevel level, long now) {
		List<ServerPlayer> inside = level.getEntitiesOfClass(ServerPlayer.class, zone(), EntitySelector.NO_SPECTATORS);
		Set<UUID> nowInside = new HashSet<>();
		List<ServerPlayer> shown = new ArrayList<>();
		for (ServerPlayer player : inside) {
			UUID id = player.getUUID();
			nowInside.add(id);
			if (INSIDE.contains(id)) {
				continue;
			}
			Long last = LAST_SHOWN.get(id);
			if (last != null && now - last < BeginningTuning.SIFT_HINT_COOLDOWN_TICKS) {
				continue;
			}
			LAST_SHOWN.put(id, now);
			show(player);
			shown.add(player);
		}
		INSIDE.clear();
		INSIDE.addAll(nowInside);
		return shown;
	}

	private static void show(ServerPlayer player) {
		player.connection.send(new ClientboundSetTitlesAnimationPacket(BeginningTuning.SIFT_HINT_FADE_IN_TICKS,
				BeginningTuning.SIFT_HINT_STAY_TICKS, BeginningTuning.SIFT_HINT_FADE_OUT_TICKS));
		player.connection.send(new ClientboundSetTitleTextPacket(
				Component.translatable("title.bubbas_totems_artifacts.sift").withStyle(ChatFormatting.GRAY)));
	}

	public static void clear() {
		INSIDE.clear();
		LAST_SHOWN.clear();
	}
}
