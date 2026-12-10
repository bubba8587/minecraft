// dte:A2
package io.github.bubba8587.shared.test.mixin;

import java.util.Arrays;
import java.util.stream.Stream;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A test filter of several comma-separated selectors runs every test any of them matches (specs/quality.md, "Bisecting a flake"). */
@Mixin(GameTestServer.class)
abstract class TestSelectionListMixin {
	@Shadow
	public static Stream<Holder.Reference<GameTestInstance>> getTestsForSelection(HolderLookup.Provider registries, String selection) {
		throw new AssertionError();
	}

	@Inject(method = "getTestsForSelection", at = @At("HEAD"), cancellable = true)
	private static void sharedTest$anyOf(HolderLookup.Provider registries, String selection,
			CallbackInfoReturnable<Stream<Holder.Reference<GameTestInstance>>> cir) {
		if (selection.indexOf(',') >= 0) {
			cir.setReturnValue(Arrays.stream(selection.split(",")).map(String::trim).filter(s -> !s.isEmpty())
					.flatMap(s -> getTestsForSelection(registries, s)).distinct());
		}
	}
}
