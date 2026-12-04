// dte:A3
package io.github.bubba8587.bubbas_infused_gems.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.bubba8587.bubbas_infused_gems.BubbasInfusedGems;
import io.github.bubba8587.bubbas_infused_gems.advancement.EventTrigger;
import io.github.bubba8587.bubbas_infused_gems.balance.Balance;
import io.github.bubba8587.bubbas_infused_gems.effect.GemTotals;
import io.github.bubba8587.bubbas_infused_gems.effect.WornEffects;
import io.github.bubba8587.bubbas_infused_gems.gem.Gem;
import io.github.bubba8587.bubbas_infused_gems.gem.GemText;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Advancements (specs/advancements.md): every file loads, the mod's event trigger awards, worn sockets earn theirs. */
public class AdvancementGameTest {
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};

	/** Every advancement file of this mod (recipe unlocks aside) loaded, unless its mods aren't loaded. */
	@GameTest
	public void everyAdvancementLoads(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		Map<Identifier, Resource> files = server.getResourceManager().listResources("advancement",
				id -> id.getNamespace().equals(BubbasInfusedGems.MOD_ID) && !id.getPath().startsWith("advancement/recipes/"));
		List<String> missing = new ArrayList<>();
		for (Map.Entry<Identifier, Resource> file : files.entrySet()) {
			String path = file.getKey().getPath();
			Identifier id = Identifier.fromNamespaceAndPath(BubbasInfusedGems.MOD_ID,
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
		AdvancementHolder grind = advancement(helper, "grind");
		helper.assertFalse(done(player, grind), "done before the event");
		EventTrigger.award(player, "gems_ground");
		helper.assertTrue(done(player, grind), "gems_ground didn't award Second Thoughts");
		GemKit.remove(helper, player);
		helper.succeed();
	}

	/** One fully socketed piece earns Bedazzled; a fully socketed set earns Crown Jewels, through the worn refresh. */
	@GameTest
	public void fullSocketsEarnBedazzledThenCrownJewels(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		AdvancementHolder piece = advancement(helper, "full_piece");
		AdvancementHolder crown = advancement(helper, "crown_jewels");
		Gem g = GemKit.gem("speed", 0.5);
		player.setItemSlot(GemTotals.ARMOR[1], GemKit.socketed(BalanceGameTest.armor("netherite", PIECES[1]), g, g, g));
		WornEffects.refresh(player);
		helper.assertTrue(done(player, piece), "a full chestplate didn't award Bedazzled");
		helper.assertFalse(done(player, crown), "one full piece awarded Crown Jewels");
		for (int i = 0; i < PIECES.length; i++) {
			player.setItemSlot(GemTotals.ARMOR[i], GemKit.socketed(BalanceGameTest.armor("netherite", PIECES[i]), g, g, g));
		}
		WornEffects.refresh(player);
		helper.assertTrue(done(player, crown), "twelve worn gems didn't award Crown Jewels");
		GemKit.remove(helper, player);
		helper.succeed();
	}

	/** A real brewing stand inverting a gem earns Silver Lining for a player beside it. */
	@GameTest(maxTicks = 900)
	public void brewingStandInversionEarnsSilverLining(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		AdvancementHolder invert = advancement(helper, "invert");
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		Vec3 beside = helper.absoluteVec(new Vec3(2.5, 1.0, 1.5));
		player.snapTo(beside.x, beside.y, beside.z);
		BrewingStandBlockEntity stand = helper.getBlockEntity(pos, BrewingStandBlockEntity.class);
		Balance b = Balance.get();
		Gem gem = new Gem(GemText.holder("speed"), 6, 3, (float) (b.infusion(6).factor() * b.grades.get("strongest")), Optional.empty(),
				Optional.of(new Gem.Roll(GemText.holder("hunger"), (float) b.drawbackOne)));
		stand.setItem(0, GemKit.item(gem));
		stand.setItem(3, new ItemStack(Items.FERMENTED_SPIDER_EYE));
		stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
		helper.assertFalse(done(player, invert), "done before brewing");
		helper.succeedWhen(() -> {
			helper.assertTrue(done(player, invert), "the inversion brew didn't award Silver Lining");
			GemKit.remove(helper, player);
		});
	}

	private static AdvancementHolder advancement(GameTestHelper helper, String path) {
		AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(BubbasInfusedGems.id(path));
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
