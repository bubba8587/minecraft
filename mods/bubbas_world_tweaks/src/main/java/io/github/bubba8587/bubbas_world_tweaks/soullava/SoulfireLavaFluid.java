// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import io.github.bubba8587.bubbas_world_tweaks.lava.ModParticles;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

/** Soulfire Lava fluid: Nether-speed lava with Soulfire burning, fire spread, and regular-lava reactions. */
public abstract class SoulfireLavaFluid extends FlowingFluid {
	@Override
	public Fluid getFlowing() {
		return SoulfireLava.FLOWING;
	}

	@Override
	public Fluid getSource() {
		return SoulfireLava.STILL;
	}

	@Override
	public Item getBucket() {
		return SoulfireLava.BUCKET;
	}

	@Override
	public void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
		BlockPos above = pos.above();
		if (level.getBlockState(above).isAir() && random.nextFloat() < WorldTweaksTuning.BUBBLE_CHANCE && SoulfireLava.soulSandUnder(level, pos)) {
			double surface = pos.getY() + state.getHeight(level, pos);
			level.addParticle(ModParticles.SOUL_LAVA_BUBBLE, pos.getX() + 0.15 + random.nextDouble() * 0.7, surface,
					pos.getZ() + 0.15 + random.nextDouble() * 0.7, 0.0, 0.0, 0.0);
		}
		if (level.getBlockState(above).isAir() && !level.getBlockState(above).isSolidRender()) {
			if (random.nextInt(40) == 0) {
				double x = pos.getX() + random.nextDouble();
				double y = pos.getY() + 1.0;
				double z = pos.getZ() + random.nextDouble();
				level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 0.0, 0.04, 0.0);
				if (random.nextInt(4) == 0) {
					level.playLocalSound(x, y, z, SoundEvents.LAVA_POP, SoundSource.AMBIENT, 0.2F + random.nextFloat() * 0.2F,
							0.7F + random.nextFloat() * 0.2F, false);
				}
			}
			if (random.nextInt(200) == 0) {
				level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), SoundEvents.LAVA_AMBIENT, SoundSource.AMBIENT,
						0.2F + random.nextFloat() * 0.2F, 0.85F + random.nextFloat() * 0.15F, false);
			}
		}
	}

	@Override
	public void randomTick(ServerLevel level, BlockPos pos, FluidState state, RandomSource random) {
		if (!level.getGameRules().get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER).equals(0)) {
			int tries = random.nextInt(3);
			if (tries > 0) {
				BlockPos p = pos;
				for (int i = 0; i < tries; i++) {
					p = p.offset(random.nextInt(3) - 1, 1, random.nextInt(3) - 1);
					if (!level.isLoaded(p)) {
						return;
					}
					BlockState s = level.getBlockState(p);
					if (s.isAir()) {
						if (hasFlammableNeighbor(level, p)) {
							level.setBlockAndUpdate(p, BaseFireBlock.getState(level, p));
							return;
						}
					} else if (!s.getCollisionShape(level, p).isEmpty()) {
						return;
					}
				}
			} else {
				for (int i = 0; i < 3; i++) {
					BlockPos p = pos.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
					if (!level.isLoaded(p)) {
						return;
					}
					if (level.isEmptyBlock(p.above()) && isFlammable(level, p)) {
						level.setBlockAndUpdate(p.above(), BaseFireBlock.getState(level, p.above()));
					}
				}
			}
		}
	}

	private static boolean hasFlammableNeighbor(LevelReader level, BlockPos pos) {
		for (Direction dir : Direction.values()) {
			if (isFlammable(level, pos.relative(dir))) {
				return true;
			}
		}
		return false;
	}

	private static boolean isFlammable(LevelReader level, BlockPos pos) {
		return !level.isOutsideBuildHeight(pos.getY()) && level.hasChunkAt(pos) && level.getBlockState(pos).ignitedByLava();
	}

	@Override
	protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier) {
		applier.apply(InsideBlockEffectType.LAVA_IGNITE);
		applier.runAfter(InsideBlockEffectType.LAVA_IGNITE, Entity::lavaHurt);
		if (level instanceof ServerLevel server) {
			SoulfireHook.tryTransformBlaze(server, entity);
			if (entity instanceof LivingEntity living && SoulfireHook.hasSoulguard(living)) {
				return;
			}
			SoulfireHook.igniteSoulfire(server, entity, 300);
		}
	}

	@Override
	public @Nullable ParticleOptions getDripParticle() {
		return ParticleTypes.SOUL_FIRE_FLAME;
	}

	@Override
	protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
		fizz(level, pos);
	}

	@Override
	public int getSlopeFindDistance(LevelReader level) {
		return 4;
	}

	@Override
	public BlockState createLegacyBlock(FluidState state) {
		return SoulfireLava.BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
	}

	@Override
	public boolean isSame(Fluid fluid) {
		return fluid == SoulfireLava.STILL || fluid == SoulfireLava.FLOWING;
	}

	@Override
	public int getDropOff(LevelReader level) {
		return 1;
	}

	@Override
	public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction dir) {
		return state.getHeight(level, pos) >= 0.44444445F && fluid.is(FluidTags.LAVA);
	}

	@Override
	public int getTickDelay(LevelReader level) {
		return 10;
	}

	@Override
	protected boolean canConvertToSource(ServerLevel level) {
		return false;
	}

	@Override
	protected void spreadTo(LevelAccessor level, BlockPos pos, BlockState state, Direction dir, FluidState fluidState) {
		FluidState target = level.getFluidState(pos);
		if (target.is(FluidTags.LAVA)) {
			BlockState made = target.isSource() ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.MAGMA_BLOCK.defaultBlockState();
			level.setBlock(pos, made, 3);
			fizz(level, pos);
			return;
		}
		super.spreadTo(level, pos, state, dir, fluidState);
	}

	static void fizz(LevelAccessor level, BlockPos pos) {
		level.levelEvent(1501, pos, 0);
	}

	@Override
	protected boolean isRandomlyTicking() {
		return true;
	}

	@Override
	protected float getExplosionResistance() {
		return 100.0F;
	}

	@Override
	public Optional<SoundEvent> getPickupSound() {
		return Optional.of(SoundEvents.BUCKET_FILL_LAVA);
	}

	public static class Flowing extends SoulfireLavaFluid {
		@Override
		protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
			super.createFluidStateDefinition(builder);
			builder.add(LEVEL);
		}

		@Override
		public int getAmount(FluidState state) {
			return state.getValue(LEVEL);
		}

		@Override
		public boolean isSource(FluidState state) {
			return false;
		}
	}

	public static class Source extends SoulfireLavaFluid {
		@Override
		public int getAmount(FluidState state) {
			return 8;
		}

		@Override
		public boolean isSource(FluidState state) {
			return true;
		}
	}
}
