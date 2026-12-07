// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.advancement.EventTrigger;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

/** The shared site system: record a site on its chunk, check it when its blocks change or a player stands in it, pay once (specs/wanderings/README.md). */
public final class Sites {
	private Sites() {
	}

	/** Records a site on the chunk holding its block (worldgen and tests). */
	public static void add(ChunkAccess chunk, Site site) {
		List<Site> list = new ArrayList<>(chunk.getAttachedOrElse(ModAttachments.SITES, List.of()));
		list.add(site);
		chunk.setAttached(ModAttachments.SITES, List.copyOf(list));
	}

	/** The sites recorded on the chunk holding this position. */
	public static List<Site> at(ServerLevel level, BlockPos pos) {
		return level.getChunkAt(pos).getAttachedOrElse(ModAttachments.SITES, List.of());
	}

	/** After any block change on the server: an unsolved site that watches this block and is now solved pays out. */
	public static void blockChanged(ServerLevel level, BlockPos pos, BlockState old, BlockState now) {
		if (old == now) {
			return;
		}
		LevelChunk chunk = level.getChunkAt(pos);
		List<Site> sites = chunk.getAttached(ModAttachments.SITES);
		if (sites == null) {
			return;
		}
		for (int i = 0; i < sites.size(); i++) {
			Site site = sites.get(i);
			if (!site.solved() && site.watches(pos) && site.solvedIn(level)) {
				solve(level, chunk, sites, i);
				return;
			}
		}
	}

	/** Once a second per player, from vanilla's location check: a player standing in the middle of a ring solves it. */
	public static void playerChecked(ServerPlayer player) {
		if (!EntitySelector.NO_SPECTATORS.test(player)) {
			return;
		}
		ServerLevel level = player.level();
		BlockPos feet = player.blockPosition();
		LevelChunk chunk = level.getChunkAt(feet);
		List<Site> sites = chunk.getAttached(ModAttachments.SITES);
		if (sites == null) {
			return;
		}
		for (int i = 0; i < sites.size(); i++) {
			Site site = sites.get(i);
			if (!site.solved() && site.solvedByStandingAt(feet)) {
				solve(level, chunk, sites, i);
				return;
			}
		}
	}

	private static void solve(ServerLevel level, LevelChunk chunk, List<Site> sites, int i) {
		Site site = sites.get(i);
		List<Site> list = new ArrayList<>(sites);
		list.set(i, site.asSolved());
		chunk.setAttached(ModAttachments.SITES, List.copyOf(list));
		chunk.markUnsaved();
		pay(level, site);
		if (site.kind() == Site.Kind.RUNE_PATTERN) {
			RuneLink.solved(level, site, site.payAt(level));
		}
	}

	/** After a Chisel carving (Totems & Artifacts): an unsolved rune pattern whose blank this is, now matching, pays out. */
	public static void runeCarved(ServerLevel level, BlockPos pos) {
		LevelChunk chunk = level.getChunkAt(pos);
		List<Site> sites = chunk.getAttached(ModAttachments.SITES);
		if (sites == null) {
			return;
		}
		for (int i = 0; i < sites.size(); i++) {
			Site site = sites.get(i);
			if (!site.solved() && site.kind() == Site.Kind.RUNE_PATTERN && site.watches(pos) && site.solvedIn(level)) {
				solve(level, chunk, sites, i);
				return;
			}
		}
	}

	/** When a player falls into water (vanilla's fall distance, read just before entering the water clears it): a lily pad dive's middle solves it. */
	public static void playerSplashed(ServerPlayer player, double fall) {
		if (!EntitySelector.NO_SPECTATORS.test(player)) {
			return;
		}
		ServerLevel level = player.level();
		BlockPos feet = player.blockPosition();
		LevelChunk chunk = level.getChunkAt(feet);
		List<Site> sites = chunk.getAttached(ModAttachments.SITES);
		if (sites == null) {
			return;
		}
		for (int i = 0; i < sites.size(); i++) {
			Site site = sites.get(i);
			if (!site.solved() && site.solvedByDivingAt(feet, fall)) {
				solve(level, chunk, sites, i);
				return;
			}
		}
	}

	/** A Wanderite pops out of the site with a short rising chime tune and a burst of sparkles. */
	private static void pay(ServerLevel level, Site site) {
		BlockPos pos = site.payAt(level);
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.3;
		double z = pos.getZ() + 0.5;
		ItemEntity item = new ItemEntity(level, x, y, z, new ItemStack(ModItems.WANDERITE), 0, 0.25, 0);
		item.setDefaultPickUpDelay();
		level.addFreshEntity(item);
		int[] notes = WanderingsTuning.SOLVE_TUNE;
		for (int i = 0; i < notes.length; i++) {
			TUNE.add(new Note(level, pos, notes[i], i == notes.length - 1, level.getGameTime() + (long) i * WanderingsTuning.SOLVE_NOTE_TICKS));
		}
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3, z, WanderingsTuning.SOLVE_PARTICLES, 0.5, 0.5, 0.5, 0);
		level.sendParticles(ParticleTypes.END_ROD, x, y + 0.3, z, WanderingsTuning.SOLVE_SPARKLES, 0.2, 0.3, 0.2, WanderingsTuning.SOLVE_SPARKLE_SPEED);
		level.sendParticles(ParticleTypes.WAX_ON, x, y + 0.3, z, WanderingsTuning.SOLVE_SPARKLES, 0.4, 0.4, 0.4, 0);
		EventTrigger.awardIn(level, new AABB(pos).inflate(WanderingsTuning.SOLVE_CREDIT_RANGE), solvedEvent(site.kind()));
	}

	/** The advancement event a solved site of this kind sends to the players around it. */
	public static String solvedEvent(Site.Kind kind) {
		return "solved_" + kind.getSerializedName();
	}

	/** The solve tune's notes still to play: a chime per note block note, the last one doubled by a bell. */
	private record Note(ServerLevel level, BlockPos pos, int note, boolean last, long due) {
	}

	private static final List<Note> TUNE = new ArrayList<>();

	/** When the server stops: notes still to play are dropped. */
	public static void dropTune() {
		TUNE.clear();
	}

	/** Each level tick: plays the tune's notes that are due in this level. */
	public static void playTune(ServerLevel level) {
		if (TUNE.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		TUNE.removeIf(n -> {
			if (n.level() != level || n.due() > now) {
				return false;
			}
			float pitch = NoteBlock.getPitchFromNote(n.note());
			level.playSound(null, n.pos(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, WanderingsTuning.SOLVE_VOLUME, pitch);
			if (n.last()) {
				level.playSound(null, n.pos(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, WanderingsTuning.SOLVE_VOLUME, pitch);
			}
			return true;
		});
	}
}
