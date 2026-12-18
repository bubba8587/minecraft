// dte:C6,B17,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SmithingTemplateItem;

/** The Echo Upgrade smithing template: vanilla's netherite upgrade template's tooltip and slot icons, for diamond gear and an echo shard. */
public final class EchoUpgradeTemplate {
	private static final String KEY = "item." + BubbasTotemsArtifacts.MOD_ID + ".smithing_template.echo_upgrade.";

	private EchoUpgradeTemplate() {
	}

	public static SmithingTemplateItem create(Item.Properties properties) {
		return new SmithingTemplateItem(
				Component.translatable(KEY + "applies_to").withStyle(ChatFormatting.BLUE),
				Component.translatable(KEY + "ingredients").withStyle(ChatFormatting.BLUE),
				Component.translatable(KEY + "base_slot_description"),
				Component.translatable(KEY + "additions_slot_description"),
				List.of(slot("sword"), slot("helmet"), slot("chestplate"), slot("leggings"), slot("boots")),
				List.of(BubbasTotemsArtifacts.id("container/slot/echo_shard")),
				properties);
	}

	private static Identifier slot(String name) {
		return Identifier.withDefaultNamespace("container/slot/" + name);
	}
}
