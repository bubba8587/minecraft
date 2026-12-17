// dte:A2
package io.github.bubba8587.shared.test.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** relativePos as the true inverse of absolutePos (vanilla's turns an unrotated test 180 degrees: every offset negated). */
@Mixin(GameTestHelper.class)
abstract class RelativePosMixin {
	@Shadow
	@Final
	private GameTestInfo testInfo;

	@Inject(method = "relativePos", at = @At("HEAD"), cancellable = true)
	private void sharedTest$trueInverse(BlockPos absolutePos, CallbackInfoReturnable<BlockPos> cir) {
		BlockPos origin = this.testInfo.getTestOrigin();
		Rotation rotation = this.testInfo.getRotation();
		Rotation inverse = switch (rotation) {
			case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
			case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
			default -> rotation;
		};
		cir.setReturnValue(StructureTemplate.transform(absolutePos, Mirror.NONE, inverse, origin).subtract(origin));
	}
}
