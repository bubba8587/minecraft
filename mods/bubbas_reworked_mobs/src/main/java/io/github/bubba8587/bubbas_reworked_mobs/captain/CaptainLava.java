// dte:C1,B15,B22
package io.github.bubba8587.bubbas_reworked_mobs.captain;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The captain's soul lava (specs/wither-captain.md "Soul lava"): pools welled up in its summoning phase, drained after. */
final class CaptainLava {
	private static final String PLACED_KEY = "bubbas_reworked_mobs:soul_lava";
	private static final Identifier SOULFIRE_LAVA = Identifier.fromNamespaceAndPath("bubbas_world_tweaks", "soulfire_lava");

	private record Warning(BlockPos pos, int due) {
	}

	private final WitherCaptain captain;
	private final List<Warning> warnings = new ArrayList<>();
	private final List<BlockPos> placed = new ArrayList<>();
	private int pools;
	private int warned;

	CaptainLava(WitherCaptain captain) {
		this.captain = captain;
	}

	/** A new phase: how many pools this time. */
	void start() {
		this.warnings.clear();
		this.warned = 0;
		this.pools = Mth.nextInt(this.captain.getRandom(), CaptainTuning.LAVA_POOLS_MIN, CaptainTuning.LAVA_POOLS_MAX);
	}

	/** The phase is over: no more pools. */
	void stop() {
		this.warnings.clear();
		this.pools = 0;
	}

	/** One summoning tick: warn the next spot, well up those whose warning is over. */
	void tick(ServerLevel level, int phaseTicks) {
		if (this.warned < this.pools && phaseTicks >= CaptainTuning.FIRST_LAVA_DELAY + this.warned * CaptainTuning.LAVA_INTERVAL) {
			BlockPos spot = this.findSpot(level);
			if (spot != null) {
				this.warned++;
				this.warnings.add(new Warning(spot, phaseTicks + CaptainTuning.LAVA_WARNING));
				level.playSound(null, spot, SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.2F, 0.6F);
			}
		}
		for (int i = this.warnings.size() - 1; i >= 0; i--) {
			Warning warning = this.warnings.get(i);
			BlockPos pos = warning.pos();
			if (phaseTicks < warning.due()) {
				if (phaseTicks % 3 == 0) {
					level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 2, 0.3, 0.05, 0.3, 0.02);
					level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.01);
				}
				continue;
			}
			this.warnings.remove(i);
			this.wellUp(level, pos);
		}
	}

	/** Its lava drained: each source it placed that is still there goes, and the flow recedes as lava does. */
	void drain(Level level) {
		Fluid lava = soulfireLava().defaultBlockState().getFluidState().getType();
		for (BlockPos pos : this.placed) {
			if (level.isLoaded(pos) && level.getFluidState(pos).isSourceOfType(lava)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				level.levelEvent(1501, pos, 0);
			}
		}
		this.placed.clear();
	}

	boolean hasPlaced() {
		return !this.placed.isEmpty();
	}

	/** Its sources still out (tests). */
	List<BlockPos> placed() {
		return List.copyOf(this.placed);
	}

	void save(ValueOutput output) {
		if (!this.placed.isEmpty()) {
			output.store(PLACED_KEY, BlockPos.CODEC.listOf(), List.copyOf(this.placed));
		}
	}

	void load(ValueInput input) {
		this.placed.clear();
		input.read(PLACED_KEY, BlockPos.CODEC.listOf()).ifPresent(this.placed::addAll);
	}

	/** Its first pool at its feet; the rest floor spots round it, towards its target, clear for lava. */
	private @Nullable BlockPos findSpot(ServerLevel level) {
		BlockPos feet = this.captain.blockPosition();
		if (this.warned == 0 && clearForLava(level, feet)) {
			return feet;
		}
		LivingEntity target = this.captain.getTarget();
		for (int i = 0; i < CaptainTuning.LAVA_TRIES; i++) {
			Vec3 spot = target != null
					? LandRandomPos.getPosTowards(this.captain, CaptainTuning.LAVA_RANGE, CaptainTuning.LAVA_RANGE_Y, target.position())
					: LandRandomPos.getPos(this.captain, CaptainTuning.LAVA_RANGE, CaptainTuning.LAVA_RANGE_Y);
			if (spot == null) {
				continue;
			}
			BlockPos pos = BlockPos.containing(spot);
			if (this.free(level, pos)) {
				return pos;
			}
		}
		// its own lava spreading over the floor (vanilla's land search shuns lava): a floor spot under the flow
		for (BlockPos pos : BlockPos.randomBetweenClosed(this.captain.getRandom(), CaptainTuning.LAVA_TRIES,
				feet.getX() - CaptainTuning.LAVA_RANGE, feet.getY(), feet.getZ() - CaptainTuning.LAVA_RANGE,
				feet.getX() + CaptainTuning.LAVA_RANGE, feet.getY(), feet.getZ() + CaptainTuning.LAVA_RANGE)) {
			if (this.free(level, pos) && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
				return pos.immutable();
			}
		}
		return null;
	}

	private boolean free(Level level, BlockPos pos) {
		return this.warnings.stream().noneMatch(w -> w.pos().equals(pos)) && clearForLava(level, pos);
	}

	/** Open, or only lava flowing over it: never a source. */
	private static boolean clearForLava(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		var fluid = level.getFluidState(pos);
		return (fluid.isEmpty() || !fluid.isSource() && fluid.is(net.minecraft.tags.FluidTags.LAVA)) && state.canBeReplaced();
	}

	/** The lava wells up: a source in the Nether with mob griefing on; soul wisps anywhere else (the bucket's rule). */
	private void wellUp(ServerLevel level, BlockPos pos) {
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.3;
		double z = pos.getZ() + 0.5;
		boolean lava = level.dimension() == Level.NETHER && level.getGameRules().get(GameRules.MOB_GRIEFING) && clearForLava(level, pos);
		if (lava) {
			level.setBlock(pos, soulfireLava().defaultBlockState(), Block.UPDATE_ALL);
			this.placed.add(pos.immutable());
			level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.HOSTILE, 1.0F, 0.7F);
		} else {
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.6F, 2.0F);
		}
		level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 14, 0.35, 0.2, 0.35, 0.05);
		level.sendParticles(ParticleTypes.SOUL, x, y, z, 5, 0.3, 0.2, 0.3, 0.03);
	}

	/** World Tweaks' Soulfire Lava block (a required mod, B22). */
	static Block soulfireLava() {
		return BuiltInRegistries.BLOCK.getValue(SOULFIRE_LAVA);
	}
}
