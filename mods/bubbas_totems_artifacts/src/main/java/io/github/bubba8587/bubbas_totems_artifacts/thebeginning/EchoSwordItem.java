// dte:C6,B17,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The Echo Sword (specs/totems-artifacts/echoes.md, "The Echo Sword"): a diamond sword whose players' hits echo. */
public class EchoSwordItem extends Item {
	public EchoSwordItem(Item.Properties properties) {
		super(properties);
	}

	/** Vanilla's weapon hook, main target only: a player's hit gets its echo (an Echo's own swings don't). */
	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity mob, LivingEntity attacker) {
		if (attacker instanceof Player player) {
			EchoStrike.follow(player, mob);
		}
	}
}
