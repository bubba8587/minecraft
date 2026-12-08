// dte:C4
package io.github.bubba8587.bubbas_infused_gems.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_infused_gems.balance.Balance;
import io.github.bubba8587.bubbas_infused_gems.effect.GemArrow;
import io.github.bubba8587.bubbas_infused_gems.effect.GemHits;
import io.github.bubba8587.bubbas_infused_gems.gem.GemText;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A tipped arrow's potion against its gem hit, and the gem's trail color on a plain arrow. */
@Mixin(Arrow.class)
public abstract class ArrowMixin extends AbstractArrow implements GemArrow {
	@Shadow
	@Final
	private static EntityDataAccessor<Integer> ID_EFFECT_COLOR;

	protected ArrowMixin(EntityType<? extends AbstractArrow> type, Level level) {
		super(type, level);
	}

	@Shadow
	private void updateColor() {
	}

	@Override
	public void bubbas$tint(List<GemHits.Entry> entries) {
		this.updateColor();
	}

	@Inject(method = "updateColor", at = @At("TAIL"))
	private void bubbas$gemColor(CallbackInfo ci) {
		if (this.entityData.get(ID_EFFECT_COLOR) != -1) {
			return;
		}
		for (GemHits.Entry e : this.bubbas$gemHit()) {
			if (!e.drawback()) {
				this.entityData.set(ID_EFFECT_COLOR, GemText.holder(e.key()).value().getColor());
				return;
			}
		}
	}

	@WrapOperation(method = "doPostHurtEffects", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/alchemy/PotionContents;forEachEffect(Ljava/util/function/Consumer;F)V"))
	private void bubbas$strongerApplies(PotionContents contents, Consumer<MobEffectInstance> consumer, float scale, Operation<Void> original) {
		if (this.bubbas$gemHit().isEmpty() || !Balance.get().strongerApplies) {
			original.call(contents, consumer, scale);
			return;
		}
		List<GemHits.Entry> kept = new ArrayList<>(this.bubbas$gemHit());
		Consumer<MobEffectInstance> filtered = effect -> {
			String key = GemHits.vanillaKey(effect.getEffect());
			GemHits.Entry gem = kept.stream().filter(e -> !e.drawback() && e.key().equals(key)).findFirst().orElse(null);
			if (gem == null) {
				consumer.accept(effect);
			} else if (GemHits.vanillaFraction(key, effect.getAmplifier()) >= GemHits.potency(gem)) {
				kept.remove(gem);
				consumer.accept(effect);
			}
		};
		original.call(contents, filtered, scale);
		this.bubbas$setGemHit(kept);
	}
}
