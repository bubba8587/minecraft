// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RelicMaps;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RelicNames;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RelicShred;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RelicShredRecipe;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RelicSites;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RelicTuning;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RelicVaultPiece;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RelicVaultPlacement;
import io.github.bubba8587.bubbas_totems_artifacts.relic.Relics;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.shared.test.LootLook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Relic maps and vaults (specs/totems-artifacts/relics.md, "Relic maps"). Milestone; the core suite runs two. */
public class RelicMapsGameTest {
	private static final String CRYPT_FIELD = TestSupport.NS + ":crypt_field";
	private static final String A = "wondrous_crab";
	private static final String B = "egregious_zealot";

	private static ItemStack s(String name, int size, int count) {
		return RelicMaps.shred(name, size, count);
	}

	private static List<ItemStack> grid(int slots, ItemStack... items) {
		List<ItemStack> list = new ArrayList<>(List.of(items));
		while (list.size() < slots) {
			list.add(ItemStack.EMPTY);
		}
		return list;
	}

	private static RelicShred combine(int w, ItemStack... items) {
		return RelicShredRecipe.combine(CraftingInput.of(w, w, grid(w * w, items)));
	}

	/** Same name and size combine (2x2 and 3x3), counts adding up to the whole; anything else doesn't. */
	public void shredsCombineOnlySameNameAndSize(GameTestHelper helper) {
		RelicShred four = combine(2, s(A, 4, 1), s(A, 4, 1), s(A, 4, 1), s(A, 4, 1));
		helper.assertTrue(four != null && four.complete() && four.count() == 4, "four 1/4 in the 2x2 grid: " + four);
		RelicShred mixed = combine(2, s(A, 9, 2), s(A, 9, 2), s(A, 9, 5));
		helper.assertTrue(mixed != null && mixed.complete() && mixed.count() == 9, "2/9 + 2/9 + 5/9: " + mixed);
		ItemStack[] nine = new ItemStack[9];
		for (int i = 0; i < 9; i++) {
			nine[i] = s(A, 9, 1);
		}
		RelicShred table = combine(3, nine);
		helper.assertTrue(table != null && table.complete(), "nine 1/9 in a crafting table: " + table);
		RelicShred part = combine(3, s(A, 9, 1), s(A, 9, 3));
		helper.assertTrue(part != null && part.count() == 4 && !part.complete(), "1/9 + 3/9 makes 4/9: " + part);
		helper.assertTrue(combine(2, s(A, 4, 1), s(A, 9, 1)) == null, "a /4 and a /9 of the same name combined");
		helper.assertTrue(combine(2, s(A, 4, 1), s(B, 4, 1)) == null, "two names combined");
		helper.assertTrue(combine(2, s(A, 4, 3), s(A, 4, 2)) == null, "3/4 + 2/4 (more than the whole) combined");
		helper.assertTrue(combine(2, s(A, 4, 1)) == null, "a lone shred matched");
		helper.assertTrue(combine(2, s(A, 4, 1), new ItemStack(Items.PAPER)) == null, "a shred and paper matched");
		// The recipe is loaded and found for the inventory grid.
		ServerLevel level = helper.getLevel();
		CraftingInput input = CraftingInput.of(2, 2, grid(4, s(A, 4, 2), s(A, 4, 1)));
		var found = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
		helper.assertTrue(found.isPresent() && found.get().value() instanceof RelicShredRecipe, "the relic shred recipe isn't loaded");
		ItemStack out = found.get().value().assemble(input);
		RelicShred got = out.get(Relics.SHRED);
		helper.assertTrue(out.is(Relics.RELIC_MAP_SHRED) && got != null && got.count() == 3 && got.size() == 4, "assembled " + out);
		helper.succeed();
	}

