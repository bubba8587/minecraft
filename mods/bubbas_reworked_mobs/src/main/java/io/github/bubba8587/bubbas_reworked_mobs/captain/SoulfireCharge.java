// dte:C1,B15,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.captain;

import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulBurning;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Soulfire Blaze's charge, also a thrown or dispensed Soul Fire Charge (specs/wither-captain.md "Soulfire charges").
 */
public class SoulfireCharge extends SmallFireball {
	public SoulfireCharge(EntityType<? extends SoulfireCharge> type, Level level) {
		super(type, level);
		this.setItem(new ItemStack(io.github.bubba8587.bubbas_reworked_mobs.soulfire.Soulfire.SOUL_FIRE_CHARGE));
	}

	/** A charge shot by {@code owner} along {@code direction} (as SmallFireball's owner constructor). */
	public static SoulfireCharge shoot(Level level, LivingEntity owner, Vec3 direction) {
		SoulfireCharge charge = new SoulfireCharge(Captains.SOULFIRE_CHARGE, level);
		charge.snapTo(owner.getX(), owner.getY(), owner.getZ(), charge.getYRot(), charge.getXRot());
		charge.reapplyPosition();
		charge.setDeltaMovement(direction.normalize().scale(charge.accelerationPower));
		charge.needsSync = true;
		charge.setOwner(owner);
		charge.setRot(owner.getYRot(), owner.getXRot());
		return charge;
	}

	@Override
	protected void onHitEntity(EntityHitResult hitResult) {
		if (this.level() instanceof ServerLevel level) {
			Entity target = hitResult.getEntity();
			int fireBefore = target.getRemainingFireTicks();
			boolean soulBefore = SoulBurning.isSoulBurning(target);
			SoulBurning.igniteForSeconds(target, CaptainTuning.CHARGE_BURN_SECONDS);
			DamageSource source = SoulBurning.hurtByCharge(level, target, this, this.getOwner(), CaptainTuning.CHARGE_FIRE_DAMAGE,
					CaptainTuning.CHARGE_DAMAGE - CaptainTuning.CHARGE_FIRE_DAMAGE);
			if (source == null) {
				target.setRemainingFireTicks(fireBefore);
				if (!soulBefore) {
					SoulBurning.clear(target);
				}
			} else {
				EnchantmentHelper.doPostAttackEffects(level, target, source);
			}
		}
	}

	@Override
	protected ParticleOptions getTrailParticle() {
		return ParticleTypes.SOUL_FIRE_FLAME;
	}
}
