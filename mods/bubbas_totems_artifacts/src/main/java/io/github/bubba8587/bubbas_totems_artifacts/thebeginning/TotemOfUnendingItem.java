// dte:C6,B19
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.statue.StatueTotemItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Totem of Unending: temporary pocket gate on use and fatal-blow rescue to The Beginning (specs/totems-artifacts/the-beginning.md). */
public class TotemOfUnendingItem extends StatueTotemItem {
	public TotemOfUnendingItem(Properties properties) {
		super(properties);
	}

	// Unending charge on vanilla's item bar (UnendingCharge)
	@Override
	public boolean isBarVisible(ItemStack stack) {
		return UnendingCharge.get(stack) > 0;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return UnendingCharge.barWidth(UnendingCharge.get(stack));
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return EchoTuning.CHARGE_BAR_COLOR;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		// A gate opens only on a sneaking right-click (a plain one does nothing)
		if (BeginningTuning.isBeginning(level) || !player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		// Charged, with blocks in the other hand: the right-click is for building (UnendingCharge), not a gate
		ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
		if (other.getItem() instanceof BlockItem && UnendingCharge.get(stack) > 0) {
			return InteractionResult.PASS;
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}
		Identifier dimId = serverLevel.dimension().identifier();
		BeginningState state = BeginningState.get(serverLevel.getServer());
		if (!state.isLinked(dimId)) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.unending_not_linked"));
			}
			return InteractionResult.FAIL;
		}

		// Open a temporary 3x3 pure-white pocket gate centred 3 blocks ahead of the player
		Direction facing = player.getDirection();
		Direction.Axis portalAxis = facing.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
		BlockPos base = player.blockPosition().relative(facing, 3);
		BlockState portalState = ModBlocks.BEGINNING_PORTAL.defaultBlockState().setValue(BeginningPortalBlock.AXIS, portalAxis);

