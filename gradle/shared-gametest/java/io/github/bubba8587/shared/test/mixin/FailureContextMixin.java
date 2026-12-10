// dte:A2
package io.github.bubba8587.shared.test.mixin;

import java.util.Locale;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestException;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A failed test's surroundings, one "FAILURE CONTEXT" log line (specs/quality/test-isolation.md): entities within
 * 40 blocks, block entities within 10, night, player count, and the test diary (waits, removals, players, pace, chunks, light).
 */
@Mixin(GameTestInfo.class)
abstract class FailureContextMixin {
	@Unique
	private boolean sharedTest$logged;

	@Inject(method = "fail(Lnet/minecraft/gametest/framework/GameTestException;)V", at = @At("HEAD"))
	private void sharedTest$logContext(GameTestException error, CallbackInfo ci) {
		if (this.sharedTest$logged) {
			return;
		}
		this.sharedTest$logged = true;
		GameTestInfo self = (GameTestInfo) (Object) this;
		try {
			AABB box = self.getStructureBounds();
			String entities = self.getLevel().getEntitiesOfClass(Entity.class, box.inflate(40.0, 10.0, 40.0), e -> true).stream()
					.map(e -> describe(e, box)).collect(Collectors.joining(", "));
			StringBuilder blockEntities = new StringBuilder();
			BlockPos.betweenClosed(Mth.floor(box.minX) - 10, Mth.floor(box.minY) - 1, Mth.floor(box.minZ) - 10,
					Mth.floor(box.maxX) + 10, Mth.floor(box.maxY) + 1, Mth.floor(box.maxZ) + 10)
					.forEach(p -> {
						BlockEntity be = self.getLevel().getBlockEntity(p);
						if (be != null) {
							blockEntities.append(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).getPath())
									.append(String.format(Locale.ROOT, "(%d,%d,%d) ", Mth.floor(p.getX() - box.minX), Mth.floor(p.getY() - box.minY), Mth.floor(p.getZ() - box.minZ)));
						}
					});
			System.out.println("FAILURE CONTEXT " + self.id() + " tick " + self.getTick() + " night " + self.getLevel().isDarkOutside() + " players "
					+ self.getLevel().getServer().getPlayerList().getPlayerCount() + " | failed with: " + error.getDescription().getString()
					+ " | entities: " + entities + " | block entities: " + blockEntities + io.github.bubba8587.shared.test.TestDiary.forFailure(self, box));
		} catch (RuntimeException e) {
			System.out.println("FAILURE CONTEXT " + self.id() + " unavailable: " + e);
		}
	}

	/** One entity: type, position from the area's corner; for a mob its target, running goals, hand and path state. */
	@Unique
	private static String describe(Entity e, AABB box) {
		String where = (box.inflate(1.0).contains(e.position()) ? "in" : "OUTSIDE")
				+ String.format(Locale.ROOT, "(%.1f,%.1f,%.1f)", e.getX() - box.minX, e.getY() - box.minY, e.getZ() - box.minZ);
		if (!(e instanceof Mob m)) {
			return e.getType().toShortString() + "@" + where;
		}
		return e.getType().toShortString() + "@" + where + (m.getTarget() != null ? " target=" + m.getTarget().getType().toShortString() : "")
				+ " goals=" + ((MobAccessor) m).sharedTest$goals().getAvailableGoals().stream().filter(g -> g.isRunning())
						.map(g -> g.getGoal().getClass().getSimpleName()).toList()
				+ " hand=" + BuiltInRegistries.ITEM.getKey(m.getMainHandItem().getItem()).getPath() + " navDone=" + m.getNavigation().isDone()
				+ " ground=" + m.onGround() + " age=" + m.tickCount + minds(m);
	}

	@Unique
	private static String minds(Mob m) {
		String text = io.github.bubba8587.shared.test.MobTrace.minds(m);
		return text.startsWith("(") ? "" : " minds=[" + text.replace("\n", "; ") + "]";
	}
}
