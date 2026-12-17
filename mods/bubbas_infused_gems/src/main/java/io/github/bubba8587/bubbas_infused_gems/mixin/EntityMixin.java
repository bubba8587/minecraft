// dte:C4
package io.github.bubba8587.bubbas_infused_gems.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.bubba8587.bubbas_infused_gems.effect.GemActions;
import io.github.bubba8587.bubbas_infused_gems.station.Sockets;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Weaving gems, Breeze gems, and Oozing slimes allied to their owner. */
@Mixin(Entity.class)
public abstract class EntityMixin {
	@ModifyVariable(method = "makeStuckInBlock", at = @At("HEAD"), argsOnly = true)
	private Vec3 bubbas$gemWeaving(Vec3 multiplier, BlockState state) {
		return (Object) this instanceof LivingEntity entity && state.is(Blocks.COBWEB) ? GemActions.webSlowdown(entity, multiplier) : multiplier;
	}

	@ModifyReturnValue(method = "deflection", at = @At("RETURN"))
	private ProjectileDeflection bubbas$gemBreeze(ProjectileDeflection vanilla, Projectile projectile) {
		return (Object) this instanceof LivingEntity entity ? GemActions.deflection(entity, projectile, vanilla) : vanilla;
	}

	@org.spongepowered.asm.mixin.injection.Inject(method = "setRemoved", at = @At("HEAD"))
	private void bubbas$slimeGone(Entity.RemovalReason reason, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		GemActions.removed((Entity) (Object) this, reason);
	}

	/** Worn-out gear vanilla throws away instead of dropping: its gems drop. */
	@org.spongepowered.asm.mixin.injection.Inject(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("HEAD"))
	private void bubbas$wornOutGems(net.minecraft.server.level.ServerLevel level, net.minecraft.world.item.ItemStack stack, Vec3 offset,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.entity.item.ItemEntity> cir) {
		if ((Object) this instanceof LivingEntity entity && stack.isBroken() && Sockets.hasGems(stack)) {
			Sockets.popOut(entity, stack);
		}
	}

	/** Oozing slimes are never saved: when their chunk unloads they dissolve. */
	@ModifyReturnValue(method = "shouldBeSaved", at = @At("RETURN"))
	private boolean bubbas$slimeNotSaved(boolean save) {
		return save && !GemActions.ownedSlime((Entity) (Object) this);
	}

	@ModifyReturnValue(method = "considersEntityAsAlly", at = @At("RETURN"))
	private boolean bubbas$slimeOwner(boolean ally, Entity other) {
		return ally || GemActions.ownedBy((Entity) (Object) this, other);
	}
}
