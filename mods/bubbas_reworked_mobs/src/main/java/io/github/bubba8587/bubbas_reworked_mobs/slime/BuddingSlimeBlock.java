// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Budding Slime block (specs/slimes.md): embedded in Slime Geodes like Budding Amethyst;
 * unmovable, drops nothing, and periodically spits out Small Slimes into an adjacent air space.
 */
public class BuddingSlimeBlock extends Block {
	private static final Direction[] DIRECTIONS = Direction.values();

	public BuddingSlimeBlock(Properties properties) {
		super(properties);
	}

	/** Spawns one Small Slime into a random open face beside this bud; returns it or null if boxed in. */
	public static @Nullable Slime spawnSmallSlime(ServerLevel level, BlockPos budPos, RandomSource random) {
		int start = random.nextInt(DIRECTIONS.length);
		for (int i = 0; i < DIRECTIONS.length; i++) {
			Direction dir = DIRECTIONS[(start + i) % DIRECTIONS.length];
			BlockPos spot = budPos.relative(dir);
			if (!level.getBlockState(spot).getCollisionShape(level, spot).isEmpty() || !level.getFluidState(spot).isEmpty()) {
				continue;
			}
			Slime slime = EntityTypes.SLIME.create(level, EntitySpawnReason.SPAWNER);
			if (slime == null) {
				return null;
			}
			slime.setSize(1, true);
			slime.setPos(spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5);
			slime.setDeltaMovement(dir.getStepX() * 0.18, Math.max(0.15, dir.getStepY() * 0.22), dir.getStepZ() * 0.18);
			level.addFreshEntity(slime);
			level.playSound(null, budPos, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 0.85F, 1.35F);
			level.sendParticles(ParticleTypes.ITEM_SLIME, spot.getX() + 0.5, spot.getY() + 0.35, spot.getZ() + 0.5,
					10, 0.2, 0.2, 0.2, 0.05);
			return slime;
		}
		return null;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(14) == 0) {
			Direction dir = DIRECTIONS[random.nextInt(DIRECTIONS.length)];
			BlockPos beside = pos.relative(dir);
			if (level.getBlockState(beside).isAir()) {
				level.addParticle(ParticleTypes.ITEM_SLIME,
						pos.getX() + 0.5 + dir.getStepX() * 0.55,
						pos.getY() + 0.5 + dir.getStepY() * 0.55,
						pos.getZ() + 0.5 + dir.getStepZ() * 0.55,
						0.0, 0.02, 0.0);
			}
		}
	}
}
