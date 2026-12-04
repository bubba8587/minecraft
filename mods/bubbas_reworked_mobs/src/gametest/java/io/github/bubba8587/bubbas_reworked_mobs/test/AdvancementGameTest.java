// dte:C1,A3
package io.github.bubba8587.bubbas_reworked_mobs.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import io.github.bubba8587.bubbas_reworked_mobs.undead.SleeperPose;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlock;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlockEntity;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Advancements (specs/advancements.md): every file loads, and a real moment awards its advancement. */
public class AdvancementGameTest {
	private static final BlockPos SLEEPER = new BlockPos(1, 1, 1);

	/** Every advancement file of this mod (recipe unlocks aside) loaded, unless its mods aren't loaded. Core suite. */
	public void everyAdvancementLoads(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		Map<Identifier, Resource> files = server.getResourceManager().listResources("advancement",
				id -> id.getNamespace().equals(BubbasReworkedMobs.MOD_ID) && !id.getPath().startsWith("advancement/recipes/"));
		List<String> missing = new ArrayList<>();
		for (Map.Entry<Identifier, Resource> file : files.entrySet()) {
			String path = file.getKey().getPath();
			Identifier id = BubbasReworkedMobs.id(path.substring("advancement/".length(), path.length() - ".json".length()));
			if (modsLoaded(file.getValue()) && server.getAdvancements().get(id) == null) {
				missing.add(id.toString());
			}
		}
		helper.assertTrue(!files.isEmpty(), "no advancement files found");
		helper.assertTrue(missing.isEmpty(), "advancements that failed to load: " + missing);
		helper.succeed();
	}

	/** Robbing a sleeper that never wakes: the first theft is Pickpocket, the weapon and four armor pieces Clean Sweep. */
	@GameTest
	public void robbingASleeperAwardsPickpocketThenCleanSweep(GameTestHelper helper) {
		helper.setBlock(SLEEPER, ModBlocks.sleeper(UndeadVariant.SKELETON).defaultBlockState()
				.setValue(SleeperBlock.POSE, SleeperPose.SITTING).setValue(SleeperBlock.FACING, Direction.EAST));
		SleeperBlockEntity sleeper = helper.getBlockEntity(SLEEPER, SleeperBlockEntity.class);
		sleeper.setSensitivity(0.0F);
		sleeper.setGear(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
		sleeper.setGear(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		sleeper.setGear(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
		sleeper.setGear(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
		sleeper.setGear(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		AdvancementHolder pickpocket = advancement(helper, "dead/pickpocket");
		AdvancementHolder cleanSweep = advancement(helper, "dead/clean_sweep");
		helper.assertFalse(done(player, pickpocket), "Pickpocket done before any theft");
		rob(helper, player);
		helper.assertTrue(done(player, pickpocket), "the first quiet theft didn't award Pickpocket");
		for (int i = 0; i < 3; i++) {
			rob(helper, player);
		}
		helper.assertFalse(done(player, cleanSweep), "Clean Sweep before the last piece");
		rob(helper, player);
		helper.assertFalse(sleeper.hasGear(), "gear left after five thefts");
		helper.assertTrue(done(player, cleanSweep), "stripping weapon and four armor pieces didn't award Clean Sweep");
		TestPlayers.remove(helper, player);
		helper.succeed();
	}

	private static void rob(GameTestHelper helper, ServerPlayer player) {
		BlockPos abs = helper.absolutePos(SLEEPER);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(abs).relative(Direction.UP, 0.5), Direction.UP, abs, false));
	}

	private static AdvancementHolder advancement(GameTestHelper helper, String id) {
		AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(BubbasReworkedMobs.id(id));
		helper.assertTrue(holder != null, id + " missing");
		return holder;
	}

	private static boolean done(ServerPlayer player, AdvancementHolder advancement) {
		return player.getAdvancements().getOrStartProgress(advancement).isDone();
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
