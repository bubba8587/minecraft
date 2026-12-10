// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.shared.test.TestWalls;
import io.github.bubba8587.bubbas_reworked_mobs.grave.CryptYardPiece;
import io.github.bubba8587.bubbas_reworked_mobs.grave.GraveyardCommand;
import io.github.bubba8587.bubbas_reworked_mobs.grave.YardKinds;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Noble dead in gemmed armor (Infused Gems): some of them. Milestone. */
public class NobleFineryGameTest {
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 20)
	public void nobleDeadWearGems(GameTestHelper helper) {
		var level = helper.getLevel();
		CryptYardPiece piece = TestWalls.inside(helper, GraveyardCommand.build(level, helper.absolutePos(new BlockPos(16, 7, 1)), 71L, 15, 13, true, YardKinds.State.OVERGROWN,
				YardKinds.Wealth.NOBLE));
		BoundingBox box = piece.getBoundingBox();
		int armoured = 0;
		int gemmed = 0;
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (!(level.getBlockEntity(pos) instanceof SleeperBlockEntity sleeper)) {
				continue;
			}
			if (!sleeper.getGear(EquipmentSlot.LEGS).isEmpty()) {
				armoured++;
				for (EquipmentSlot slot : SleeperBlockEntity.SLOTS) {
					ItemStack stack = sleeper.getGear(slot);
					if (!stack.isEmpty() && hasGems(stack)) {
						gemmed++;
						break;
					}
				}
			}
		}
		helper.assertTrue(armoured > 0, "the noble crypt should hold sleepers in full armor");
		helper.assertTrue(gemmed > 0, "some noble sleepers' gear carries gems: " + gemmed + " of " + armoured);
		helper.succeed();
	}

	/** Whether the stack carries any of Infused Gems' data. */
	private static boolean hasGems(ItemStack stack) {
		return !stack.getComponentsPatch().forget(type -> {
			var id = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
			return id == null || !id.getNamespace().equals("bubbas_infused_gems");
		}).isEmpty();
	}
}
