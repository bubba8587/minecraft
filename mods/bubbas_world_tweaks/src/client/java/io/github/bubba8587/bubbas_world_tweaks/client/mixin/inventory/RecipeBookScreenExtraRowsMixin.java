// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.mixin.inventory;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_world_tweaks.client.inventory.ExtraRowsDraw;
import io.github.bubba8587.bubbas_world_tweaks.client.inventory.ExtraRowsScreen;
import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extra inventory rows: the recipe book button stays by the crafting grid; the narrow-screen background also splits. */
@Mixin(AbstractRecipeBookScreen.class)
abstract class RecipeBookScreenExtraRowsMixin {
	@ModifyExpressionValue(method = {"initButton", "lambda$initButton$0"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractRecipeBookScreen;getRecipeBookButtonPosition()Lnet/minecraft/client/gui/navigation/ScreenPosition;"), require = 2)
	private ScreenPosition bubbas_world_tweaks$button(ScreenPosition pos) {
		if (this instanceof ExtraRowsScreen s && s.bubbas_world_tweaks$rowsTop() >= 0) {
			return new ScreenPosition(pos.x(), pos.y() - ExtraRows.PIXELS / 2);
		}
		return pos;
	}

	@WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractRecipeBookScreen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
	private void bubbas_world_tweaks$split(AbstractRecipeBookScreen<?> screen, GuiGraphicsExtractor graphics, Operation<Void> original) {
		ExtraRowsDraw.begin(screen);
		try {
			original.call(screen, graphics);
		} finally {
			ExtraRowsDraw.end();
		}
	}
}
