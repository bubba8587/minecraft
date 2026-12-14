// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.herding;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModComponents;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Herding whistle: a Totem of Herding is bound to one mount by using it on the mount; used, it plays a tune and calls
 * that mount (WhistleMind walks it in).
 */
public final class HerdingWhistle {
	/** The mount a totem calls: its UUID, and its name for the tooltip. */
	public record BoundMount(UUID id, Component name) {
		public static final Codec<BoundMount> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(BoundMount::id),
				ComponentSerialization.CODEC.fieldOf("name").forGetter(BoundMount::name)).apply(i, BoundMount::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, BoundMount> STREAM_CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, BoundMount::id, ComponentSerialization.STREAM_CODEC, BoundMount::name, BoundMount::new);
	}

	/** A whistle in progress. */
	private record Whistle(ServerPlayer player, UUID mount, long start) {
	}

	private static final List<Whistle> WHISTLES = new ArrayList<>();

	private HerdingWhistle() {
	}

	public static void initialize() {
		ServerTickEvents.END_LEVEL_TICK.register(HerdingWhistle::tick);
		ServerTickEvents.END_LEVEL_TICK.register(WhistleMind::tickAll);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(ModItems.TOTEM_OF_HERDING) || !(entity instanceof Mob mob) || !mountKind(mob) || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			if (!(player instanceof ServerPlayer server)) {
				return InteractionResult.SUCCESS;
			}
			return bind(server, stack, mob) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
	}

	/** A kind of mount the whistle can call: a saddleable mount with an owner, or a happy ghast. */
	public static boolean mountKind(Mob mob) {
		return mob instanceof HappyGhast || mob instanceof Saddleable && mob instanceof OwnableEntity;
	}

	/** Whether the player may bind this mount: grown, and theirs (a harnessed happy ghast, which vanilla gives no owner, is anyone's). */
	public static boolean bindable(Mob mob, Player player) {
		if (!mob.isAlive() || mob.isBaby()) {
			return false;
		}
		if (mob instanceof HappyGhast ghast) {
			return ghast.isWearingBodyArmor();
		}
		if (!(mob instanceof Saddleable) || !(mob instanceof OwnableEntity owned)) {
			return false;
		}
		EntityReference<LivingEntity> owner = owned.getOwnerReference();
		return owner != null && owner.matches(player);
	}

	/** Used on a mount: the totem now calls it; false (vanilla's interaction goes on) if it isn't the player's. */
	public static boolean bind(ServerPlayer player, ItemStack stack, Mob mob) {
		if (!bindable(mob, player)) {
			return false;
		}
		stack.set(ModComponents.BOUND_MOUNT, new BoundMount(mob.getUUID(), mob.getName()));
		ServerLevel level = player.level();
		level.playSound(null, mob.getX(), mob.getEyeY(), mob.getZ(), SoundEvents.NOTE_BLOCK_FLUTE, SoundSource.PLAYERS, 1.0F,
				NoteBlock.getPitchFromNote(TotemsTuning.WHISTLE_NOTES[TotemsTuning.WHISTLE_NOTES.length - 1]));
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + mob.getBbHeight(), mob.getZ(), 6,
				mob.getBbWidth() * 0.4, 0.3, mob.getBbWidth() * 0.4, 0.0);
		player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.whistle_bound", mob.getName()));
		return true;
	}

	/** Use: true when the bound mount heard it (the cooldown), false when there is none to hear. */
	public static boolean whistle(ServerLevel level, ServerPlayer player, ItemStack stack) {
		BoundMount bound = stack.get(ModComponents.BOUND_MOUNT);
		if (bound == null) {
			player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.whistle_unbound"));
			return false;
		}
		Mob mount = mount(level, player, bound.id());
		if (mount == null) {
			player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.whistle_none", bound.name()));
			note(level, player, TotemsTuning.WHISTLE_NOTES[0]);
			return false;
		}
		if (swimmer(mount) && !player.isInWater() && waterNear(level, player, mount) == null) {
			player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.whistle_no_water", bound.name()));
			note(level, player, TotemsTuning.WHISTLE_NOTES[0]);
			return false;
		}
		WHISTLES.add(new Whistle(player, bound.id(), level.getGameTime()));
		return true;
	}

	/** A mount that lives in water (a nautilus): it comes only through water. */
	public static boolean swimmer(Mob mount) {
		return mount.getNavigation() instanceof WaterBoundPathNavigation;
	}

	/** The nearest water block near the player that the swimmer fits in, or null (vanilla's nearest-first search). */
	public static @Nullable BlockPos waterNear(ServerLevel level, ServerPlayer player, Mob mount) {
		int r = TotemsTuning.WHISTLE_SHORE_RANGE;
		for (BlockPos pos : BlockPos.withinManhattan(player.blockPosition(), r)) {
			if (Math.abs(pos.getY() - player.getBlockY()) <= TotemsTuning.WHISTLE_SHORE_RANGE_Y && canStand(level, mount, pos)) {
				return pos.immutable();
			}
		}
		return null;
	}

	/** The bound mount, if it is in this level, loaded, within range and free to come. */
	static @Nullable Mob mount(ServerLevel level, ServerPlayer player, UUID id) {
		Entity entity = level.getEntity(id);
		if (!(entity instanceof Mob mob) || !free(mob) || !bindable(mob, player)) {
			return null;
		}
		double dx = Math.abs(mob.getX() - player.getX());
		double dz = Math.abs(mob.getZ() - player.getZ());
		double dy = Math.abs(mob.getY() - player.getY());
		return dx <= TotemsTuning.WHISTLE_RANGE && dz <= TotemsTuning.WHISTLE_RANGE && dy <= TotemsTuning.WHISTLE_RANGE_Y ? mob : null;
	}

	/** Free to come: not leashed, ridden, carried or told to sit. */
	static boolean free(Mob mob) {
		return !mob.isLeashed() && !mob.isVehicle() && !mob.isPassenger() && !(mob instanceof TamableAnimal pet && pet.isOrderedToSit());
	}

	private static void tick(ServerLevel level) {
		if (WHISTLES.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		WHISTLES.removeIf(w -> {
			if (w.player().isRemoved() || !w.player().isAlive()) {
				return true;
			}
			if (w.player().level() != level) {
				return false;
			}
			long t = now - w.start();
			for (int i = 0; i < TotemsTuning.WHISTLE_NOTES.length; i++) {
				if (t == TotemsTuning.WHISTLE_NOTE_TICKS[i]) {
					note(level, w.player(), TotemsTuning.WHISTLE_NOTES[i]);
				}
			}
			if (t >= TotemsTuning.WHISTLE_ARRIVE_TICK) {
				answer(level, w.player(), w.mount());
				return true;
			}
			return false;
		});
	}

	private static void note(ServerLevel level, ServerPlayer player, int note) {
		level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.NOTE_BLOCK_FLUTE, SoundSource.PLAYERS,
				3.0F, NoteBlock.getPitchFromNote(note));
	}

	/** The tune is over: a mount within walking range comes on foot; a farther one jumps to a free spot behind the player first. */
	static boolean answer(ServerLevel level, ServerPlayer player, UUID id) {
		Mob mount = mount(level, player, id);
		if (mount == null) {
			return false;
		}
		double walk = TotemsTuning.WHISTLE_WALK_RANGE;
		boolean jumps = mount.distanceToSqr(player) > walk * walk;
		if (jumps && !teleportBehind(level, player, mount)) {
			player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.whistle_no_room", mount.getName()));
			return false;
		}
		WhistleMind.of(mount).call(player, jumps);
		return true;
	}

	/** Moves the mount to a free spot behind the player (a swimmer: else the nearest water it fits in), as vanilla's pet teleport does (snapTo, navigation stopped); false if there is none. */
	public static boolean teleportBehind(ServerLevel level, ServerPlayer player, Mob mount) {
		BlockPos spot = spotBehind(level, player, mount);
		if (spot == null && swimmer(mount)) {
			spot = waterNear(level, player, mount);
		}
		if (spot == null) {
			return false;
		}
		mount.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, mount.getYRot(), 0.0F);
		mount.getNavigation().stop();
		mount.resetFallDistance();
		level.sendParticles(ParticleTypes.POOF, mount.getX(), mount.getY() + mount.getBbHeight() * 0.5, mount.getZ(), 8,
				mount.getBbWidth() * 0.4, mount.getBbHeight() * 0.3, mount.getBbWidth() * 0.4, 0.02);
		return true;
	}

	/** Nearest free spot behind the player's facing: straight back first, then swinging out to either side, then up or down a few blocks. */
	static @Nullable BlockPos spotBehind(ServerLevel level, ServerPlayer player, Mob mount) {
		float back = player.getYRot() + 180.0F;
		BlockPos feet = player.blockPosition();
		for (int dist : TotemsTuning.WHISTLE_DISTANCES) {
			for (int swing = 0; swing <= TotemsTuning.WHISTLE_MAX_ANGLE; swing += 25) {
				for (int side = swing == 0 ? 1 : -1; side <= 1; side += 2) {
					Vec3 dir = Vec3.directionFromRotation(0.0F, back + side * swing);
					int x = Mth.floor(player.getX() + dir.x * dist);
					int z = Mth.floor(player.getZ() + dir.z * dist);
					for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
						BlockPos pos = new BlockPos(x, feet.getY() + dy, z);
						if (canStand(level, mount, pos)) {
							return pos;
						}
					}
				}
			}
		}
		return null;
	}

	/** As vanilla's pet teleport (TamableAnimal.canTeleportTo): a walkable, unblocked spot, not on leaves; a swimmer needs water, a flier open air. */
	private static boolean canStand(ServerLevel level, Mob mount, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		if (mount.getNavigation() instanceof FlyingPathNavigation) {
			if (!level.getFluidState(pos).isEmpty()) {
				return false;
			}
		} else if (mount.getNavigation() instanceof WaterBoundPathNavigation) {
			if (!level.getFluidState(pos).is(FluidTags.WATER)) {
				return false;
			}
		} else {
			if (WalkNodeEvaluator.getPathTypeStatic(mount, pos) != PathType.WALKABLE) {
				return false;
			}
			if (level.getBlockState(pos.below()).getBlock() instanceof LeavesBlock) {
				return false;
			}
		}
		BlockPos delta = pos.subtract(mount.blockPosition());
		return level.noCollision(mount, mount.getBoundingBox().move(delta));
	}
}
