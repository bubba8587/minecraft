// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * World-wide persistent progression for The Beginning dimension, stored in the Overworld's SavedData
 * (specs/totems-artifacts/the-beginning.md).
 */
public class BeginningState extends SavedData {
	/** A temporary portal opened by the Totem of Unending. */
	public record TempPortal(Identifier dimension, List<BlockPos> blocks, long expiresAt) {
		public static final Codec<TempPortal> CODEC = RecordCodecBuilder.create(i -> i.group(
				Identifier.CODEC.fieldOf("dimension").forGetter(TempPortal::dimension),
				BlockPos.CODEC.listOf().fieldOf("blocks").forGetter(TempPortal::blocks),
				Codec.LONG.fieldOf("expires_at").forGetter(TempPortal::expiresAt)
		).apply(i, TempPortal::new));
	}

	/**
	 * Sanctuary layout version: 4 Finality's floor and no amethyst in the core; 3 the isles (undersides, gate islands,
	 * real clouds); 2 12 plinths and the dissolving south; 1 the 5x5 gate frame; 0 (absent) the 4x5 frame.
	 */
	public static final int LAYOUT_VERSION = 4;

	public static final Codec<BeginningState> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.BOOL.optionalFieldOf("sanctuary_built", false).forGetter(s -> s.sanctuaryBuilt),
			Codec.INT.optionalFieldOf("layout_version", 0).forGetter(s -> s.layoutVersion),
			Codec.BOOL.optionalFieldOf("finality_unlocked", false).forGetter(s -> s.finalityUnlocked),
			Identifier.CODEC.listOf().optionalFieldOf("revealed", List.of()).forGetter(s -> List.copyOf(s.revealed)),
			Identifier.CODEC.listOf().optionalFieldOf("linked", List.of()).forGetter(s -> List.copyOf(s.linked)),
			Codec.unboundedMap(Identifier.CODEC, BlockPos.CODEC).optionalFieldOf("return_gates", Map.of()).forGetter(s -> Map.copyOf(s.returnGates)),
			Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.unboundedMap(Identifier.CODEC, BlockPos.CODEC))
					.optionalFieldOf("player_return_gates", Map.of()).forGetter(s -> Map.copyOf(s.playerReturnGates)),
			TempPortal.CODEC.listOf().optionalFieldOf("temp_portals", List.of()).forGetter(s -> List.copyOf(s.tempPortals))
	).apply(i, BeginningState::new));

	public static final SavedDataType<BeginningState> TYPE = new SavedDataType<>(
			BubbasTotemsArtifacts.id("the_beginning"), BeginningState::new, CODEC, null);

	private boolean sanctuaryBuilt;
	private int layoutVersion = LAYOUT_VERSION;
	private boolean finalityUnlocked;
	private final Set<Identifier> revealed = new LinkedHashSet<>();
	private final Set<Identifier> linked = new LinkedHashSet<>();
	private final Map<Identifier, BlockPos> returnGates = new HashMap<>();
	private final Map<UUID, Map<Identifier, BlockPos>> playerReturnGates = new HashMap<>();
	private final List<TempPortal> tempPortals = new ArrayList<>();

	public BeginningState() {
	}

	private BeginningState(boolean sanctuaryBuilt, int layoutVersion, boolean finalityUnlocked, List<Identifier> revealed,
			List<Identifier> linked, Map<Identifier, BlockPos> returnGates, Map<UUID, Map<Identifier, BlockPos>> playerReturnGates,
			List<TempPortal> tempPortals) {
		this.sanctuaryBuilt = sanctuaryBuilt;
		this.layoutVersion = layoutVersion;
		playerReturnGates.forEach((id, gates) -> this.playerReturnGates.put(id, new HashMap<>(gates)));
		this.finalityUnlocked = finalityUnlocked;
		this.revealed.addAll(revealed);
		this.linked.addAll(linked);
		this.returnGates.putAll(returnGates);
		this.tempPortals.addAll(tempPortals);
	}

	public static BeginningState get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public boolean isSanctuaryBuilt() {
		return sanctuaryBuilt;
	}

	public void markSanctuaryBuilt() {
		if (!sanctuaryBuilt) {
			sanctuaryBuilt = true;
			layoutVersion = LAYOUT_VERSION;
			setDirty();
		}
	}

	/** Whether a built sanctuary predates the current layout (its gates need rebuilding). */
	public boolean needsLayoutMigration() {
		return sanctuaryBuilt && layoutVersion < LAYOUT_VERSION;
	}

	public void markLayoutCurrent() {
		if (layoutVersion != LAYOUT_VERSION) {
			layoutVersion = LAYOUT_VERSION;
			setDirty();
		}
	}

	/** Test hook: marks the built sanctuary as an old layout. */
	public void markLayoutVersion(int version) {
		layoutVersion = version;
		setDirty();
	}

	public boolean isFinalityUnlocked() {
		return finalityUnlocked;
	}

	public boolean unlockFinality() {
		if (finalityUnlocked) {
			return false;
		}
		finalityUnlocked = true;
		setDirty();
		return true;
	}

	public boolean isRevealed(Identifier dimension) {
		return revealed.contains(dimension);
	}

	public boolean reveal(Identifier dimension) {
		if (revealed.add(dimension)) {
			setDirty();
			return true;
		}
		return false;
	}

	public boolean isLinked(Identifier dimension) {
		return linked.contains(dimension);
	}

	public boolean link(Identifier dimension) {
		boolean changed = revealed.add(dimension);
		if (linked.add(dimension)) {
			changed = true;
		}
		if (changed) {
			setDirty();
		}
		return changed;
	}

	/** Test hook: forgets a link (the dimension stays revealed). */
	public void unlink(Identifier dimension) {
		if (linked.remove(dimension)) {
			setDirty();
		}
	}

	/** Whether all currently available vanilla dimensions (Overworld, Nether, End) are linked. */
	public boolean allAvailableDimensionsLinked() {
		return isLinked(BeginningTuning.OVERWORLD_ID)
				&& isLinked(BeginningTuning.NETHER_ID)
				&& isLinked(BeginningTuning.END_ID);
	}

	/** The world-wide fallback exit for a dimension: the last carved gate anyone entered from there. */
	public void setReturnGate(Identifier dimension, BlockPos pos) {
		returnGates.put(dimension, pos.immutable());
		setDirty();
	}

	public @Nullable BlockPos getReturnGate(Identifier dimension) {
		return returnGates.get(dimension);
	}

	/** One player's own exit for a dimension: the gate or pocket gate they last entered from there. */
	public void setReturnGate(UUID player, Identifier dimension, BlockPos pos) {
		playerReturnGates.computeIfAbsent(player, k -> new HashMap<>()).put(dimension, pos.immutable());
		setDirty();
	}

	/** A player's own exit for a dimension, else the world-wide fallback, else null. */
	public @Nullable BlockPos getReturnGate(UUID player, Identifier dimension) {
		Map<Identifier, BlockPos> own = playerReturnGates.get(player);
		BlockPos pos = own != null ? own.get(dimension) : null;
		return pos != null ? pos : returnGates.get(dimension);
	}

	public List<TempPortal> tempPortals() {
		return tempPortals;
	}

	public void addTempPortal(Identifier dimension, List<BlockPos> blocks, long expiresAt) {
		tempPortals.add(new TempPortal(dimension, List.copyOf(blocks), expiresAt));
		setDirty();
	}

	public boolean isTempPortalBlock(Identifier dimension, BlockPos pos) {
		for (TempPortal tp : tempPortals) {
			if (tp.dimension().equals(dimension) && tp.blocks().contains(pos)) {
				return true;
			}
		}
		return false;
	}

	public boolean removeExpiredTempPortals(Identifier dimension, long gameTime, java.util.function.Consumer<BlockPos> onExpire) {
		boolean changed = false;
		var it = tempPortals.iterator();
		while (it.hasNext()) {
			TempPortal tp = it.next();
			if (tp.dimension().equals(dimension) && gameTime >= tp.expiresAt()) {
				for (BlockPos pos : tp.blocks()) {
					onExpire.accept(pos);
				}
				it.remove();
				changed = true;
			}
		}
		if (changed) {
			setDirty();
		}
		return changed;
	}
}
