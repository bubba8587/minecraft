// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cauldron filled with Soulfire Lava: works in every dimension, burns with Soulfire, comparator signal 3. */
public class SoulfireLavaCauldronBlock extends AbstractCauldronBlock {
	private static final VoxelShape SHAPE_INSIDE = Block.column(12.0, 4.0, 15.0);
	private static final VoxelShape FILLED_SHAPE = Shapes.or(AbstractCauldronBlock.SHAPE, SHAPE_INSIDE);

	public SoulfireLavaCauldronBlock(Properties properties) {
		super(properties, SoulfireLava.CAULDRON_INTERACTIONS);
	}

	@Override
	protected double getContentHeight(BlockState state) {
		return 0.9375;
	}

	@Override
	public boolean isFull(BlockState state) {
		return true;
	}

	@Override
	protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
		return FILLED_SHAPE;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean intersects) {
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
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(12) == 0) {
			double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
			double y = pos.getY() + 0.95;
			double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
			level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 0.0, 0.03, 0.0);
		}
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return 3;
	}
}
