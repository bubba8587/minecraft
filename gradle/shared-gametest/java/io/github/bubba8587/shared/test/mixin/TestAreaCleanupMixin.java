// dte:A2
package io.github.bubba8587.shared.test.mixin;

import java.util.List;

import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Test isolation (specs/quality/test-isolation.md): a finished test's registered cleanup, area wipe and mock player
 * logout, pass or fail.
 */
@Mixin(GameTestInfo.class)
abstract class TestAreaCleanupMixin {
	@Unique
	private boolean sharedTest$cleaned;

	/** Registered cleanup, as the test is decided: before its listeners, which may start the next batch. */
	@Inject(method = "finish", at = @At("HEAD"))
	private void sharedTest$cleanUpOnFinish(CallbackInfo ci) {
		TestCleanup.run((GameTestInfo) (Object) this);
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void sharedTest$cleanWhenDone(GameTestRunner runner, CallbackInfo ci) {
		GameTestInfo self = (GameTestInfo) (Object) this;
		if (this.sharedTest$cleaned || !self.isDone()) {
			return;
		}
		this.sharedTest$cleaned = true;
		// Outside the area
		TestCleanup.run(self);
		if (self.getTestBlockPos() == null) {
			return;
		}
		// Mock players, then the area
		ServerLevel level = self.getLevel();
		var be = self.getTestInstanceBlockEntity();
		if (be == null) {
			return;
		}
		BoundingBox box = be.getTestBoundingBox();
		AABB area = AABB.of(box).inflate(2.0);
		List<ServerPlayer> players = level.getServer().getPlayerList().getPlayers().stream()
				.filter(p -> p.getGameProfile().name().startsWith("test-") && area.contains(p.position())).toList();
		players.forEach(p -> level.getServer().getPlayerList().remove(p));
		StructureUtils.clearSpaceForStructure(box, level);
		TestCleanup.clearAbove(level, box);
		TestCleanup.wipeArea(level, box);
	}
}
