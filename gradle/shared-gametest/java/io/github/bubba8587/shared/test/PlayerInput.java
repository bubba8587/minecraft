// dte:A2
package io.github.bubba8587.shared.test;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * Moves a test player the way a player's own game client does, one tick per call: held keys become the client's
 * movement input (LocalPlayer.modifyInput: sneaking, using an item, square movement), then vanilla's movement step
 * runs it (friction, speed, the sprint bonus). A server doesn't move players itself. Speeds: specs/quality.md, "Test setups".
 */
public final class PlayerInput {
	private PlayerInput() {
	}

	/** What a player holds this tick: forward (1), back (-1) or neither, strafe left (1) or right (-1), sneak, sprint, jump. */
	public record Keys(float forward, float strafe, boolean sneak, boolean sprint, boolean jump) {
		public static final Keys WALK = new Keys(1.0F, 0.0F, false, false, false);
		public static final Keys SNEAK = new Keys(1.0F, 0.0F, true, false, false);
		public static final Keys SPRINT = new Keys(1.0F, 0.0F, false, true, false);
		public static final Keys WALK_JUMP = new Keys(1.0F, 0.0F, false, false, true);
		public static final Keys BACK = new Keys(-1.0F, 0.0F, false, false, false);
		public static final Keys SNEAK_BACK = new Keys(-1.0F, 0.0F, true, false, false);
		public static final Keys NONE = new Keys(0.0F, 0.0F, false, false, false);
	}

	/** Turns the player to face {@code yRot} (0 south +z, 90 west -x, 180 north -z, -90 east +x). */
	public static void face(Player player, float yRot) {
		player.setYRot(yRot);
		player.setYHeadRot(yRot);
		player.setYBodyRot(yRot);
	}

	/** Turns the player to face {@code at} (horizontally). */
	public static void face(Player player, Vec3 at) {
		face(player, (float) (Mth.atan2(at.z - player.getZ(), at.x - player.getX()) * Mth.RAD_TO_DEG) - 90.0F);
	}

	/** One tick of {@code keys}, facing where the player faces (draw a bow first with {@code startUsingItem} to walk drawing it). */
	public static void tick(Player player, Keys keys) {
		player.setShiftKeyDown(keys.sneak());
		player.setPose(keys.sneak() ? Pose.CROUCHING : Pose.STANDING);
		UseEffects use = player.isUsingItem() ? player.getUseItem().getOrDefault(DataComponents.USE_EFFECTS, UseEffects.DEFAULT) : UseEffects.DEFAULT;
		boolean sprint = keys.sprint() && keys.forward() > 0.0F && !keys.sneak() && !(player.isUsingItem() && !use.canSprint())
				&& player.getFoodData().getFoodLevel() > 6;
		player.setSprinting(sprint);
		Vec2 input = new Vec2(keys.strafe(), keys.forward());
		if (input.lengthSquared() > 0.0F) {
			input = input.scale(0.98F);
			if (player.isUsingItem() && !player.isPassenger()) {
				input = input.scale(use.speedMultiplier());
			}
			if (keys.sneak()) {
				input = input.scale((float) player.getAttributeValue(Attributes.SNEAKING_SPEED));
			}
			input = square(input);
		}
		player.xxa = input.x;
		player.zza = input.y;
		if (keys.jump() && player.onGround()) {
			player.jumpFromGround();
		}
		player.travel(new Vec3(input.x, 0.0, input.y));
	}

	/** LocalPlayer.modifyInputSpeedForSquareMovement: diagonal input as fast as straight. */
	private static Vec2 square(Vec2 input) {
		float length = input.length();
		Vec2 direction = input.scale(1.0F / length);
		float x = Math.abs(direction.x);
		float y = Math.abs(direction.y);
		float tan = y > x ? x / y : y / x;
		return direction.scale(Math.min(length * Mth.sqrt(1.0F + Mth.square(tan)), 1.0F));
	}
}
