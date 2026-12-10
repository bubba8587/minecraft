package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/**
 * Our own mob types sit in every vanilla entity type tag their vanilla kin sits in (undead, arthropod, fall damage
 * immune, freeze hurts extra...), and every mob a mod registers names its kin or says it has none
 * (specs/quality.md "Vanilla tag parity").
 */
public final class VanillaTagParity {
	private VanillaTagParity() {
	}

	/**
	 * Fails listing every gap: a mob of {@code namespace} in neither map, or one missing from a vanilla tag its kin is in.
	 * {@code skip} holds "tag" or "our_type tag" ids judged on purpose, each with its reason.
	 */
	public static void check(GameTestHelper helper, String namespace, Map<EntityType<?>, EntityType<?>> kin, Set<EntityType<?>> noKin,
			Map<String, String> skip) {
		List<String> gaps = new ArrayList<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(namespace) || kin.containsKey(type) || noKin.contains(type)) {
				continue;
			}
			Entity probe = type.create(helper.getLevel(), EntitySpawnReason.LOAD);
			if (probe instanceof Mob) {
				gaps.add(id(type) + " names no vanilla kin");
			}
			if (probe != null) {
				probe.discard();
			}
		}
		List<HolderSet.Named<EntityType<?>>> tags = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENTITY_TYPE).listTags().toList();
		kin.forEach((ours, vanilla) -> {
			for (HolderSet.Named<EntityType<?>> tag : tags) {
				TagKey<EntityType<?>> key = tag.key();
				String tagId = key.location().toString();
				if (!key.location().getNamespace().equals("minecraft") || skip.containsKey(tagId) || skip.containsKey(id(ours) + " " + tagId)) {
					continue;
				}
				if (vanilla.builtInRegistryHolder().is(key) && !ours.builtInRegistryHolder().is(key)) {
					gaps.add(id(ours) + " is missing #" + tagId + " (its kin " + id(vanilla) + " is in it)");
				}
			}
		});
		helper.assertTrue(gaps.isEmpty(), "vanilla tag parity:\n  " + String.join("\n  ", gaps));
	}

	private static String id(EntityType<?> type) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
	}
}
