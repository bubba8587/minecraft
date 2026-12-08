// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModComponents;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Chisel's picked rune, drawn in white at its slot's bottom right. */
@Mixin(GuiGraphicsExtractor.class)
abstract class ChiselRuneSlotMixin {
	@Unique
	private static final FontDescription BTA_ALT = new FontDescription.Resource(Identifier.withDefaultNamespace("alt"));

	@Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"))
	private void bta$chiselRune(Font font, ItemStack stack, int x, int y, @Nullable String countText, CallbackInfo ci) {
		Integer rune = stack.is(ModItems.CHISEL) ? stack.get(ModComponents.CHISEL_RUNE) : null;
		if (rune == null || rune < 0) {
			return;
		}
		Component glyph = Component.literal(String.valueOf((char) ('a' + rune))).withStyle(s -> s.withFont(BTA_ALT));
		((GuiGraphicsExtractor) (Object) this).text(font, glyph, x + 17 - font.width(glyph), y + 9, 0xFFFFFFFF, true);
	}
}
