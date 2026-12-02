// dte:C4
package io.github.bubba8587.bubbas_infused_gems.mixin;

import java.util.List;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.bubba8587.bubbas_infused_gems.effect.GemArrow;
import io.github.bubba8587.bubbas_infused_gems.effect.GemHits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every arrow fired from a gem bow or crossbow carries the weapon's gem hit, whatever the arrow item. */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin extends Projectile implements GemArrow {
	@Unique
	private static final com.mojang.serialization.Codec<List<GemHits.Entry>> BUBBAS$HIT_CODEC = GemHits.Entry.CODEC.listOf();
	@Unique
	private List<GemHits.Entry> bubbas$gemHit = List.of();

	protected AbstractArrowMixin(EntityType<? extends Projectile> type, Level level) {
		super(type, level);
	}

	@Override
	public List<GemHits.Entry> bubbas$gemHit() {
		return this.bubbas$gemHit;
	}

	@Override
	public void bubbas$setGemHit(List<GemHits.Entry> entries) {
		this.bubbas$gemHit = List.copyOf(entries);
		this.bubbas$tint(this.bubbas$gemHit);
	}

	/** Made with a weapon: the weapon's gems. */
	@Inject(method = "<init>(Lnet/minecraft/world/entity/EntityType;DDDLnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V",
			at = @At("RETURN"))
	private void bubbas$tipFromWeapon(EntityType<? extends AbstractArrow> type, double x, double y, double z, Level level,
			ItemStack pickup, @Nullable ItemStack weapon, CallbackInfo ci) {
		if (weapon != null && !level.isClientSide() && !((Object) this instanceof ThrownTrident)) {
			List<GemHits.Entry> plan = GemHits.plan(weapon);
			if (!plan.isEmpty()) {
				this.bubbas$setGemHit(plan);
			}
		}
	}

	/** After the arrow type's own hit effects (a tipped arrow's potion first). */
	@Inject(method = "onHitEntity", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;doPostHurtEffects(Lnet/minecraft/world/entity/LivingEntity;)V"))
	private void bubbas$applyGemHit(EntityHitResult hit, CallbackInfo ci, @Local LivingEntity mob) {
		if (!this.bubbas$gemHit.isEmpty() && this.level() instanceof ServerLevel level) {
			GemHits.apply(level, mob, this.getOwner(), this, this.bubbas$gemHit);
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void bubbas$saveGemHit(ValueOutput output, CallbackInfo ci) {
		if (!this.bubbas$gemHit.isEmpty()) {
			output.store("bubbas_infused_gems:gem_hit", BUBBAS$HIT_CODEC, this.bubbas$gemHit);
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void bubbas$loadGemHit(ValueInput input, CallbackInfo ci) {
		List<GemHits.Entry> loaded = input.read("bubbas_infused_gems:gem_hit", BUBBAS$HIT_CODEC).orElse(List.of());
		if (!loaded.isEmpty()) {
			this.bubbas$setGemHit(loaded);
		} else {
			this.bubbas$gemHit = List.of();
		}
	}
}
