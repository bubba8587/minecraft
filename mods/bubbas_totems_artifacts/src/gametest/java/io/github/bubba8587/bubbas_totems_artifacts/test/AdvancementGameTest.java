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
