// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.fishing.LavaFish;
import io.github.bubba8587.bubbas_world_tweaks.fishing.LavaFishing;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lava fishing: lava counts as water to the hook, with lava particles, sound and loot (specs/world-tweaks/lava-fishing.md). */
@Mixin(FishingHook.class)
public abstract class FishingHookLavaMixin {
	@WrapOperation(method = {"tick", "getOpenWaterTypeForBlock"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
	private boolean bubbas_world_tweaks$lavaIsWater(FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
		return original.call(state, tag) || tag == FluidTags.WATER && state.is(FluidTags.LAVA) && LavaFishing.canFish((Entity) (Object) this, state);
	}

	@WrapOperation(method = "catchingFish",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z"))
	private boolean bubbas_world_tweaks$lavaSplashes(BlockState state, Object block, Operation<Boolean> original) {
		return original.call(state, block) || block == Blocks.WATER && state.getFluidState().is(FluidTags.LAVA)
				&& LavaFishing.canFish((Entity) (Object) this, state.getFluidState());
	}

	@WrapOperation(method = "catchingFish",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"))
	private int bubbas_world_tweaks$lavaParticles(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count,
			double xd, double yd, double zd, double speed, Operation<Integer> original) {
		return original.call(level, LavaFishing.particle((Entity) (Object) this, particle), x, y, z, count, xd, yd, zd, speed);
	}

	@WrapOperation(method = "catchingFish",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/FishingHook;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
	private void bubbas_world_tweaks$lavaPlop(FishingHook hook, SoundEvent sound, float volume, float pitch, Operation<Void> original) {
		original.call(hook, LavaFishing.inLava(hook) ? SoundEvents.LAVA_POP : sound, LavaFishing.inLava(hook) ? volume * 2.0F : volume, pitch);
	}

	@WrapOperation(method = "retrieve",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/server/ReloadableServerRegistries$Holder;getLootTable(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/level/storage/loot/LootTable;"))
	private LootTable bubbas_world_tweaks$lavaLoot(ReloadableServerRegistries.Holder registries, ResourceKey<LootTable> key, Operation<LootTable> original) {
		return original.call(registries, LavaFishing.table((Entity) (Object) this, key));
	}

	@WrapOperation(method = "retrieve",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
	private boolean bubbas_world_tweaks$catchClearsTheLava(Level level, Entity entity, Operation<Boolean> original) {
		FishingHook hook = (FishingHook) (Object) this;
		if (entity instanceof ItemEntity && LavaFishing.inLava(hook)) {
			entity.setPos(entity.getX(), Mth.floor(hook.getY()) + 1.0, entity.getZ());
			entity.setDeltaMovement(entity.getDeltaMovement().add(0.0, WorldTweaksTuning.LAVA_CATCH_LIFT, 0.0));
		}
		if (entity instanceof ExperienceOrb orb && LavaFishing.inSoulfireLava(hook)) {
			for (int i = 1; i < WorldTweaksTuning.SOULFIRE_LAVA_CATCH_XP_MULTIPLIER; i++) {
				original.call(level, new ExperienceOrb(level, orb.getX(), orb.getY(), orb.getZ(), orb.getValue()));
			}
		}
		return original.call(level, entity);
	}

	@WrapOperation(method = "retrieve",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
	private boolean bubbas_world_tweaks$lavaFishCount(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
		return original.call(stack, tag) || tag == ItemTags.FISHES && stack.is(LavaFish.LAVA_FISHES);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void bubbas_world_tweaks$bobberDoesNotBurn(CallbackInfo ci) {
		FishingHook hook = (FishingHook) (Object) this;
		if (hook.isRemoved() || !LavaFishing.inLava(hook)) {
			return;
		}
		if (LavaFishing.lineBurns(hook)) {
			if (hook.level() instanceof ServerLevel server) {
				if (hook.getPlayerOwner() instanceof net.minecraft.server.level.ServerPlayer player) {
					boolean soul = LavaFishing.inSoulfireLava(hook) && io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireHook.mobsLoaded();
					io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.award(player, soul ? "soul_line_burned" : "lava_line_burned");
				}
				hook.playSound(SoundEvents.LAVA_EXTINGUISH, 0.5F, 2.0F);
				server.sendParticles(ParticleTypes.LARGE_SMOKE, hook.getX(), hook.getY() + 0.3, hook.getZ(), 6, 0.1, 0.1, 0.1, 0.02);
				hook.discard();
			}
			return;
		}
		hook.clearFire();
	}
}
