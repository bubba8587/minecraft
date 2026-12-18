// dte:A3
package io.github.bubba8587.bubbas_totems_artifacts.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Advancements (specs/advancements.md): every file loads, the mod's event trigger awards, a statue earns its two. */
public class AdvancementGameTest {
	/** Every advancement file of this mod (recipe unlocks aside) loaded, unless its mods aren't loaded. */
	@GameTest
	public void everyAdvancementLoads(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		Map<Identifier, Resource> files = server.getResourceManager().listResources("advancement",
				id -> id.getNamespace().equals(BubbasTotemsArtifacts.MOD_ID) && !id.getPath().startsWith("advancement/recipes/"));
		List<String> missing = new ArrayList<>();
		for (Map.Entry<Identifier, Resource> file : files.entrySet()) {
			String path = file.getKey().getPath();
			Identifier id = Identifier.fromNamespaceAndPath(BubbasTotemsArtifacts.MOD_ID,
					path.substring("advancement/".length(), path.length() - ".json".length()));
			if (modsLoaded(file.getValue()) && server.getAdvancements().get(id) == null) {
				missing.add(id.toString());
			}
		}
		helper.assertTrue(!files.isEmpty(), "no advancement files found");
		helper.assertTrue(missing.isEmpty(), "advancements that failed to load: " + missing);
		helper.succeed();
	}

	/** A custom event awards its advancement. */
	@GameTest
	public void eventAwardsItsAdvancement(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		AdvancementHolder blink = advancement(helper, "end_teleport");
		helper.assertFalse(done(player, blink), "done before the event");
		EventTrigger.award(player, "end_teleport");
		helper.assertTrue(done(player, blink), "end_teleport didn't award Blink and You'll Miss It");
		helper.succeed();
	}

