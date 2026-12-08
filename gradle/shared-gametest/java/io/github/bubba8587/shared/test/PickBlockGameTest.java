// dte:B20
package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/** Shared core test: middle-click (pick block) on any block or placed entity of ours gives an item (specs/quality.md "Pick block"). */
public class PickBlockGameTest {
	/** Blocks that pick nothing by design: an empty loot display holds nothing to give. Liquids pick nothing, as vanilla's. */
	private static final Set<String> EMPTY_BLOCKS = Set.of("bubbas_reworked_mobs:loot_display");
	/** Entities with no item, like vanilla's area effect clouds and markers: spider silk, nests and lava geysers. */
	private static final Set<String> NO_ITEM_ENTITIES = Set.of(
			"bubbas_reworked_mobs:spider_nest", "bubbas_reworked_mobs:spun_web", "bubbas_reworked_mobs:silk_cocoon",
			"bubbas_world_tweaks:lava_geyser");

	private static Set<String> ourNamespaces() {
		Set<String> out = new TreeSet<>();
		for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
			String id = mod.getMetadata().getId();
			if (id.startsWith("bubbas_") && !id.endsWith("-test")) out.add(id);
		}
		return out;
	}

	/** Every state of every block, as the server's pick-block handler asks it (with and without data). */
	@GameTest
	public void everyBlockAndPlacedEntityPicks(GameTestHelper helper) {
		Set<String> ns = ourNamespaces();
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
		List<String> problems = new ArrayList<>();
		for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
			if (!ns.contains(id.getNamespace()) || EMPTY_BLOCKS.contains(id.toString())) continue;
			Block block = BuiltInRegistries.BLOCK.getValue(id);
			if (block instanceof LiquidBlock) continue;
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				ItemStack plain = state.getCloneItemStack(level, pos, false);
				ItemStack data = state.getCloneItemStack(level, pos, true);
				if (plain.isEmpty() || data.isEmpty()) {
					problems.add("block " + state);
					break;
				}
			}
		}
		for (Identifier id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
			if (!ns.contains(id.getNamespace()) || NO_ITEM_ENTITIES.contains(id.toString())) continue;
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
			Entity entity = type.create(level, EntitySpawnReason.COMMAND);
			if (entity == null || entity instanceof Projectile) continue;
			// Mobs pick their spawn egg through vanilla's Mob.getPickResult; ours without one are vanilla-mob variants
			if (entity instanceof Mob) continue;
			ItemStack pick = entity.getPickResult();
			if (pick == null || pick.isEmpty()) problems.add("entity " + id);
		}
		helper.assertTrue(problems.isEmpty(), Component.literal("pick block gives nothing (" + problems.size() + "):\n" + String.join("\n", problems)));
		helper.succeed();
	}
}
