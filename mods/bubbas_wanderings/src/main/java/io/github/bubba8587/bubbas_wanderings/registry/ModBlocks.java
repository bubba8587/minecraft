// dte:B15
package io.github.bubba8587.bubbas_wanderings.registry;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Block of Wanderite: the emerald block's twin (the owner asked for it, so B15 is met). */
public final class ModBlocks {
	public static final Block WANDERITE_BLOCK;

	static {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, BubbasWanderings.id("wanderite_block"));
		WANDERITE_BLOCK = Registry.register(BuiltInRegistries.BLOCK, key,
				new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_BLOCK).mapColor(MapColor.COLOR_RED).setId(key)));
	}

	private ModBlocks() {
	}

	public static void initialize() {
	}
}
