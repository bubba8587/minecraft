// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.brewing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.api.SampledBrewingRecipe;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Brewing Stand recipe book: catalog sync, the fill plan both sides share, and the server's fill (specs/world-tweaks/brewing-book.md). */
public final class BrewingBook {
	public static final int BOTTLE_SLOTS = 3;
	public static final int REAGENT_SLOT = 3;
	private static final StreamCodec<RegistryFriendlyByteBuf, BrewingRecipe> RECIPE_CODEC =
			Recipe.STREAM_CODEC.map(r -> (BrewingRecipe) r, r -> r);

	/** One brewing recipe with a sample input and reagent it really matches, and the output it really makes. */
	public record Entry(Identifier recipeId, BrewingRecipe recipe, ItemStack input, ItemStack reagent, ItemStack output, boolean modded) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
				Identifier.STREAM_CODEC, Entry::recipeId,
				RECIPE_CODEC, Entry::recipe,
				ItemStack.STREAM_CODEC, Entry::input,
				ItemStack.STREAM_CODEC, Entry::reagent,
				ItemStack.STREAM_CODEC, Entry::output,
				ByteBufCodecs.BOOL, Entry::modded,
				Entry::new);
	}

	/** Catalog sync, on join and after a datapack reload. */
	public record SyncPayload(List<Entry> entries) implements CustomPacketPayload {
		public static final Type<SyncPayload> TYPE = new Type<>(BubbasWorldTweaks.id("brewing_book_sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = Entry.CODEC.apply(ByteBufCodecs.list())
				.map(SyncPayload::new, SyncPayload::entries);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Fill request for the open Brewing Stand; {@code bottle} is the one to use, or empty for any that matches. */
	public record FillPayload(Identifier recipeId, ItemStack bottle, boolean fillAll) implements CustomPacketPayload {
		public static final Type<FillPayload> TYPE = new Type<>(BubbasWorldTweaks.id("brewing_book_fill"));
		public static final StreamCodec<RegistryFriendlyByteBuf, FillPayload> CODEC = StreamCodec.composite(
				Identifier.STREAM_CODEC, FillPayload::recipeId,
				ItemStack.OPTIONAL_STREAM_CODEC, FillPayload::bottle,
				ByteBufCodecs.BOOL, FillPayload::fillAll,
				FillPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/**
	 * A complete brew: the inventory slot the reagent comes from (-1: the stand's own), whether the stand's other reagent
	 * goes back to the inventory first, and the inventory slots bottles come from (one index per bottle).
	 */
	public record Plan(int reagentFrom, boolean clearReagent, List<Integer> inputsFrom) {
	}

	private BrewingBook() {
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(SyncPayload.TYPE, SyncPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(FillPayload.TYPE, FillPayload.CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendTo(handler.player, server));
		ServerPlayNetworking.registerGlobalReceiver(FillPayload.TYPE, (payload, context) ->
				fillMenu(context.player(), context.server(), payload.recipeId(), payload.bottle(), payload.fillAll()));
	}

	public static void sendTo(ServerPlayer player, MinecraftServer server) {
		ServerPlayNetworking.send(player, new SyncPayload(collectRecipes(server)));
	}

	public static void syncAll(MinecraftServer server) {
		SyncPayload payload = new SyncPayload(collectRecipes(server));
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/** Every brewing recipe with a sample pair it matches; a recipe with none is left out. */
	public static List<Entry> collectRecipes(MinecraftServer server) {
		Level level = server.overworld();
		ContextMap context = SlotDisplayContext.fromLevel(level);
		List<Entry> out = new ArrayList<>();
		server.getRecipeManager().getRecipes().forEach(holder -> {
			if (holder.value() instanceof BrewingRecipe recipe) {
				Entry entry = entryFor(holder.id().identifier(), recipe, level, context);
				if (entry != null) {
					out.add(entry);
				}
			}
		});
		out.sort(Comparator.comparing(Entry::modded)
				.thenComparing(e -> e.output().getHoverName().getString())
				.thenComparing(e -> e.recipeId().toString()));
		return out;
	}

	/** The first sample input and reagent the recipe really matches, and what it really makes from them. */
	public static @Nullable Entry entryFor(Identifier id, BrewingRecipe recipe, Level level, ContextMap context) {
		List<ItemStack> inputs = new ArrayList<>();
		if (recipe instanceof SampledBrewingRecipe sampled) {
			inputs.addAll(sampled.sampleInputs());
		}
		inputs.addAll(sampleStacks(recipe.getInput(), context));
		List<ItemStack> reagents = sampleStacks(recipe.getReagent(), context);
		for (ItemStack reagent : reagents) {
			for (ItemStack input : inputs) {
				BrewingInput brew = new BrewingInput(input, reagent);
				if (!input.isEmpty() && recipe.matches(brew, level)) {
					ItemStack output = recipe.assemble(brew);
					if (!output.isEmpty()) {
						return new Entry(id, recipe, input.copyWithCount(1), reagent.copyWithCount(1), output,
								!id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE));
					}
				}
			}
		}
		return null;
	}

	/** The bottle a click on this entry uses: the shown one for a sampled recipe, or empty for any that matches. */
	public static ItemStack bottleFor(Entry entry) {
		return entry.recipe() instanceof SampledBrewingRecipe ? entry.input() : ItemStack.EMPTY;
	}

	/** What the book lists for an entry: a sampled recipe shows each different bottle the player has and what it really becomes. */
	public static List<Entry> shownFor(Entry entry, Level level, List<ItemStack> inv, BrewingStandMenu menu) {
		if (!(entry.recipe() instanceof SampledBrewingRecipe)) {
			return List.of(entry);
		}
		List<ItemStack> held = new ArrayList<>(inv);
		for (int b = 0; b < BOTTLE_SLOTS; b++) {
			held.add(menu.getSlot(b).getItem());
		}
		List<Entry> out = new ArrayList<>();
		for (ItemStack stack : held) {
			BrewingInput brew = new BrewingInput(stack, entry.reagent());
			if (!stack.isEmpty() && out.stream().noneMatch(e -> ItemStack.isSameItemSameComponents(e.input(), stack)) && entry.recipe().matches(brew, level)) {
				out.add(new Entry(entry.recipeId(), entry.recipe(), stack.copyWithCount(1), entry.reagent(), entry.recipe().assemble(brew), entry.modded()));
			}
		}
		return out;
	}

	/** The stacks an ingredient displays (custom ingredients included), each potion of a potion filter applied. */
	public static List<ItemStack> sampleStacks(PotionIngredient ingredient, ContextMap context) {
		List<ItemStack> shown = ingredient.ingredient().display().resolveForStacks(context);
		Optional<HolderSet<Potion>> potions = ingredient.potions().flatMap(p -> p.potions());
		if (potions.isEmpty()) {
			return shown;
		}
		List<ItemStack> out = new ArrayList<>();
		for (ItemStack stack : shown) {
			for (Holder<Potion> potion : potions.get()) {
				out.add(PotionContents.createItemStack(stack.getItem(), potion));
			}
		}
		return out;
	}

	/** What a fill would move, or null unless a brew can really start. {@code only}: the one bottle to use, or empty for any that matches. */
	public static @Nullable Plan plan(BrewingRecipe recipe, ItemStack only, Level level, List<ItemStack> inv, BrewingStandMenu menu, int wantBottles) {
		ItemStack standReagent = menu.getSlot(REAGENT_SLOT).getItem();
		int reagentFrom = -1;
		boolean clearReagent = false;
		ItemStack reagent = standReagent;
		if (standReagent.isEmpty() || !recipe.getReagent().test(standReagent)) {
			reagentFrom = firstMatch(inv, recipe.getReagent()::test);
			if (reagentFrom < 0) {
				return null;
			}
			reagent = inv.get(reagentFrom);
			clearReagent = !standReagent.isEmpty();
			if (clearReagent && roomFor(inv, standReagent, reagentFrom) < standReagent.getCount()) {
				return null;
			}
		}
		ItemStack usedReagent = reagent;
		boolean ready = false;
		int empty = 0;
		for (int b = 0; b < BOTTLE_SLOTS; b++) {
			ItemStack bottle = menu.getSlot(b).getItem();
			if (bottle.isEmpty()) {
				empty++;
			} else if (wanted(bottle, only) && recipe.matches(new BrewingInput(bottle, usedReagent), level)) {
				ready = true;
			}
		}
		List<Integer> from = new ArrayList<>();
		int want = Math.min(wantBottles, empty);
		for (int i = 0; i < inv.size() && from.size() < want; i++) {
			ItemStack stack = inv.get(i);
			if (stack.isEmpty() || !wanted(stack, only) || !recipe.matches(new BrewingInput(stack, usedReagent), level) || !menu.getSlot(0).mayPlace(stack)) {
				continue;
			}
			for (int k = 0; k < stack.getCount() && from.size() < want; k++) {
				from.add(i);
			}
		}
		if (!ready && from.isEmpty()) {
			return null;
		}
		return new Plan(reagentFrom, clearReagent, List.copyOf(from));
	}

	private static boolean wanted(ItemStack bottle, ItemStack only) {
		return only.isEmpty() || ItemStack.isSameItemSameComponents(bottle, only);
	}

	/** Server: moves a whole brew from the player's inventory into their open Brewing Stand, or nothing. */
	public static boolean fillMenu(ServerPlayer player, MinecraftServer server, Identifier recipeId, ItemStack bottle, boolean fillAll) {
		if (!(player.containerMenu instanceof BrewingStandMenu menu)) {
			return false;
		}
		BrewingRecipe recipe = findRecipe(server, recipeId);
		if (recipe == null) {
			return false;
		}
		Inventory inventory = player.getInventory();
		List<ItemStack> inv = inventory.getNonEquipmentItems();
		Plan plan = plan(recipe, bottle, player.level(), inv, menu, fillAll ? BOTTLE_SLOTS : 1);
		if (plan == null) {
			return false;
		}
		Slot reagentSlot = menu.getSlot(REAGENT_SLOT);
		boolean moved = false;
		if (plan.reagentFrom() >= 0) {
			ItemStack source = inv.get(plan.reagentFrom());
			ItemStack taken = source.split(fillAll ? Math.min(source.getCount(), reagentSlot.getMaxStackSize(source)) : 1);
			if (plan.clearReagent()) {
				ItemStack old = reagentSlot.getItem().copy();
				reagentSlot.set(ItemStack.EMPTY);
				inventory.add(old);
			}
			reagentSlot.setByPlayer(taken);
			moved = true;
		}
		if (fillAll) {
			moved |= topUpReagent(reagentSlot, inv);
		}
		for (int from : plan.inputsFrom()) {
			for (int b = 0; b < BOTTLE_SLOTS; b++) {
				Slot bottleSlot = menu.getSlot(b);
				ItemStack stack = inv.get(from);
				if (bottleSlot.getItem().isEmpty() && !stack.isEmpty() && bottleSlot.mayPlace(stack)) {
					bottleSlot.setByPlayer(stack.split(1));
					moved = true;
					break;
				}
			}
		}
		if (moved) {
			inventory.setChanged();
			menu.broadcastChanges();
		}
		return moved;
	}

	/** Shift: the rest of the same reagent (same item and components) from the inventory, up to a full slot. */
	private static boolean topUpReagent(Slot reagentSlot, List<ItemStack> inv) {
		ItemStack inSlot = reagentSlot.getItem();
		if (inSlot.isEmpty()) {
			return false;
		}
		boolean moved = false;
		for (ItemStack stack : inv) {
			int space = reagentSlot.getMaxStackSize(inSlot) - inSlot.getCount();
			if (space <= 0) {
				break;
			}
			if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, inSlot)) {
				int take = Math.min(space, stack.getCount());
				stack.shrink(take);
				inSlot.grow(take);
				moved = true;
			}
		}
		if (moved) {
			reagentSlot.setChanged();
		}
		return moved;
	}

	private static int firstMatch(List<ItemStack> inv, java.util.function.Predicate<ItemStack> test) {
		for (int i = 0; i < inv.size(); i++) {
			if (!inv.get(i).isEmpty() && test.test(inv.get(i))) {
				return i;
			}
		}
		return -1;
	}

	/** How many of a stack fit back in the inventory, counting the slot about to be emptied by a full take as free. */
	private static int roomFor(List<ItemStack> inv, ItemStack stack, int emptiedSlot) {
		int room = 0;
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.get(i);
			if (s.isEmpty()) {
				room += stack.getMaxStackSize();
			} else if (ItemStack.isSameItemSameComponents(s, stack)) {
				room += s.getMaxStackSize() - s.getCount();
			} else if (i == emptiedSlot && s.getCount() == 1) {
				room += stack.getMaxStackSize();
			}
		}
		return room;
	}

	private static @Nullable BrewingRecipe findRecipe(MinecraftServer server, Identifier recipeId) {
		return server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, recipeId))
				.map(holder -> holder.value() instanceof BrewingRecipe recipe ? recipe : null)
				.orElse(null);
	}
}