		List<BlockPos> placed = pocketGateBlocks(serverLevel, base, portalAxis);
		if (placed.size() < BeginningTuning.UNENDING_POCKET_MIN_BLOCKS) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.unending_no_room"));
			}
			return InteractionResult.FAIL;
		}

		for (BlockPos p : placed) {
			serverLevel.setBlock(p, portalState, Block.UPDATE_ALL);
		}
		state.addTempPortal(dimId, placed, serverLevel.getGameTime() + BeginningTuning.TEMP_GATE_DURATION_TICKS);
		state.setReturnGate(player.getUUID(), dimId, player.blockPosition());
		player.getCooldowns().addCooldown(stack, BeginningTuning.UNENDING_PORTAL_COOLDOWN_TICKS);

		serverLevel.sendParticles(UnendingParticles.GLINT, base.getX() + 0.5, base.getY() + 1.5, base.getZ() + 0.5,
				36, 0.8, 1.2, 0.8, 0.05);
		serverLevel.playSound(null, base, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.35F);
		return InteractionResult.SUCCESS;
	}

	/** The open-air spots of a 3x3 pocket gate centred on {@code base} (u -1..1, v 0..2) along {@code axis}. */
	public static List<BlockPos> pocketGateBlocks(ServerLevel level, BlockPos base, Direction.Axis axis) {
		List<BlockPos> out = new ArrayList<>(9);
		for (int u = -1; u <= 1; u++) {
			for (int v = 0; v <= 2; v++) {
				BlockPos p = axis == Direction.Axis.X ? base.offset(u, v, 0) : base.offset(0, v, u);
				if (level.getBlockState(p).isAir()) {
					out.add(p.immutable());
				}
			}
		}
		return out;
	}

	/** Finds a Totem of Unending in a hand or on the hotbar (where it saves from a fatal blow), or null. */
	public static @Nullable ItemStack findInHandOrHotbar(Player player) {
		for (InteractionHand hand : InteractionHand.values()) {
			if (player.getItemInHand(hand).is(ModItems.TOTEM_OF_UNENDING)) {
				return player.getItemInHand(hand);
			}
		}
		var inv = player.getInventory();
		for (int i = 0; i < Inventory.getSelectionSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.is(ModItems.TOTEM_OF_UNENDING)) {
				return stack;
			}
		}
		return null;
	}

	/** Finds a Totem of Unending anywhere in the player's inventory (main, offhand, hotbar), or null. */
	public static @Nullable ItemStack findInInventory(Player player) {
		if (player.getOffhandItem().is(ModItems.TOTEM_OF_UNENDING)) {
			return player.getOffhandItem();
		}
		var inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.is(ModItems.TOTEM_OF_UNENDING)) {
				return stack;
			}
		}
		return null;
	}

	/** Passive "Unending": a fatal blow sends the player to The Beginning instead (hand or hotbar; not the void or /kill; Overworld linked). */
	public static boolean trySaveFromDeath(ServerPlayer player, DamageSource killingDamage) {
		if (BeginningTuning.isBeginning(player.level()) || killingDamage.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		ItemStack totem = findInHandOrHotbar(player);
		if (totem == null || saveCooldownLeft(player) > 0) {
			return false;
		}
		MinecraftServer server = player.level().getServer();
		ServerLevel beginning = BeginningSanctuary.level(server);
		if (beginning == null || !BeginningState.get(server).isLinked(BeginningTuning.OVERWORLD_ID)) {
			return false;
		}
		BeginningSanctuary.ensureReady(beginning);

		// Last heart, Soulfire/Phasing and every effect cleared, fire out, visible cooldown sweep
		player.setHealth(BeginningTuning.UNENDING_SAVE_HEALTH);
		io.github.bubba8587.bubbas_totems_artifacts.compat.SleeperHook.get().extinguishSoulfire(player);
		player.removeAllEffects();
		player.clearFire();
		player.resetFallDistance();
		player.getCooldowns().addCooldown(totem, BeginningTuning.UNENDING_SAVE_COOLDOWN_TICKS);
		player.setAttached(ModAttachments.UNENDING_READY_AT, server.overworld().getGameTime() + BeginningTuning.UNENDING_SAVE_COOLDOWN_TICKS);

		// Flash of white light at departure
		ServerLevel from = (ServerLevel) player.level();
		from.sendParticles(UnendingParticles.GLINT, player.getX(), player.getY() + 1.0, player.getZ(), 50, 0.6, 0.9, 0.6, 0.12);
		from.sendParticles(UnendingParticles.GLINT, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.5, 0.8, 0.5, 0.35);
		from.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.2F);

		// Whisk straight to The Beginning's central plaza
		BlockPos spawn = BeginningSanctuaryBuilder.PLAZA_SPAWN;
		Vec3 dest = new Vec3(spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5);
		player.teleport(new TeleportTransition(beginning, dest, Vec3.ZERO, 180.0F, 0.0F,
				BeginningPortalBlock.PLAY_ARRIVAL.then(TeleportTransition.PLACE_PORTAL_TICKET)));
		beginning.sendParticles(UnendingParticles.GLINT, dest.x, dest.y + 1.0, dest.z, 60, 0.8, 1.0, 0.8, 0.08);
		player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.unending_saved"));
		io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.award(player, "unending_saved");
		return true;
	}

	/** Ticks a dropped item lives in vanilla (ItemEntity's despawn age): a dropped totem goes home at this age. */
	public static final int DROPPED_LIFETIME = 6000;

	/**
	 * A dropped item lost or about to be: a Totem of Unending goes back to Finality's pedestal (true: the item is handled);
	 * a box or bundle gives up any totem inside first and is then left to its fate (false).
	 */
	public static boolean returnHome(net.minecraft.world.entity.Entity entity) {
		if (!(entity instanceof ItemEntity item) || !(item.level() instanceof ServerLevel from)) {
			return false;
		}
		if (!item.getItem().is(ModItems.TOTEM_OF_UNENDING)) {
			takeHomeFrom(from.getServer(), item.getItem());
			return false;
		}
		if (!sendHome(from.getServer(), item.getItem().copy())) {
			return false;
		}
		item.discard();
		return true;
	}

	/** Sends home every Totem of Unending inside {@code stack} (a shulker box, a bundle, one inside the other). */
	private static void takeHomeFrom(net.minecraft.server.MinecraftServer server, ItemStack stack) {
		var box = stack.get(net.minecraft.core.component.DataComponents.CONTAINER);
		if (box != null && holdsInside(stack)) {
			java.util.List<ItemStack> slots = new java.util.ArrayList<>(box.itemCopies().toList());
			for (int i = 0; i < slots.size(); i++) {
				if (slots.get(i).is(ModItems.TOTEM_OF_UNENDING) && sendHome(server, slots.get(i))) {
					slots.set(i, ItemStack.EMPTY);
				} else {
					takeHomeFrom(server, slots.get(i));
				}
			}
			stack.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(slots));
		}
		var bundle = stack.get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS);
		if (bundle != null && holdsInside(stack)) {
			java.util.List<ItemStack> kept = new java.util.ArrayList<>();
			for (ItemStack inside : bundle.itemCopies().toList()) {
				if (!(inside.is(ModItems.TOTEM_OF_UNENDING) && sendHome(server, inside))) {
					takeHomeFrom(server, inside);
					kept.add(inside);
				}
			}
			stack.set(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS, bundle.copyWithContents(kept.stream()));
		}
	}

	/** Whether a Totem of Unending is inside {@code stack}, at any depth. */
	public static boolean holdsInside(ItemStack stack) {
		var box = stack.get(net.minecraft.core.component.DataComponents.CONTAINER);
		if (box != null && box.nonEmptyItemCopyStream().anyMatch(i -> i.is(ModItems.TOTEM_OF_UNENDING) || holdsInside(i))) {
			return true;
		}
		var bundle = stack.get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS);
		return bundle != null && bundle.itemCopies().anyMatch(i -> i.is(ModItems.TOTEM_OF_UNENDING) || holdsInside(i));
	}

	/** Whether {@code player} carries a Totem of Unending anywhere on them, inside a box or bundle too (Echoes follow it). */
	public static boolean carries(Player player) {
		var inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.is(ModItems.TOTEM_OF_UNENDING) || holdsInside(stack)) {
				return true;
			}
		}
		return false;
	}

	/** The holder died: every Totem of Unending they carried (in boxes and bundles too) goes home, whatever keeps their inventory. */
	public static void homeOnDeath(ServerPlayer player) {
		var server = player.level().getServer();
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).is(ModItems.TOTEM_OF_UNENDING) && sendHome(server, inventory.getItem(i))) {
				inventory.setItem(i, ItemStack.EMPTY);
			} else {
				takeHomeFrom(server, inventory.getItem(i));
			}
		}
		if (player.containerMenu.getCarried().is(ModItems.TOTEM_OF_UNENDING) && sendHome(server, player.containerMenu.getCarried())) {
			player.containerMenu.setCarried(ItemStack.EMPTY);
		} else {
			takeHomeFrom(server, player.containerMenu.getCarried());
		}
		// The menus' own slots (crafting grids, anvil, smithing table, grindstone...) drop at the death spot on respawn
		for (var menu : player.containerMenu == player.inventoryMenu ? java.util.List.of(player.inventoryMenu)
				: java.util.List.of(player.inventoryMenu, player.containerMenu)) {
			if (!workbench(menu)) {
				continue;
			}
			for (var slot : menu.slots) {
				if (slot.container instanceof net.minecraft.world.entity.player.Inventory) {
					continue;
				}
				if (slot.getItem().is(ModItems.TOTEM_OF_UNENDING) && sendHome(server, slot.getItem())) {
					slot.set(ItemStack.EMPTY);
				} else {
					takeHomeFrom(server, slot.getItem());
				}
			}
		}
	}

	/** A menu whose own slots hand their items back when it closes (crafting, anvil and smithing, grindstone...), not a chest or a mount. */
	private static boolean workbench(net.minecraft.world.inventory.AbstractContainerMenu menu) {
		return menu instanceof net.minecraft.world.inventory.InventoryMenu || menu instanceof net.minecraft.world.inventory.CraftingMenu
				|| menu instanceof net.minecraft.world.inventory.ItemCombinerMenu || menu instanceof net.minecraft.world.inventory.GrindstoneMenu
				|| menu instanceof net.minecraft.world.inventory.StonecutterMenu || menu instanceof net.minecraft.world.inventory.LoomMenu
				|| menu instanceof net.minecraft.world.inventory.CartographyTableMenu || menu instanceof net.minecraft.world.inventory.EnchantmentMenu
				|| menu instanceof net.minecraft.world.inventory.BeaconMenu;
	}

	/** Stands {@code stack} on Finality's pedestal, its charge kept (false before Finality, when only a creative copy can exist: it stays where it is). */
	private static boolean sendHome(net.minecraft.server.MinecraftServer server, ItemStack stack) {
		ServerLevel beginning = BeginningSanctuary.level(server);
		if (beginning == null || !BeginningState.get(server).isFinalityUnlocked()) {
			return false;
		}
		BlockPos pedestal = BeginningSanctuaryBuilder.FINALITY_STATUE;
		beginning.setBlock(pedestal, io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock.stateFor(
				io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType.UNENDING)
				.setValue(io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
		io.github.bubba8587.bubbas_totems_artifacts.statue.StatueStacks.put(beginning, pedestal, stack);
		beginning.sendParticles(UnendingParticles.GLINT, pedestal.getX() + 0.5, pedestal.getY() + 0.8, pedestal.getZ() + 0.5, 24, 0.35, 0.45, 0.35, 0.04);
		return true;
	}

	/** Ticks until a player's Totem of Unending can save them again (0 when ready). */
	public static long saveCooldownLeft(ServerPlayer player) {
		Long readyAt = player.getAttached(ModAttachments.UNENDING_READY_AT);
		if (readyAt == null) {
			return 0L;
		}
		return Math.max(0L, readyAt - player.level().getServer().overworld().getGameTime());
	}

	/** On join: shows the save cooldown that is still running as the item's cooldown sweep. */
	public static void restoreCooldownSweep(ServerPlayer player) {
		long left = saveCooldownLeft(player);
		if (left > 0) {
			player.getCooldowns().addCooldown(new ItemStack(ModItems.TOTEM_OF_UNENDING), (int) Math.min(left, Integer.MAX_VALUE));
		}
	}
}
