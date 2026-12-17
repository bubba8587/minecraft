// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Persistent world progression for The Beginning, attached to the Overworld. */
public final class BeginningState {
	public record GateLink(DimensionSlot slot, BlockPos pos, boolean axisX) {
		public static final Codec<GateLink> CODEC = RecordCodecBuilder.create(i -> i.group(
				DimensionSlot.CODEC.fieldOf("slot").forGetter(GateLink::slot),
				BlockPos.CODEC.fieldOf("pos").forGetter(GateLink::pos),
				Codec.BOOL.fieldOf("axis_x").forGetter(GateLink::axisX)).apply(i, GateLink::new));

		public Direction.Axis axis() {
			return axisX ? Direction.Axis.X : Direction.Axis.Z;
		}
	}

	public record Saved(boolean sanctuaryBuilt, List<DimensionSlot> visited, List<GateLink> links, boolean finalityUnlocked) {
		public static final Saved EMPTY = new Saved(false, List.of(), List.of(), false);
		public static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.optionalFieldOf("sanctuary_built", false).forGetter(Saved::sanctuaryBuilt),
				DimensionSlot.CODEC.listOf().optionalFieldOf("visited", List.of()).forGetter(Saved::visited),
				GateLink.CODEC.listOf().optionalFieldOf("links", List.of()).forGetter(Saved::links),
				Codec.BOOL.optionalFieldOf("finality_unlocked", false).forGetter(Saved::finalityUnlocked)).apply(i, Saved::new));
	}

	/** Temporary return spot for a player who entered through a summoned Totem of Unending gate. */
	public record ReturnAnchor(DimensionSlot slot, Vec3 pos) {
	}

	/** Runtime-only pocket gate placed by the Totem of Unending. */
	public record TempGate(DimensionSlot slot, List<BlockPos> cells, long expiresAt) {
	}

	private static final Map<UUID, Long> PORTAL_COOLDOWN = new HashMap<>();
	private static final Map<UUID, ReturnAnchor> RETURN_ANCHORS = new HashMap<>();
	private static final List<TempGate> TEMP_GATES = new ArrayList<>();

	private BeginningState() {
	}

	public static Saved read(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		Saved saved = overworld.getAttached(ModAttachments.BEGINNING_STATE);
		return saved != null ? saved : Saved.EMPTY;
	}

	public static void write(MinecraftServer server, Saved saved) {
		server.overworld().setAttached(ModAttachments.BEGINNING_STATE, saved);
	}

	public static boolean isVisited(MinecraftServer server, DimensionSlot slot) {
		return read(server).visited().contains(slot);
	}

	public static boolean markVisited(MinecraftServer server, DimensionSlot slot) {
		Saved cur = read(server);
		if (cur.visited().contains(slot)) {
			return false;
		}
		List<DimensionSlot> visited = new ArrayList<>(cur.visited());
		visited.add(slot);
		write(server, new Saved(cur.sanctuaryBuilt(), List.copyOf(visited), cur.links(), cur.finalityUnlocked()));
		return true;
	}

	public static Optional<GateLink> link(MinecraftServer server, DimensionSlot slot) {
		for (GateLink link : read(server).links()) {
			if (link.slot() == slot) {
				return Optional.of(link);
			}
		}
		return Optional.empty();
	}

	public static boolean isLinked(MinecraftServer server, DimensionSlot slot) {
		return link(server, slot).isPresent();
	}

	public static void setLink(MinecraftServer server, DimensionSlot slot, BlockPos pos, Direction.Axis axis) {
		Saved cur = read(server);
		Set<DimensionSlot> visited = EnumSet.noneOf(DimensionSlot.class);
		visited.addAll(cur.visited());
		visited.add(slot);
		Map<DimensionSlot, GateLink> map = new EnumMap<>(DimensionSlot.class);
		for (GateLink existing : cur.links()) {
			map.put(existing.slot(), existing);
		}
		map.put(slot, new GateLink(slot, pos.immutable(), axis == Direction.Axis.X));
		write(server, new Saved(cur.sanctuaryBuilt(), List.copyOf(visited), List.copyOf(map.values()), cur.finalityUnlocked()));
	}

	public static void markSanctuaryBuilt(MinecraftServer server) {
		Saved cur = read(server);
		if (!cur.sanctuaryBuilt()) {
			write(server, new Saved(true, cur.visited(), cur.links(), cur.finalityUnlocked()));
		}
	}

	public static void markFinalityUnlocked(MinecraftServer server) {
		Saved cur = read(server);
		if (!cur.finalityUnlocked()) {
			write(server, new Saved(cur.sanctuaryBuilt(), cur.visited(), cur.links(), true));
		}
	}

	public static boolean allAvailableLinked(MinecraftServer server) {
		for (DimensionSlot slot : DimensionSlot.values()) {
			if (slot.isAvailable(server) && !isLinked(server, slot)) {
				return false;
			}
		}
		return true;
	}

	public static boolean onPortalCooldown(UUID playerId, long gameTime) {
		Long until = PORTAL_COOLDOWN.get(playerId);
		return until != null && gameTime < until;
	}

	public static void setPortalCooldown(UUID playerId, long gameTime) {
		PORTAL_COOLDOWN.put(playerId, gameTime + BeginningTuning.PORTAL_COOLDOWN_TICKS);
	}

	public static void setReturnAnchor(UUID playerId, DimensionSlot slot, Vec3 pos) {
		RETURN_ANCHORS.put(playerId, new ReturnAnchor(slot, pos));
	}

	public static @Nullable ReturnAnchor consumeReturnAnchor(UUID playerId, DimensionSlot slot) {
		ReturnAnchor anchor = RETURN_ANCHORS.get(playerId);
		if (anchor != null && anchor.slot() == slot) {
			RETURN_ANCHORS.remove(playerId);
			return anchor;
		}
		return null;
	}

	public static void addTempGate(DimensionSlot slot, List<BlockPos> cells, long expiresAt) {
		TEMP_GATES.add(new TempGate(slot, List.copyOf(cells), expiresAt));
	}

	public static boolean isTempGateCell(DimensionSlot slot, BlockPos pos) {
		for (TempGate gate : TEMP_GATES) {
			if (gate.slot() == slot && gate.cells().contains(pos)) {
				return true;
			}
		}
		return false;
	}

	public static List<TempGate> tempGates() {
		return TEMP_GATES;
	}

	public static void clearRuntime() {
		PORTAL_COOLDOWN.clear();
		RETURN_ANCHORS.clear();
		TEMP_GATES.clear();
	}
}
