// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.rope.Ropes;
import net.minecraft.core.Holder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BannerPattern;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Turns Wool into 2 Rope and Vines into 1 Swinging Vine in the Loom without adding a new slot. */
@Mixin(LoomMenu.class)
abstract class LoomMenuRopeMixin extends AbstractContainerMenu {
	@Shadow @Final private Slot bannerSlot;
	@Shadow @Final private Slot dyeSlot;
	@Shadow @Final private Slot patternSlot;
	@Shadow @Final private Slot resultSlot;
	@Shadow @Final private DataSlot selectedBannerPatternIndex;
	@Shadow private List<Holder<BannerPattern>> selectablePatterns;

	protected LoomMenuRopeMixin(MenuType<?> type, int containerId) {
		super(type, containerId);
	}

	@Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$weaveRope(Container container, CallbackInfo ci) {
		ItemStack input = this.bannerSlot.getItem();
		boolean wool = input.is(ItemTags.WOOL);
		boolean vine = input.is(Items.VINE);
		if (!wool && !vine) {
			return;
		}
		this.selectablePatterns = List.of();
		this.selectedBannerPatternIndex.set(-1);
		if (this.dyeSlot.getItem().isEmpty() && this.patternSlot.getItem().isEmpty()) {
			ItemStack out = wool
					? new ItemStack(Ropes.ROPE, WorldTweaksTuning.ROPE_LOOM_OUTPUT)
					: new ItemStack(Ropes.SWINGING_VINE, WorldTweaksTuning.SWINGING_VINE_LOOM_OUTPUT);
			this.resultSlot.set(out);
		} else {
			this.resultSlot.set(ItemStack.EMPTY);
		}
		ci.cancel();
	}

	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$quickMoveRopeMaterials(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		if (index < 4) {
			return;
		}
		Slot slot = this.slots.get(index);
		if (!slot.hasItem()) {
			return;
		}
		ItemStack stack = slot.getItem();
		if (stack.is(ItemTags.WOOL) || stack.is(Items.VINE)) {
			ItemStack copy = stack.copy();
			if (!this.moveItemStackTo(stack, this.bannerSlot.index, this.bannerSlot.index + 1, false)) {
				cir.setReturnValue(ItemStack.EMPTY);
				return;
			}
			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
			slot.onTake(player, stack);
			cir.setReturnValue(copy);
		}
	}
}
