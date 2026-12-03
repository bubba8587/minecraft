// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Soulfire Lava Bucket: places in the Nether, evaporates into cyan soul wisps in the Overworld and End. */
public class SoulfireLavaBucketItem extends BucketItem {
	public SoulfireLavaBucketItem(Fluid fluid, Properties properties) {
		super(fluid, properties);
	}

	@Override
	public boolean emptyContents(@Nullable LivingEntity entity, Level level, BlockPos pos, @Nullable BlockHitResult hit) {
		if (level.dimension() != Level.NETHER) {
			level.playSound(entity, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.9F, 1.1F);
			level.playSound(entity, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.2F);
			if (level instanceof ServerLevel server) {
				server.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.35, 0.35, 0.35, 0.04);
				server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.35, 0.35, 0.35, 0.04);
			} else {
				for (int i = 0; i < 12; i++) {
					double x = pos.getX() + level.getRandom().nextDouble();
					double y = pos.getY() + level.getRandom().nextDouble();
					double z = pos.getZ() + level.getRandom().nextDouble();
					level.addParticle(i % 2 == 0 ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 0.0, 0.06, 0.0);
				}
			}
			return true;
		}
		return super.emptyContents(entity, level, pos, hit);
	}
}
