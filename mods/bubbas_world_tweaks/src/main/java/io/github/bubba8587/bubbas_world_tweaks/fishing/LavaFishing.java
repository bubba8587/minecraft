// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.fishing;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootTable;

/** Lava fishing (specs/world-tweaks/lava-fishing.md): which fluid a hook is in, its loot table and its particles. */
public final class LavaFishing {
	public static final ResourceKey<LootTable> LAVA = key("gameplay/fishing/lava");
	public static final ResourceKey<LootTable> SOULFIRE_LAVA = key("gameplay/fishing/soulfire_lava");
	public static final ResourceKey<LootTable> SOULFIRE_LAVA_TREASURE = key("gameplay/fishing/soulfire_lava/treasure");
	public static final ResourceKey<LootTable> LAVA_TREASURE = key("gameplay/fishing/lava/treasure");
	public static final ResourceKey<LootTable> LAVA_JUNK = key("gameplay/fishing/lava/junk");
	public static final ResourceKey<LootTable> SOULFIRE_LAVA_JUNK = key("gameplay/fishing/soulfire_lava/junk");
	public static final ResourceKey<Enchantment> FIRE_FISHING = ResourceKey.create(Registries.ENCHANTMENT, BubbasWorldTweaks.id("fire_fishing"));
	public static final ResourceKey<Enchantment> SOULGUARD = ResourceKey.create(Registries.ENCHANTMENT,
			Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "soulguard"));

	private LavaFishing() {
	}

	private static ResourceKey<LootTable> key(String path) {
		return ResourceKey.create(Registries.LOOT_TABLE, BubbasWorldTweaks.id(path));
	}

	/** The fluid at the hook's block, when it is lava of either kind; otherwise null. */
	public static FluidState lavaAt(Entity hook) {
		FluidState state = hook.level().getFluidState(BlockPos.containing(hook.position()));
		return state.is(FluidTags.LAVA) ? state : null;
	}

	/** The top face of the lava the hook is in: a bite can dip the hook into a lower block. */
	public static double surfaceTop(Entity hook) {
		BlockPos.MutableBlockPos pos = BlockPos.containing(hook.position()).mutable();
		for (int i = 0; i < SURFACE_SEARCH && hook.level().getFluidState(pos.above()).is(FluidTags.LAVA); i++) {
			pos.move(0, 1, 0);
		}
		return pos.getY() + 1.0;
	}

	private static final int SURFACE_SEARCH = 4;

	public static boolean inLava(Entity hook) {
		return lavaAt(hook) != null;
	}

	public static boolean inSoulfireLava(Entity hook) {
		FluidState lava = lavaAt(hook);
		return lava != null && SoulfireLava.isSoulfireLava(lava);
	}

	/** The enchantment a rod needs to fish this lava: Soulguard for Soulfire Lava (Reworked Mobs'), else Fire Fishing. */
	public static ResourceKey<Enchantment> needs(FluidState lava) {
		return SoulfireLava.isSoulfireLava(lava) ? SOULGUARD : FIRE_FISHING;
	}

	/** Whether the hook's rod (its owner's, in either hand) carries what this lava needs. */
	public static boolean canFish(Entity hook, FluidState lava) {
		if (!(hook instanceof FishingHook fishing) || !(fishing.getPlayerOwner() instanceof Player player)) {
			return false;
		}
		ItemStack rod = player.getMainHandItem().is(Items.FISHING_ROD) ? player.getMainHandItem() : player.getOffhandItem();
		return hook.registryAccess().lookup(Registries.ENCHANTMENT).flatMap(r -> r.get(needs(lava)))
				.map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, rod) > 0).orElse(false);
	}

	/** In lava its rod can't fish: the line burns. */
	public static boolean lineBurns(Entity hook) {
		FluidState lava = lavaAt(hook);
		return lava != null && !canFish(hook, lava);
	}

	/** The catch table for a hook in lava, or the given table when it isn't. */
	public static ResourceKey<LootTable> table(Entity hook, ResourceKey<LootTable> water) {
		FluidState lava = lavaAt(hook);
		if (lava == null || !canFish(hook, lava)) {
			return water;
		}
		return SoulfireLava.isSoulfireLava(lava) ? SOULFIRE_LAVA : LAVA;
	}

	/** Vanilla's water fishing particle, swapped for its lava sibling when the hook is in lava. */
	public static ParticleOptions particle(Entity hook, ParticleOptions water) {
		FluidState lava = lavaAt(hook);
		if (lava == null) {
			return water;
		}
		boolean soul = SoulfireLava.isSoulfireLava(lava);
		if (water == ParticleTypes.FISHING) {
			return soul ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
		}
		if (water == ParticleTypes.BUBBLE) {
			return soul ? ParticleTypes.SOUL : ParticleTypes.LAVA;
		}
		if (water == ParticleTypes.SPLASH) {
			return ParticleTypes.LAVA;
		}
		return water;
	}
}
