// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.brewing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.predicates.PotionsPredicate;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Server-side Brewing Stand recipe book sync and click-to-fill handler (specs/world-tweaks/brewing-book.md). */
public final class BrewingBook {
	private static final int BOTTLE_SLOTS = 3;
	private static final int REAGENT_SLOT = 3;

	/** One concrete brewing recipe entry synced to clients for display and auto-fill. */
	public record Entry(Identifier recipeId, ItemStack input, ItemStack reagent, ItemStack output, boolean modded) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
				Identifier.STREAM_CODEC, Entry::recipeId,
				ItemStack.STREAM_CODEC, Entry::input,
				ItemStack.STREAM_CODEC, Entry::reagent,
				ItemStack.STREAM_CODEC, Entry::output,
				ByteBufCodecs.BOOL, Entry::modded,
				Entry::new);
	}

	/** S2C payload sending all registered BrewingRecipes on join and datapack reload. */
	public record SyncPayload(List<Entry> entries) implements CustomPacketPayload {
		public static final Type<SyncPayload> TYPE = new Type<>(BubbasWorldTweaks.id("brewing_book_sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = Entry.CODEC.apply(ByteBufCodecs.list())
				.map(SyncPayload::new, SyncPayload::entries);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** C2S payload requesting the server to move matching input and reagent into an open BrewingStandMenu. */
	public record FillPayload(Identifier recipeId, boolean fillAll) implements CustomPacketPayload {
		public static final Type<FillPayload> TYPE = new Type<>(BubbasWorldTweaks.id("brewing_book_fill"));
		public static final StreamCodec<RegistryFriendlyByteBuf, FillPayload> CODEC = StreamCodec.composite(
				Identifier.STREAM_CODEC, FillPayload::recipeId,
				ByteBufCodecs.BOOL, FillPayload::fillAll,
				FillPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private BrewingBook() {
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(SyncPayload.TYPE, SyncPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(FillPayload.TYPE, FillPayload.CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendTo(handler.player, server));
		ServerPlayNetworking.registerGlobalReceiver(FillPayload.TYPE, (payload, context) ->
				fillMenu(context.player(), context.server(), payload.recipeId(), payload.fillAll()));
	}

	/** Sends the current brewing recipe catalog to one player. */
	public static void sendTo(ServerPlayer player, MinecraftServer server) {
		ServerPlayNetworking.send(player, new SyncPayload(collectRecipes(server)));
	}

	/** Re-syncs all online players after a datapack reload. */
	public static void syncAll(MinecraftServer server) {
		SyncPayload payload = new SyncPayload(collectRecipes(server));
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/** Extracts concrete display stacks for every BrewingRecipe loaded on the server. */
	public static List<Entry> collectRecipes(MinecraftServer server) {
		List<Entry> out = new ArrayList<>();
		for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
			if (!(holder.value() instanceof BrewingRecipe recipe)) {
				continue;
			}
			ItemStack input = sampleStack(recipe.getInput());
			ItemStack reagent = sampleStack(recipe.getReagent());
			ItemStack output = recipe.getOutput().create();
			if (input.isEmpty() || reagent.isEmpty() || output.isEmpty()) {
				continue;
			}
			Identifier id = holder.id().identifier();
			boolean modded = !id.getNamespace().equals("minecraft");
			out.add(new Entry(id, input, reagent, output, modded));
		}
		out.sort(Comparator.comparing(Entry::modded)
				.thenComparing(e -> e.output().getHoverName().getString())
				.thenComparing(e -> e.recipeId().toString()));
		return out;
	}

	/** Builds a representative display stack for a PotionIngredient (preserving its first potion type if constrained). */
	public static ItemStack sampleStack(PotionIngredient ingredient) {
		Optional<Holder<Item>> firstItem = ingredient.ingredient().items().findFirst();
		if (firstItem.isEmpty()) {
			return ItemStack.EMPTY;
		}
		Item item = firstItem.get().value();
		Optional<PotionsPredicate> pred = ingredient.potions();
		if (pred.isPresent() && pred.get().potions().isPresent()) {
			HolderSet<Potion> set = pred.get().potions().get();
			if (set.size() > 0) {
				return PotionContents.createItemStack(item, set.get(0));
			}
		}
		return new ItemStack(item);
	}

	/** Moves matching reagent + 1 (or up to 3 with shift) matching input bottles from the player's inventory into the Brewing Stand. */
	public static boolean fillMenu(ServerPlayer player, MinecraftServer server, Identifier recipeId, boolean fillAll) {
		if (!(player.containerMenu instanceof BrewingStandMenu menu)) {
			return false;
		}
		BrewingRecipe recipe = findRecipe(server, recipeId);
		if (recipe == null) {
			return false;
		}
		Inventory inv = player.getInventory();
		boolean movedAny = false;

		// 1) Move matching reagent into slot 3 (top slot).
		Slot reagentSlot = menu.getSlot(REAGENT_SLOT);
		ItemStack existingReagent = reagentSlot.getItem();
		int wantReagent = fillAll ? 64 : 1;
		if (existingReagent.isEmpty() || recipe.getReagent().test(existingReagent)) {
			for (int i = 0; i < inv.getContainerSize() && wantReagent > 0; i++) {
				ItemStack stack = inv.getItem(i);
				if (stack.isEmpty() || !recipe.getReagent().test(stack)) {
					continue;
				}
				if (!existingReagent.isEmpty() && !ItemStack.isSameItemSameComponents(existingReagent, stack)) {
					continue;
				}
				int space = existingReagent.isEmpty()
						? Math.min(stack.getMaxStackSize(), reagentSlot.getMaxStackSize(stack))
						: Math.min(existingReagent.getMaxStackSize(), reagentSlot.getMaxStackSize(existingReagent)) - existingReagent.getCount();
				int take = Math.min(wantReagent, Math.min(space, stack.getCount()));
				if (take <= 0) {
					continue;
				}
				if (existingReagent.isEmpty()) {
					existingReagent = stack.split(take);
					reagentSlot.setByPlayer(existingReagent);
				} else {
					stack.shrink(take);
					existingReagent.grow(take);
					reagentSlot.setChanged();
				}
				wantReagent -= take;
				movedAny = true;
				if (!fillAll) {
					break;
				}
			}
		}

		// 2) Move 1 (or up to 3 on shift-click) matching input bottles/gems into empty bottle slots 0..2.
		int wantBottles = fillAll ? BOTTLE_SLOTS : 1;
		for (int b = 0; b < BOTTLE_SLOTS && wantBottles > 0; b++) {
			Slot bottleSlot = menu.getSlot(b);
			if (!bottleSlot.getItem().isEmpty()) {
				continue;
			}
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack stack = inv.getItem(i);
				if (!stack.isEmpty() && recipe.getInput().test(stack) && bottleSlot.mayPlace(stack)) {
					bottleSlot.setByPlayer(stack.split(1));
					wantBottles--;
					movedAny = true;
					break;
				}
			}
		}

		if (movedAny) {
			menu.broadcastChanges();
		}
		return movedAny;
	}

	private static @org.jspecify.annotations.Nullable BrewingRecipe findRecipe(MinecraftServer server, Identifier recipeId) {
		for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
			if (holder.id().identifier().equals(recipeId) && holder.value() instanceof BrewingRecipe recipe) {
				return recipe;
			}
		}
		return null;
	}
}