	/** Setting down a Totem of Undying statue earns Strike a Pose and Idol Hands through vanilla's placed-block trigger. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void undyingStatueEarnsStrikeAPoseAndIdolHands(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		AdvancementHolder statue = advancement(helper, "statue");
		AdvancementHolder idol = advancement(helper, "undying_idol");
		BlockPos floor = new BlockPos(2, 0, 2);
		helper.setBlock(floor, Blocks.STONE);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 5.5));
		player.snapTo(at.x, at.y, at.z, 180.0F, 45.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		player.setShiftKeyDown(true);
		BlockHitResult hit = new BlockHitResult(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)), Direction.UP, helper.absolutePos(floor), false);
		helper.assertFalse(done(player, statue), "Strike a Pose done before placing");
		TotemStatueBlock.placeFrom(new UseOnContext(player, InteractionHand.MAIN_HAND, hit), TotemType.UNDYING);
		helper.assertTrue(done(player, statue), "placing a statue didn't award Strike a Pose");
		helper.assertTrue(done(player, idol), "placing a Totem of Undying statue didn't award Idol Hands");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** Verifies the Beginning loop's advancement parents and triggers: weathered gate, Echo, Finality Echo, and haunted camp clear. */
	public void beginningLoopAdvancementTriggers(GameTestHelper helper) {
		net.minecraft.server.level.ServerLevel level = helper.getLevel();
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		AdvancementHolder spaceBefore = advancement(helper, "enter_the_beginning");
		AdvancementHolder backToSquareOne = advancement(helper, "beginning");
		AdvancementHolder weatheredGate = advancement(helper, "weathered_gate");
		AdvancementHolder echoSlain = advancement(helper, "echo_slain");
		AdvancementHolder finalityEcho = advancement(helper, "finality_echo");
		AdvancementHolder hauntedCleared = advancement(helper, "haunted_camp_cleared");

		helper.assertTrue(BubbasTotemsArtifacts.id("weathered_gate").equals(spaceBefore.value().parent().orElse(null)),
				"enter_the_beginning should sit under weathered_gate, got " + spaceBefore.value().parent());
		helper.assertTrue(BubbasTotemsArtifacts.id("root").equals(backToSquareOne.value().parent().orElse(null)),
				"beginning should stay under root, got " + backToSquareOne.value().parent());
		helper.assertTrue(BubbasTotemsArtifacts.id("finality_echo").equals(advancement(helper, "cool_kids").value().parent().orElse(null)),
				"cool_kids should sit under finality_echo, got " + advancement(helper, "cool_kids").value().parent());

		// Weathered gate: vanilla location trigger with structure predicate
		BlockPos origin = helper.absolutePos(new BlockPos(8, 2, 8));
		var chunk = level.getChunk(origin);
		var structure = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
				.getValueOrThrow(io.github.bubba8587.bubbas_totems_artifacts.thebeginning.WeatheredGatePiece.STRUCTURE);
		var piece = new io.github.bubba8587.bubbas_totems_artifacts.thebeginning.WeatheredGatePiece(origin, Direction.SOUTH, 1L, 0);
		var starts = new java.util.HashMap<>(chunk.getAllStarts());
		var refs = new java.util.HashMap<>(chunk.getAllReferences());
		try {
			chunk.setStartForStructure(structure, new net.minecraft.world.level.levelgen.structure.StructureStart(
					structure, chunk.getPos(), 0, new net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer(List.of(piece))));
			chunk.addReferenceForStructure(structure, chunk.getPos().pack());
			helper.assertFalse(done(player, weatheredGate), "weathered_gate done before trigger");
			player.snapTo(Vec3.atBottomCenterOf(origin));
			net.minecraft.advancements.triggers.CriteriaTriggers.LOCATION.trigger(player);
			helper.assertTrue(done(player, weatheredGate), "standing in weathered_gate didn't award Half the Story");
		} finally {
			chunk.setAllStarts(starts);
			chunk.setAllReferences(refs);
		}

		// Echo vs Finality Echo
		var echo = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner.spawnAt(
				level, helper.absolutePos(new BlockPos(12, 1, 8)), player);
		helper.assertTrue(echo != null, "ordinary Echo didn't spawn");
		echo.hurtServer(level, level.damageSources().playerAttack(player), 1000.0F);
		helper.assertTrue(done(player, echoSlain), "killing an Echo didn't award Mirror Match");
		helper.assertFalse(done(player, finalityEcho), "killing an ordinary Echo shouldn't award Face Yourself");

		var overworld = level.getServer().overworld();
		var metKey = io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.FINALITY_ECHO_MET;
		Boolean wasMet = overworld.getAttached(metKey);
		try {
			var waiting = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner.spawnWaiting(level, player);
			helper.assertTrue(waiting != null, "Finality Echo didn't spawn");
			waiting.hurtServer(level, level.damageSources().playerAttack(player), 1000.0F);
			helper.assertTrue(done(player, finalityEcho), "killing the Finality Echo didn't award Face Yourself");
		} finally {
			if (wasMet == null) {
				overworld.removeAttached(metKey);
			} else {
				overworld.setAttached(metKey, wasMet);
			}
		}

		// Normal outpost clear must not award haunted_camp_cleared; haunted clear must
		BlockPos bannerPos = helper.absolutePos(new BlockPos(8, 1, 12));
		var box = new net.minecraft.world.level.levelgen.structure.BoundingBox(
				bannerPos.getX() - 3, bannerPos.getY() - 1, bannerPos.getZ() - 3,
				bannerPos.getX() + 3, bannerPos.getY() + 3, bannerPos.getZ() + 3);
		var site = io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites.registerOutpost(level, box, null);
		try {
			placeOminousBanner(level, bannerPos);
			io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites.tidy(level, site);
			io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites.recheck(level, site);
			player.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 1, 10))));
			level.setBlock(bannerPos, Blocks.AIR.defaultBlockState(), 3);
			io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites.recheck(level, site);
			helper.assertFalse(done(player, hauntedCleared), "clearing a normal camp shouldn't award Laid to Rest");

			placeOminousBanner(level, bannerPos);
			io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites.recheck(level, site);
			helper.assertTrue(io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites.haunt(level, site) && site.haunted() && site.armed(),
					"camp should turn haunted and armed");
			level.setBlock(bannerPos, Blocks.AIR.defaultBlockState(), 3);
			io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites.recheck(level, site);
			helper.assertTrue(done(player, hauntedCleared), "clearing a haunted camp didn't award Laid to Rest");

			// Totem Pole: 11 player-filled plinths (including Undying) plus Beginning; excludes Unending
			AdvancementHolder allTotems = advancement(helper, "all_totems");
			player.getInventory().clearContent();
			int slot = 0;
			for (var plinth : io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder.PLINTHS) {
				if (plinth.type() != TotemType.SIFTING && plinth.type() != TotemType.UNDYING) {
					ItemStack stack = new ItemStack(plinth.type().item());
					player.getInventory().setItem(slot++, stack);
					net.minecraft.advancements.triggers.CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), stack);
				}
			}
			ItemStack beginning = new ItemStack(io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems.TOTEM_OF_THE_BEGINNING);
			player.getInventory().setItem(slot++, beginning);
			net.minecraft.advancements.triggers.CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), beginning);
			ItemStack unending = new ItemStack(io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems.TOTEM_OF_UNENDING);
			player.getInventory().setItem(slot++, unending);
			net.minecraft.advancements.triggers.CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), unending);
			helper.assertFalse(done(player, allTotems), "all_totems shouldn't finish before Totem of Undying");

			ItemStack undying = new ItemStack(Items.TOTEM_OF_UNDYING);
			player.getInventory().setItem(slot, undying);
			net.minecraft.advancements.triggers.CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), undying);
			helper.assertTrue(done(player, allTotems), "all_totems didn't finish with the 12 sanctuary totems");
		} finally {
			level.setBlock(bannerPos, Blocks.AIR.defaultBlockState(), 3);
			io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites.forgetIn(level, box);
			level.getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	private static void placeOminousBanner(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
		level.setBlock(pos, Blocks.BANNER.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState(), 3);
		if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.BannerBlockEntity banner) {
			banner.applyComponentsFromItemStack(net.minecraft.world.entity.raid.Raid.getOminousBannerInstance(
					level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BANNER_PATTERN)));
			banner.setChanged();
		}
	}

	private static AdvancementHolder advancement(GameTestHelper helper, String path) {
		AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(BubbasTotemsArtifacts.id(path));
		helper.assertTrue(holder != null, path + " missing");
		return holder;
	}

	private static boolean done(ServerPlayer player, AdvancementHolder holder) {
		return player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	private static boolean modsLoaded(Resource resource) {
		try (Reader reader = resource.openAsReader()) {
			JsonElement conditions = JsonParser.parseReader(reader).getAsJsonObject().get("fabric:load_conditions");
			if (conditions == null) {
				return true;
			}
			for (JsonElement c : conditions.getAsJsonArray()) {
				JsonObject condition = c.getAsJsonObject();
				for (JsonElement mod : condition.getAsJsonArray("values")) {
					if (!FabricLoader.getInstance().isModLoaded(mod.getAsString())) {
						return false;
					}
				}
			}
			return true;
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