	/** A crafter puts two shreds together. */
	public void crafterCombinesShreds(GameTestHelper helper) {
		BlockPos crafter = new BlockPos(5, 2, 5);
		helper.setBlock(crafter, Blocks.CRAFTER);
		CrafterBlockEntity entity = helper.getBlockEntity(crafter, CrafterBlockEntity.class);
		entity.setItem(0, s(B, 9, 2));
		entity.setItem(1, s(B, 9, 3));
		helper.setBlock(crafter.east(), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(crafter)).inflate(4));
			helper.assertTrue(items.stream().anyMatch(e -> {
				RelicShred got = e.getItem().get(Relics.SHRED);
				return got != null && got.count() == 5 && got.size() == 9 && got.name().equals(B);
			}), "the crafter made no 5/9 shred");
		});
	}

	/** Sites: one per name and size, stable for a seed, different for another, in their bands and apart. */
	public void sitesAreFixedPerSeed(GameTestHelper helper) {
		List<RelicSites.Site> first = RelicSites.sites(1234L, RelicSites.Land.ANY);
		List<RelicSites.Site> other = RelicSites.sites(98765L, RelicSites.Land.ANY);
		List<RelicSites.Site> again = RelicSites.sites(1234L, RelicSites.Land.ANY);
		helper.assertTrue(first.equals(again), "the same seed gave different sites");
		helper.assertTrue(!first.equals(other), "two seeds gave the same sites");
		helper.assertTrue(first.size() == RelicNames.ALL.size() * 2, first.size() + " sites, expected " + RelicNames.ALL.size() * 2);
		Set<Long> chunks = new HashSet<>();
		int close = 0;
		for (RelicSites.Site site : first) {
			helper.assertTrue(chunks.add(site.chunk().pack()), "two sites share a chunk: " + site);
			double d = Math.sqrt((double) site.centre().getX() * site.centre().getX() + (double) site.centre().getZ() * site.centre().getZ());
			int min = site.size() == 9 ? RelicTuning.GRAND_MIN_DISTANCE : RelicTuning.SMALL_MIN_DISTANCE;
			int max = site.size() == 9 ? RelicTuning.GRAND_MAX_DISTANCE : RelicTuning.SMALL_MAX_DISTANCE;
			helper.assertTrue(d >= min - 16 && d <= max + 16, site + " is " + (int) d + " blocks out");
			helper.assertTrue(RelicSites.site(1234L, RelicSites.Land.ANY, site.name(), site.size()).equals(site), "lookup by name differs for " + site);
			for (RelicSites.Site o : first) {
				int dx = o.chunk().x() - site.chunk().x();
				int dz = o.chunk().z() - site.chunk().z();
				if (o != site && dx * dx + dz * dz < RelicTuning.SITE_SEPARATION_CHUNKS * RelicTuning.SITE_SEPARATION_CHUNKS) {
					close++;
				}
			}
		}
		helper.assertTrue(close == 0, close / 2 + " pairs of sites closer than " + RelicTuning.SITE_SEPARATION_CHUNKS + " chunks");
		// The structure set is loaded with the placement, and it marks exactly the site chunks.
		ServerLevel level = helper.getLevel();
		StructureSet set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET)
				.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts.id("relic_vaults")));
		helper.assertTrue(set.placement() instanceof RelicVaultPlacement, "relic_vaults isn't placed by relic_sites");
		RelicSites.Site site = RelicSites.sites(level.getSeed(), RelicSites.Land.of(level)).getFirst();
		helper.assertTrue(RelicSites.at(level.getSeed(), RelicSites.Land.of(level), site.chunk().x(), site.chunk().z()) == site
				&& RelicSites.at(level.getSeed(), RelicSites.Land.of(level), site.chunk().x() + 1, site.chunk().z()) == null, "site lookup by chunk is off");
		helper.succeed();
	}

	/** A complete shred turns into a filled map with a red X on its name's vault, when carried. */
	public void completeMapPointsAtVault(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
		ItemStack whole = s(A, 9, 9);
		player.getInventory().setItem(3, whole);
		whole.getItem().inventoryTick(whole, level, player, null);
		ItemStack map = player.getInventory().getItem(3);
		helper.assertTrue(map.is(Items.FILLED_MAP), "the whole shred didn't turn into a map: " + map);
		RelicSites.Site site = RelicSites.site(level.getSeed(), RelicSites.Land.of(level), A, 9);
		var decorations = map.get(DataComponents.MAP_DECORATIONS);
		helper.assertTrue(decorations != null && decorations.decorations().values().stream()
				.anyMatch(d -> (int) d.x() == site.centre().getX() && (int) d.z() == site.centre().getZ()), "the map's X isn't on " + site);
		ItemStack other = RelicMaps.map(level, new RelicShred(A, 4, 4));
		var otherDecorations = other.get(DataComponents.MAP_DECORATIONS);
		helper.assertTrue(otherDecorations.decorations().values().stream().noneMatch(d -> (int) d.x() == site.centre().getX()),
				"the /4 and /9 maps of one name lead to the same place");
		// A creative-tab shred has no relic until it reaches an inventory, then picks one.
		ItemStack blank = RelicMaps.shred("", 4, 1);
		player.getInventory().setItem(5, blank);
		blank.getItem().inventoryTick(blank, level, player, null);
		RelicShred rolled = blank.get(Relics.SHRED);
		helper.assertTrue(rolled != null && RelicNames.ALL.contains(rolled.name()) && rolled.size() == 4 && rolled.count() == 1,
				"the blank shred didn't pick a relic: " + rolled);
		helper.succeed();
	}

	/**
	 * Cartographers: the apprentice tag holds the shred trade (an unnamed shred for 4-6 emeralds that picks a relic per
	 * piece in the buyer's inventory), the master tag the finished /4 map (20-24 emeralds and a compass, X on its vault).
	 */
	public void cartographerSellsRelicMaps(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var trades = level.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE);
		var shredKey = ResourceKey.create(Registries.VILLAGER_TRADE, BubbasTotemsArtifacts.id("cartographer/relic_map_shred"));
		var mapKey = ResourceKey.create(Registries.VILLAGER_TRADE, BubbasTotemsArtifacts.id("cartographer/relic_map"));
		var apprentice = trades.getOrThrow(TagKey.create(Registries.VILLAGER_TRADE, Identifier.withDefaultNamespace("cartographer/level_2")));
		var master = trades.getOrThrow(TagKey.create(Registries.VILLAGER_TRADE, Identifier.withDefaultNamespace("cartographer/level_5")));
		helper.assertTrue(apprentice.stream().anyMatch(h -> h.is(shredKey)), "the shred trade isn't in cartographer/level_2");
		helper.assertTrue(master.stream().anyMatch(h -> h.is(mapKey)), "the map trade isn't in cartographer/level_5");
		helper.assertTrue(apprentice.stream().anyMatch(h -> h.is(ResourceKey.create(Registries.VILLAGER_TRADE,
				Identifier.withDefaultNamespace("cartographer/2/emerald_and_compass_village_plains_map")))), "vanilla's apprentice trades are gone");
		var villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
		villager.snapTo(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
		LootContext loot = new LootContext.Builder(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, villager.position())
				.withParameter(LootContextParams.THIS_ENTITY, villager).withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
				.create(LootContextParamSets.VILLAGER_TRADE)).create(Optional.empty());
		MerchantOffer shredOffer = trades.getOrThrow(shredKey).value().getOffer(loot);
		helper.assertTrue(shredOffer != null, "no shred offer");
		ItemStack sold = shredOffer.getResult();
		RelicShred soldShred = sold.get(Relics.SHRED);
		int price = shredOffer.getCostA().getCount();
		helper.assertTrue(soldShred != null && soldShred.unnamed() && soldShred.count() < soldShred.size(), "the trade sells " + sold + " " + soldShred);
		helper.assertTrue(shredOffer.getCostA().is(Items.EMERALD) && price >= 4 && price <= 6, "shred price " + shredOffer.getCostA());
		var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
		ItemStack bought = sold.copyWithCount(3);
		player.getInventory().setItem(0, bought);
		bought.getItem().inventoryTick(bought, level, player, null);
		int named = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			RelicShred r = player.getInventory().getItem(i).get(Relics.SHRED);
			if (r != null) {
				helper.assertTrue(!r.unnamed() && RelicNames.ALL.contains(r.name()), "slot " + i + " still unnamed: " + r);
				named += player.getInventory().getItem(i).getCount();
			}
		}
		helper.assertTrue(named == 3, "three bought shreds became " + named + " named ones");
		MerchantOffer mapOffer = null;
		for (int i = 0; i < 200 && mapOffer == null; i++) {
			mapOffer = trades.getOrThrow(mapKey).value().getOffer(loot);
		}
		helper.assertTrue(mapOffer != null, "no map offer in 200 tries");
		ItemStack map = mapOffer.getResult();
		RelicShred mapShred = map.get(Relics.SHRED);
		helper.assertTrue(map.is(Items.FILLED_MAP) && mapShred != null && mapShred.size() == 4 && mapShred.complete(), "the master sells " + map + " " + mapShred);
		RelicSites.Site site = RelicSites.site(level.getSeed(), RelicSites.Land.of(level), mapShred.name(), 4);
		var decorations = map.get(DataComponents.MAP_DECORATIONS);
		helper.assertTrue(decorations != null && decorations.decorations().values().stream()
				.anyMatch(d -> (int) d.x() == site.centre().getX() && (int) d.z() == site.centre().getZ()), "the sold map's X isn't on " + site);
		int mapPrice = mapOffer.getCostA().getCount();
		helper.assertTrue(mapPrice >= 20 && mapPrice <= 24 && mapOffer.getCostB().is(Items.COMPASS), "map price " + mapOffer.getCostA() + " + " + mapOffer.getCostB());
		helper.succeed();
	}

	/** Each vault kind: sealed room under the door's level, an iron door, a stair that stops partway, its chests and guards. */
	@GameTest(structure = TestSupport.NS + ":crypt_field", maxTicks = 20)
	public void vaultBuildsSealedWithPartwayStair(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos door = helper.absolutePos(new BlockPos(16, 1, 14));
		for (RelicVaultPiece.Kind kind : RelicVaultPiece.Kind.values()) {
			RelicVaultPiece piece = new RelicVaultPiece(kind, kind == RelicVaultPiece.Kind.CRYPT ? "" : A, door, 42L);
			piece.buildNow(level);
			helper.assertTrue(level.getBlockState(door).is(Blocks.IRON_DOOR) && level.getBlockState(door.above()).is(Blocks.IRON_DOOR), kind + ": no iron door");
			BlockPos top = piece.stairTop();
			helper.assertTrue(top.getY() - door.getY() == RelicTuning.STAIR_STEPS, kind + ": the stair climbs " + (top.getY() - door.getY()));
			helper.assertTrue(level.getBlockState(top).isAir() && !level.getBlockState(top.above(3)).isAir(), kind + ": the stair top isn't a roofed landing");
			if (kind != RelicVaultPiece.Kind.CRYPT) {
				helper.assertTrue(!level.getBlockState(top.north()).isAir() && !level.getBlockState(top.north().above()).isAir(), kind + ": the stair goes on past its top");
			}
			Set<BlockPos> room = flood(level, piece.roomCentre(), piece.getBoundingBox());
			helper.assertTrue(room != null, kind + ": the room isn't sealed");
			helper.assertTrue(!room.contains(top), kind + ": the room is open to the stair");
			for (BlockPos chest : piece.chestSpots()) {
				boolean named = kind != RelicVaultPiece.Kind.CRYPT;
				helper.assertTrue(named ? level.getBlockEntity(chest) instanceof net.minecraft.world.level.block.entity.vault.VaultBlockEntity
						: level.getBlockEntity(chest) instanceof ChestBlockEntity, kind + ": no " + (named ? "vault" : "chest") + " at " + chest);
			}
			AABB box = AABB.of(piece.getBoundingBox());
			int stands = level.getEntitiesOfClass(ArmorStand.class, box).size();
			int cushions = level.getEntitiesOfClass(Cushion.class, box).size();
			boolean prime = primeShown(level, piece);
			helper.assertTrue(stands >= 1 && cushions >= 2 && prime, kind + ": " + stands + " stands, " + cushions + " cushions, prime shown " + prime);
			level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, box.inflate(1), e -> !(e instanceof net.minecraft.world.entity.player.Player))
					.forEach(net.minecraft.world.entity.Entity::discard);
		}
		helper.assertTrue(RelicTuning.NAMED_DEPTH == 5 + RelicTuning.STAIR_STEPS, "a named vault's stair top isn't at crypt floor depth");
		helper.succeed();
	}

	/** A vault built over an unticked chunk (a worldgen block entity still pending in a chunk it touches) leaves no pending block entity behind. */
	@GameTest(structure = TestSupport.NS + ":crypt_field", maxTicks = 20)
	public void vaultBuildLeavesNoPendingBlockEntities(GameTestHelper helper) {
		BlockPos door = helper.absolutePos(new BlockPos(16, 1, 14));
		RelicVaultPiece piece = new RelicVaultPiece(RelicVaultPiece.Kind.SMALL, A, door, 42L);
		net.minecraft.world.level.levelgen.structure.BoundingBox box = piece.getBoundingBox();
		net.minecraft.world.level.chunk.LevelChunk chunk = io.github.bubba8587.shared.test.PendingBlockEntities.plant(helper,
				new BlockPos(box.minX(), box.minY() - 2, box.minZ()));
		piece.buildNow(helper.getLevel());
		io.github.bubba8587.shared.test.PendingBlockEntities.assertNoneLeft(helper, chunk);
		helper.succeed();
	}

	/**
	 * A named vault's rune panel: a 2 x 2 of polished tuff on the back wall, at most half its runes carved (each the right
	 * one), the map shows the same code; the vault stays shut until the last right rune is chiselled, then opens for
	 * that player (vanilla's unlock, which also marks them rewarded).
	 */
	public void runePanelOpensVaults(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos door = helper.absolutePos(new BlockPos(16, 1, 14));
		RelicVaultPiece piece = new RelicVaultPiece(RelicVaultPiece.Kind.SMALL, A, door, 42L);
		piece.buildNow(level);
		java.util.List<BlockPos> cells = piece.panelCells();
		java.util.List<Integer> runes = io.github.bubba8587.bubbas_totems_artifacts.relic.RelicRunes.of(level.getSeed(), A, 4);
		helper.assertTrue(runes.equals(RelicMaps.map(level, new RelicShred(A, 4, 4)).get(Relics.RUNES)), "the map's runes aren't the panel's");
		int given = 0;
		for (int i = 0; i < cells.size(); i++) {
			helper.assertTrue(level.getBlockState(cells.get(i)).is(Blocks.POLISHED_TUFF), "no panel block at " + cells.get(i));
			int rune = io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes.at(level, cells.get(i), net.minecraft.core.Direction.NORTH);
			helper.assertTrue(rune == -1 || rune == runes.get(i), "a pre-carved rune is wrong at " + i);
			given += rune == -1 ? 0 : 1;
		}
		helper.assertTrue(given <= 3, given + " of 4 runes given");
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos stand = cells.getLast().north();
		player.snapTo(stand.getX() + 0.5, door.getY(), stand.getZ() + 0.5);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems.CHISEL));
		BlockPos vault = piece.chestSpots().getFirst();
		helper.runAtTickTime(30, () -> {
			for (int i = 0; i < cells.size() - 1; i++) {
				io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes.set(level, cells.get(i), net.minecraft.core.Direction.NORTH, runes.get(i));
			}
			BlockPos last = cells.getLast();
			io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes.set(level, last, net.minecraft.core.Direction.NORTH, runes.getLast() - 1);
			helper.assertTrue(level.getBlockState(vault).getValue(net.minecraft.world.level.block.VaultBlock.STATE)
					== net.minecraft.world.level.block.entity.vault.VaultState.ACTIVE, "the vault isn't awake with a player in the room");
			net.minecraft.world.phys.Vec3 hit = net.minecraft.world.phys.Vec3.atCenterOf(last).add(0, 0, -0.5);
			player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
					new net.minecraft.world.phys.BlockHitResult(hit, net.minecraft.core.Direction.NORTH, last, false)));
			var state = level.getBlockState(vault).getValue(net.minecraft.world.level.block.VaultBlock.STATE);
			helper.assertTrue(state == net.minecraft.world.level.block.entity.vault.VaultState.UNLOCKING,
					"the solved panel didn't open the vault: " + state);
			var carved = level.getChunkAt(last).getAttached(io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.RUNES);
			helper.assertTrue(carved != null && carved.stream().filter(c -> cells.contains(c.pos())).allMatch(c -> c.lit() && c.toward().filter(piece.chestSpots()::contains).isPresent()),
					"the solved panel's runes aren't lit toward a vault");
			helper.assertTrue(cells.stream().allMatch(c -> piece.chestSpots().contains(
					io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.glyphsTo(level, c, net.minecraft.core.Direction.NORTH))),
					"the solved panel's glyphs don't fly into its vault");
			level.setBlock(vault, Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
			helper.assertTrue(cells.stream().noneMatch(c -> vault.equals(
					io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.glyphsTo(level, c, net.minecraft.core.Direction.NORTH))),
					"glyphs still fly into a vault that was broken");
			player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
					new net.minecraft.world.phys.BlockHitResult(hit, net.minecraft.core.Direction.NORTH, last, false)));
			var after = level.getChunkAt(cells.getFirst()).getAttached(io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.RUNES);
			helper.assertTrue(after.stream().filter(c -> c.pos().equals(cells.getFirst())).noneMatch(c -> c.lit()),
					"a panel chiselled wrong again stays lit");
			helper.succeed();
		});
	}

	/**
	 * The puzzle end to end, as a player plays it: shreds crafted into a whole map, the runes read off the map, the real
	 * vault structure placed at the map's X (worldgen's own code), every panel cell chiselled by clicks until it matches
	 * the map, and the vault then throwing out its loot.
	 */
	public void puzzleEndToEnd(GameTestHelper helper, String name, int size) {
		ServerLevel level = helper.getLevel();
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		int side = size == 4 ? 2 : 3;
		List<ItemStack> parts = new ArrayList<>();
		for (int i = 0; i < size; i++) {
			parts.add(s(name, size, 1));
		}
		CraftingInput input = CraftingInput.of(side, side, parts);
		var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
		helper.assertTrue(recipe.isPresent(), "no recipe for " + size + " shreds");
		ItemStack whole = recipe.get().value().assemble(input);
		player.getInventory().setItem(3, whole);
		whole.getItem().inventoryTick(whole, level, player, null);
		ItemStack map = player.getInventory().getItem(3);
		helper.assertTrue(map.is(Items.FILLED_MAP), "the crafted shreds didn't make a map: " + map);
		List<Integer> runes = map.get(Relics.RUNES);
		helper.assertTrue(runes != null && runes.size() == size, "the map shows no " + size + "-rune code: " + runes);
		var decorations = map.get(DataComponents.MAP_DECORATIONS).decorations().values();
		helper.assertTrue(decorations.size() == 1, decorations.size() + " marks on the map");
		var mark = decorations.iterator().next();
		BlockPos x = new BlockPos((int) Math.floor(mark.x()), 0, (int) Math.floor(mark.z()));
		// Go to the vault (its chunks load, as walking there would), and worldgen's structure at the X.
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				level.getChunk((x.getX() >> 4) + dx, (x.getZ() >> 4) + dz);
			}
		}
		placeAsWorldgen(level, Relics.VAULT_STRUCTURE, x);
		io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel panel = null;
		for (int dx = -2; dx <= 2 && panel == null; dx++) {
			for (int dz = -2; dz <= 2 && panel == null; dz++) {
				var panels = level.getChunk((x.getX() >> 4) + dx, (x.getZ() >> 4) + dz)
						.getAttached(io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.RUNE_PANELS);
				if (panels != null && !panels.isEmpty()) {
					panel = panels.getFirst();
				}
			}
		}
		helper.assertTrue(panel != null, "no rune panel in the vault at the map's X " + x);
		helper.assertTrue(panel.runes().equals(runes), "the panel's code " + panel.runes() + " isn't the map's " + runes);
		helper.assertTrue(!panel.vaults().isEmpty(), "the panel opens no vault");
		BlockPos vault = panel.vaults().getFirst();
		for (BlockPos pos : List.of(vault, panel.cells().getFirst(), panel.cells().getLast())) {
			level.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
		}
		player.snapTo(vault.getX() + 0.5, vault.getY(), vault.getZ() - 1.5);
		// Entering the vault earns Dig Here through vanilla's location trigger (it runs once a second for every player).
		var digHere = level.getServer().getAdvancements().get(BubbasTotemsArtifacts.id("relic_vault"));
		net.minecraft.advancements.triggers.CriteriaTriggers.LOCATION.trigger(player);
		helper.assertTrue(player.getAdvancements().getOrStartProgress(digHere).isDone(), "standing in the vault at " + player.blockPosition() + " didn't earn Dig Here");
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHISEL));
		var found = panel;
		helper.runAtTickTime(40, () -> {
			helper.assertTrue(level.getBlockState(vault).getValue(net.minecraft.world.level.block.VaultBlock.STATE)
					== net.minecraft.world.level.block.entity.vault.VaultState.ACTIVE, "the vault isn't awake with the player beside it");
			int given = 0;
			for (int i = 0; i < found.cells().size(); i++) {
				given += io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes.at(level, found.cells().get(i), found.face()) == runes.get(i) ? 1 : 0;
			}
			int min = size == 9 ? RelicTuning.GRAND_PRECARVED_MIN : RelicTuning.SMALL_PRECARVED_MIN;
			int max = size == 9 ? RelicTuning.GRAND_PRECARVED_MAX : RelicTuning.SMALL_PRECARVED_MAX;
			helper.assertTrue(given >= min && given <= max, given + " runes given on a /" + size + " panel, expected " + min + "-" + max);
			int clicks = 0;
			long[] slowest = { 0L };
			for (int i = 0; i < found.cells().size(); i++) {
				BlockPos cell = found.cells().get(i);
				var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(cell).relative(found.face(), 0.5), found.face(), cell, false);
				// The shorter way round, as a player would: sneaking steps back from blank through the last rune.
				int now = io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes.at(level, cell, found.face());
				int forward = Math.floorMod(runes.get(i) - now, io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning.RUNES + 1);
				player.setShiftKeyDown(forward > (io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning.RUNES + 1) / 2);
				for (int k = 0; k <= io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning.RUNES
						&& io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes.at(level, cell, found.face()) != runes.get(i); k++) {
					helper.assertTrue(level.getBlockState(vault).getValue(net.minecraft.world.level.block.VaultBlock.STATE)
							== net.minecraft.world.level.block.entity.vault.VaultState.ACTIVE, "the vault opened before the panel was solved");
					long t0 = System.nanoTime();
					player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
					slowest[0] = Math.max(slowest[0], System.nanoTime() - t0);
					clicks++;
				}
				helper.assertTrue(io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes.at(level, cell, found.face()) == runes.get(i),
						"cell " + i + " never reached its rune");
			}
			System.out.println("[relic puzzle] " + name + " /" + size + ": " + given + " given, " + clicks + " chisel clicks to solve " + runes
					+ "; slowest click (the solving one) " + slowest[0] / 1000 + " us");
		});
		helper.succeedWhen(() -> {
			var state = level.getBlockState(vault).getValue(net.minecraft.world.level.block.VaultBlock.STATE);
			List<ItemEntity> loot = level.getEntitiesOfClass(ItemEntity.class, new AABB(vault).inflate(6));
			helper.assertTrue(!loot.isEmpty(), "the solved vault threw out no loot");
			helper.assertTrue(state != net.minecraft.world.level.block.entity.vault.VaultState.UNLOCKING
					&& state != net.minecraft.world.level.block.entity.vault.VaultState.EJECTING, "still ejecting");
			System.out.println("[relic puzzle] " + name + " /" + size + " vault gave: "
					+ loot.stream().map(e -> e.getItem().getCount() + " " + e.getItem().getHoverName().getString()).toList());
			// Picking the loot up (vanilla's pickup, its inventory_changed and recipe checks), each item timed alone
			StringBuilder picked = new StringBuilder();
			for (ItemEntity e : loot) {
				String what = e.getItem().getHoverName().getString();
				e.setNoPickUpDelay();
				long t = System.nanoTime();
				e.playerTouch(player);
				picked.append(what).append(' ').append((System.nanoTime() - t) / 1000).append(" us; ");
			}
			System.out.println("[relic puzzle] " + name + " /" + size + " pickups: " + picked);
		});
	}

	/**
	 * The structure at {@code at}'s chunk built as worldgen builds it: generated, its start and references recorded in
	 * the chunks (vanilla's /place skips that, so nothing that reads structures would see it), then placed chunk by chunk.
	 */
	static void placeAsWorldgen(ServerLevel level, ResourceKey<net.minecraft.world.level.levelgen.structure.Structure> key, BlockPos at) {
		var holder = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key);
		var generator = level.getChunkSource().getGenerator();
		var randomState = level.getChunkSource().randomState();
		var start = holder.value().generate(holder, level.dimension(), level.registryAccess(), generator, generator.getBiomeSource(),
				randomState.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED), randomState, level.getStructureTemplateManager(), level.getSeed(),
				net.minecraft.world.level.ChunkPos.containing(at), level, b -> true);
		if (start == null) {
			throw new IllegalStateException("no " + key.identifier() + " at " + at);
		}
		io.github.bubba8587.bubbas_totems_artifacts.shared.world.BuiltStructures.record(level, key, start.getChunkPos(), start.getPieces());
		BoundingBox box = start.getBoundingBox();
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				var c = new net.minecraft.world.level.ChunkPos(cx, cz);
				start.placeInChunk(level, level.structureManager(), generator, level.getRandom(),
						new BoundingBox(c.getMinBlockX(), level.getMinY(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxY() + 1, c.getMaxBlockZ()), c);
			}
		}
	}

	/** The pedestal holds its prime: the statue (facing the door), or the weapon on a display or in a glow frame on the pedestal's front. */
	static boolean primeShown(ServerLevel level, RelicVaultPiece piece) {
		BlockPos top = piece.pedestal();
		BlockState state = level.getBlockState(top);
		if (piece.prime() == RelicVaultPiece.Prime.STATUE) {
			return state.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(state) == piece.primeStatue()
					&& state.getValue(TotemStatueBlock.FACING) == net.minecraft.core.Direction.NORTH;
		}
		return primeWeapon(level, piece).isEnchanted();
	}

	/** The weapon on display on the pedestal (empty when none). */
	static ItemStack primeWeapon(ServerLevel level, RelicVaultPiece piece) {
		BlockPos top = piece.pedestal();
		return Mobs.stuckDisplay(level, top);
	}

	/** Reworked Mobs' classes, named only here. */
	private static final class Mobs {
		static ItemStack stuckDisplay(ServerLevel level, BlockPos pos) {
			return level.getBlockEntity(pos) instanceof io.github.bubba8587.bubbas_reworked_mobs.display.LootDisplayBlockEntity display
					&& level.getBlockState(pos).getValue(io.github.bubba8587.bubbas_reworked_mobs.display.LootDisplayBlock.PLACEMENT)
							== io.github.bubba8587.bubbas_reworked_mobs.display.DisplayPlacement.STUCK ? display.getItem() : ItemStack.EMPTY;
		}
	}

	/**
	 * The pedestal holds a totem statue or else a fine weapon (netherite in grand vaults, diamond
	 * otherwise); the Beginning and the End only stand in grand vaults; breaking a statue gives its totem.
	 */
	public void pedestalHoldsStatueOrWeapon(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos door = helper.absolutePos(new BlockPos(16, 1, 14));
		for (RelicVaultPiece.Kind kind : RelicVaultPiece.Kind.values()) {
			int statues = 0;
			long statueSeed = -1;
			long weaponSeed = -1;
			for (long seed = 0; seed < 400; seed++) {
				RelicVaultPiece piece = new RelicVaultPiece(kind, A, door, seed);
				if (piece.prime() == RelicVaultPiece.Prime.STATUE) {
					statues++;
					statueSeed = statueSeed < 0 ? seed : statueSeed;
					TotemType type = piece.primeStatue();
					helper.assertTrue(kind == RelicVaultPiece.Kind.GRAND || type != TotemType.BEGINNING && type != TotemType.END,
							kind + ": a " + type + " statue outside a grand vault");
				} else {
					weaponSeed = weaponSeed < 0 ? seed : weaponSeed;
				}
			}
			helper.assertTrue(statues > 0 && statues < 400, kind + ": " + statues + " statues in 400 vaults, want some of each");
			for (long seed : new long[] { statueSeed, weaponSeed }) {
				RelicVaultPiece piece = new RelicVaultPiece(kind, A, door, seed);
				if (piece.prime() == RelicVaultPiece.Prime.WEAPON) {
					buildSplitAt(level, piece, piece.pedestal().getZ());
				} else {
					piece.buildNow(level);
				}
				helper.assertTrue(primeShown(level, piece), kind + " seed " + seed + ": the " + piece.prime() + " isn't on the pedestal");
				if (piece.prime() == RelicVaultPiece.Prime.STATUE) {
					BlockPos top = piece.pedestal();
					List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(level.getBlockState(top), level, top, null, null, ItemStack.EMPTY);
					helper.assertTrue(drops.stream().anyMatch(d -> d.is(piece.primeStatue().item())), kind + ": breaking the statue gives " + drops);
				} else {
					ItemStack weapon = primeWeapon(level, piece);
					boolean netherite = weapon.is(Items.NETHERITE_SWORD) || weapon.is(Items.NETHERITE_AXE);
					boolean diamond = weapon.is(Items.DIAMOND_SWORD) || weapon.is(Items.DIAMOND_AXE);
					helper.assertTrue(kind == RelicVaultPiece.Kind.GRAND ? netherite : diamond, kind + ": the prime weapon is " + weapon);
				}
				AABB box = AABB.of(piece.getBoundingBox());
				level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, box.inflate(1), e -> !(e instanceof net.minecraft.world.entity.player.Player))
						.forEach(net.minecraft.world.entity.Entity::discard);
			}
		}
		helper.succeed();
	}

	/**
	 * The pedestal weapon is the vault's own, the same however the vault falls across chunks: built whole, split
	 * between the pedestal and the block in front of it, and split just behind it.
	 */
	public void vaultWeaponSameAcrossChunkSplits(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos door = helper.absolutePos(new BlockPos(16, 1, 14));
		for (RelicVaultPiece.Kind kind : RelicVaultPiece.Kind.values()) {
			long seed = 0;
			while (new RelicVaultPiece(kind, A, door, seed).prime() != RelicVaultPiece.Prime.WEAPON) {
				seed++;
			}
			RelicVaultPiece piece = new RelicVaultPiece(kind, A, door, seed);
			ItemStack own = piece.primeWeapon(level);
			int pedZ = piece.pedestal().getZ();
			for (int split : new int[] { Integer.MIN_VALUE, pedZ, pedZ + 1 }) {
				if (split == Integer.MIN_VALUE) {
					piece.buildNow(level);
				} else {
					buildSplitAt(level, piece, split);
				}
				ItemStack shown = primeWeapon(level, piece);
				helper.assertTrue(!own.isEmpty() && ItemStack.matches(shown, own),
						kind + " split at " + (split == Integer.MIN_VALUE ? "none" : split - pedZ) + ": shows " + shown + ", the vault's weapon is " + own);
				level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, AABB.of(piece.getBoundingBox()).inflate(1),
						e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
				level.setBlock(piece.pedestal(), Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
			}
		}
		helper.succeed();
	}

	@GameTest(structure = CRYPT_FIELD, maxTicks = 20)
	public void vaultWeaponSameAcrossChunkSplitsTest(GameTestHelper helper) {
		vaultWeaponSameAcrossChunkSplits(helper);
	}

	/** Builds {@code piece} as two chunks meeting at {@code z} (the pedestal in one, the block in front of it in the other). */
	static void buildSplitAt(ServerLevel level, RelicVaultPiece piece, int z) {
		BoundingBox all = piece.getBoundingBox();
		BoundingBox[] halves = { new BoundingBox(all.minX(), level.getMinY(), all.minZ(), all.maxX(), level.getMaxY(), z - 1),
				new BoundingBox(all.minX(), level.getMinY(), z, all.maxX(), level.getMaxY(), all.maxZ()) };
		for (BoundingBox half : halves) {
			piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), half,
					net.minecraft.world.level.ChunkPos.containing(piece.door()), piece.door());
		}
	}

	/** Air reachable from {@code start} without leaving {@code box}; null when it reaches the box's edge (not sealed). */
	static Set<BlockPos> flood(ServerLevel level, BlockPos start, BoundingBox box) {
		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(start));
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			if (!seen.add(pos)) {
				continue;
			}
			if (!box.isInside(pos)) {
				return null;
			}
			for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
				BlockPos n = pos.relative(d);
				BlockState state = level.getBlockState(n);
				if (!seen.contains(n) && !state.isCollisionShapeFullBlock(level, n) && !state.is(Blocks.IRON_DOOR)) {
					queue.add(n);
				}
			}
			if (seen.size() > 20000) {
				return null;
			}
		}
		return seen;
	}

	/** Our tables hold relics: every listed table its shred at the tuned chance; a grand vault's chest its totems and 0 or 1 shred. */
	public void lootTablesHoldRelics(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (var listed : RelicTuning.SHRED_LOOT.entrySet()) {
			if (LootLook.json(level, listed.getKey()) == null) {
				continue;
			}
			var found = LootLook.of(level, listed.getKey(), Relics.RELIC_MAP_SHRED);
			helper.assertTrue(found.stream().anyMatch(e -> Math.abs(e.chance() - listed.getValue()) < 1.0E-4F),
					listed.getKey().identifier() + ": shred at " + listed.getValue() + ", found " + found.stream().map(LootLook.Entry::chance).toList());
		}
		ResourceKey<LootTable> grand = RelicVaultPiece.Kind.GRAND.loot;
		for (net.minecraft.world.item.Item totem : List.of(ModItems.TOTEM_OF_KEEPING, ModItems.TOTEM_OF_GATHERING, ModItems.TOTEM_OF_FORTIFICATION,
				ModItems.TOTEM_OF_GROWTH, ModItems.TOTEM_OF_SEEKING, ModItems.TOTEM_OF_HERDING, ModItems.TOTEM_OF_CLEAR_SKIES, ModItems.TOTEM_OF_WARDING,
				ModItems.GRAVE_TALISMAN, ModItems.TOTEM_OF_THE_BEGINNING, ModItems.TOTEM_OF_THE_END)) {
			helper.assertTrue(!LootLook.of(level, grand, totem).isEmpty(), "grand vault chests can't hold " + totem);
		}
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
		LootTable table = level.getServer().reloadableRegistries().getLootTable(grand);
		int rolls = 0;
		for (int i = 0; i < 20; i++) {
			int shreds = table.getRandomItems(params, i).stream().filter(st -> st.is(Relics.RELIC_MAP_SHRED)).mapToInt(ItemStack::getCount).sum();
			helper.assertTrue(shreds <= 1, "a grand vault chest with " + shreds + " shreds (0 or 1 each)");
			rolls += shreds;
		}
		helper.assertTrue(rolls > 0, "no shred in 20 grand vault chests");
		helper.succeed();
	}

	/** Some of Reworked Mobs' noble crypts have a vault whose stair top is just behind the far wall (still standing). */
	@GameTest(structure = CRYPT_FIELD, maxTicks = 40)
	public void nobleCryptGetsVaultBehindItsWall(GameTestHelper helper) {
		Crypt.check(helper);
	}

	@GameTest(structure = CRYPT_FIELD, maxTicks = 20)
	public void pedestalHoldsStatueOrWeaponTest(GameTestHelper helper) {
		pedestalHoldsStatueOrWeapon(helper);
	}

	/** Like a trial vault: once the panel is solved, a second player opens the vault for themselves by using it; the carver can't again. */
	@GameTest(structure = CRYPT_FIELD, maxTicks = 600)
	public void aSolvedVaultOpensOnceForEachPlayerWhoUsesIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos door = helper.absolutePos(new BlockPos(16, 1, 14));
		RelicVaultPiece piece = new RelicVaultPiece(RelicVaultPiece.Kind.SMALL, A, door, 42L);
		piece.buildNow(level);
		java.util.List<BlockPos> cells = piece.panelCells();
		java.util.List<Integer> runes = io.github.bubba8587.bubbas_totems_artifacts.relic.RelicRunes.of(level.getSeed(), A, 4);
		BlockPos vault = piece.chestSpots().getFirst();
		BlockPos stand = cells.getLast().north();
		net.minecraft.server.level.ServerPlayer a = helper.makeMockServerPlayerInLevel();
		net.minecraft.server.level.ServerPlayer b = helper.makeMockServerPlayerInLevel();
		a.snapTo(stand.getX() + 0.5, door.getY(), stand.getZ() + 0.5);
		b.snapTo(stand.getX() + 0.5, door.getY(), stand.getZ() + 0.5);
		java.util.function.Supplier<net.minecraft.world.level.block.entity.vault.VaultState> state =
				() -> level.getBlockState(vault).getValue(net.minecraft.world.level.block.VaultBlock.STATE);
		helper.runAtTickTime(20, () -> {
			helper.assertTrue(!io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel.used(level, b, vault), "an unsolved panel's vault opened on use");
			for (int i = 0; i < cells.size(); i++) {
				io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes.set(level, cells.get(i), net.minecraft.core.Direction.NORTH, runes.get(i));
			}
			helper.assertTrue(io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel.used(level, a, vault), "a solved panel's vault didn't hear A");
			helper.assertValueEqual(state.get(), net.minecraft.world.level.block.entity.vault.VaultState.UNLOCKING, "A's use");
		});
		boolean[] bTried = {false};
		helper.onEachTick(() -> {
			if (!bTried[0] && helper.getTick() > 40 && state.get() == net.minecraft.world.level.block.entity.vault.VaultState.ACTIVE) {
				bTried[0] = true;
				io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel.used(level, a, vault);
				helper.assertValueEqual(state.get(), net.minecraft.world.level.block.entity.vault.VaultState.ACTIVE, "A's second use (already rewarded)");
				io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel.used(level, b, vault);
				helper.assertValueEqual(state.get(), net.minecraft.world.level.block.entity.vault.VaultState.UNLOCKING, "B's use");
				helper.succeed();
			}
		});
	}

	@GameTest(maxTicks = 400)
	public void puzzleEndToEndSmallTest(GameTestHelper helper) {
		puzzleEndToEnd(helper, "gilded_owl", 4);
	}

	@GameTest(maxTicks = 400)
	public void puzzleEndToEndGrandTest(GameTestHelper helper) {
		puzzleEndToEnd(helper, B, 9);
	}

	@GameTest(maxTicks = 40)
	public void crafterCombinesShredsTest(GameTestHelper helper) {
		crafterCombinesShreds(helper);
	}

	@GameTest
	public void sitesAreFixedPerSeedTest(GameTestHelper helper) {
		sitesAreFixedPerSeed(helper);
	}

	@GameTest
	public void completeMapPointsAtVaultTest(GameTestHelper helper) {
		completeMapPointsAtVault(helper);
	}

	@GameTest(maxTicks = 20)
	public void cartographerSellsRelicMapsTest(GameTestHelper helper) {
		cartographerSellsRelicMaps(helper);
	}

	@GameTest(maxTicks = 100)
	public void lootTablesHoldRelicsTest(GameTestHelper helper) {
		lootTablesHoldRelics(helper);
	}

	/** Reworked Mobs' side; only loaded with that mod. */
	private static final class Crypt {
		private Crypt() {
		}

		static void check(GameTestHelper helper) {
			ServerLevel level = helper.getLevel();
			BlockPos gate = helper.absolutePos(new BlockPos(16, 7, 1));
			var noble = io.github.bubba8587.bubbas_reworked_mobs.grave.YardKinds.Wealth.NOBLE;
			long seed = 1;
			while (io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.attachments(piece(level, gate, seed)).isEmpty()) {
				seed++;
				helper.assertTrue(seed < 200, "no noble crypt seed under 200 has a vault");
			}
			var crypt = io.github.bubba8587.shared.test.TestWalls.inside(helper, io.github.bubba8587.bubbas_reworked_mobs.grave.GraveyardCommand.build(level, gate, seed, 15, 13, true,
					io.github.bubba8587.bubbas_reworked_mobs.grave.YardKinds.State.OVERGROWN, noble));
			var extra = io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.attachments(crypt);
			helper.assertTrue(extra.size() == 1 && extra.getFirst() instanceof RelicVaultPiece, "the crypt's attachment: " + extra);
			RelicVaultPiece vault = (RelicVaultPiece) extra.getFirst();
			BlockPos wall = crypt.nobleFarWall();
			helper.assertTrue(vault.kind() == RelicVaultPiece.Kind.CRYPT, "a crypt vault of kind " + vault.kind());
			helper.assertTrue(vault.stairTop().equals(wall.south()), "the stair top " + vault.stairTop() + " isn't just behind the wall " + wall);
			helper.assertTrue(!level.getBlockState(wall).isAir() && !level.getBlockState(wall.above()).isAir(), "the crypt's far wall is open");
			helper.assertTrue(level.getBlockState(wall.south()).isAir() && level.getBlockState(wall.south().above()).isAir(), "no stair landing behind the wall");
			helper.assertTrue(vault.door().getY() < wall.getY() && level.getBlockState(vault.door()).is(Blocks.IRON_DOOR), "the vault isn't under the crypt");
			helper.assertTrue(flood(level, vault.roomCentre(), vault.getBoundingBox()) != null, "the crypt vault isn't sealed");
			// Entering it earns Dig Here (vanilla's location trigger), though it stands in the crypt yard's structure, not a relic_vault
			List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces = new ArrayList<>(List.of(crypt));
			pieces.addAll(extra);
			io.github.bubba8587.bubbas_totems_artifacts.shared.world.BuiltStructures.record(level,
					io.github.bubba8587.bubbas_reworked_mobs.grave.Graveyards.CRYPT_YARD_KEY, net.minecraft.world.level.ChunkPos.containing(crypt.gate()), pieces);
			var digHere = level.getServer().getAdvancements().get(BubbasTotemsArtifacts.id("relic_vault"));
			net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
			player.snapTo(Vec3.atBottomCenterOf(vault.stairTop()));
			net.minecraft.advancements.triggers.CriteriaTriggers.LOCATION.trigger(player);
			helper.assertFalse(player.getAdvancements().getOrStartProgress(digHere).isDone(), "Dig Here at the top of the vault's stair");
			player.snapTo(Vec3.atBottomCenterOf(vault.roomCentre()));
			net.minecraft.advancements.triggers.CriteriaTriggers.LOCATION.trigger(player);
			helper.assertTrue(player.getAdvancements().getOrStartProgress(digHere).isDone(), "standing in the crypt vault didn't earn Dig Here");
			level.getServer().getPlayerList().remove(player);
			helper.succeed();
		}

		private static io.github.bubba8587.bubbas_reworked_mobs.grave.CryptYardPiece piece(ServerLevel level, BlockPos gate, long seed) {
			return new io.github.bubba8587.bubbas_reworked_mobs.grave.CryptYardPiece(seed, gate, 15, 13, true,
					io.github.bubba8587.bubbas_reworked_mobs.grave.YardTrees.forBiome(level.getBiome(gate)),
					io.github.bubba8587.bubbas_reworked_mobs.grave.YardKinds.State.OVERGROWN,
					io.github.bubba8587.bubbas_reworked_mobs.grave.YardKinds.Wealth.NOBLE,
					io.github.bubba8587.bubbas_reworked_mobs.grave.YardKinds.Climate.TEMPERATE);
		}
	}

	@GameTest(maxTicks = 20)
	public void traderShredTableGivesARealShred(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
				Identifier.fromNamespaceAndPath(BubbasTotemsArtifacts.MOD_ID, "gameplay/trader_relic_shred")));
		List<ItemStack> rolled = table.getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY));
		helper.assertTrue(rolled.size() == 1 && rolled.getFirst().is(Relics.RELIC_MAP_SHRED), "the table rolled " + rolled);
		RelicShred shred = rolled.getFirst().get(Relics.SHRED);
		helper.assertTrue(shred != null && shred.unnamed() && shred.count() < shred.size(), "a trader's shred should carry its pieces, got " + shred);
		helper.succeed();
	}
}
