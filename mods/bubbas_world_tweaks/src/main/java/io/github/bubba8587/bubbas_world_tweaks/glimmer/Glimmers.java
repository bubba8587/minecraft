// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.glimmer;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import org.jspecify.annotations.Nullable;

/** The Glimmer registration and Allay -> Glimmer transformation (Sneak + Glowstone Dust). */
public final class Glimmers {
	private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, BubbasWorldTweaks.id("glimmer"));
	public static final EntityType<GlimmerEntity> GLIMMER = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
			EntityType.Builder.<GlimmerEntity>of(GlimmerEntity::new, MobCategory.CREATURE)
					.sized(0.35F, 0.6F).eyeHeight(0.36F).clientTrackingRange(10).build(KEY));

	private static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id("glimmer_spawn_egg"));
	public static final Item GLIMMER_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(GLIMMER).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.SPAWN_EGG).setId(EGG_KEY)));

	private Glimmers() {
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(GLIMMER, GlimmerEntity.createAttributes());
		ServerTickEvents.END_LEVEL_TICK.register(GlimmerLights::tick);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS)
				.register(output -> output.insertAfter(TetherGolems.TETHER_GOLEM_SPAWN_EGG, GLIMMER_SPAWN_EGG));
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(entity instanceof Allay allay)) {
				return InteractionResult.PASS;
			}
			ItemStack held = player.getMainHandItem();
			if (!player.isShiftKeyDown() || !held.is(Items.GLOWSTONE_DUST)) {
				return InteractionResult.PASS;
			}
			if (level.isClientSide()) {
				return InteractionResult.SUCCESS;
			}
			GlimmerEntity transformed = transformAllay((ServerLevel) level, allay, player);
			if (transformed != null) {
				if (!player.getAbilities().instabuild) {
					held.shrink(1);
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}

	/** Transforms a vanilla Allay into a yellow Glimmer bound to {@code owner}. */
	public static @Nullable GlimmerEntity transformAllay(ServerLevel level, Allay allay, @Nullable Player owner) {
		GlimmerEntity glimmer = GLIMMER.create(level, EntitySpawnReason.CONVERSION);
		if (glimmer == null) {
			return null;
		}
		glimmer.snapTo(allay.getX(), allay.getY(), allay.getZ(), allay.getYRot(), allay.getXRot());
		if (allay.hasCustomName()) {
			glimmer.setCustomName(allay.getCustomName());
			glimmer.setCustomNameVisible(allay.isCustomNameVisible());
		}
		if (owner != null) {
			glimmer.setOwner(owner.getUUID());
		}
		ItemStack carried = allay.getMainHandItem();
		if (!carried.isEmpty()) {
			allay.spawnAtLocation(level, carried.copy());
			allay.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		}
		for (ItemStack stack : allay.getInventory().removeAllItems()) {
			allay.spawnAtLocation(level, stack);
		}
		level.addFreshEntity(glimmer);
		if (owner instanceof net.minecraft.server.level.ServerPlayer maker) {
			io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.award(maker, "glimmer_made");
		}
		level.sendParticles(ParticleTypes.END_ROD, allay.getX(), allay.getY() + 0.35, allay.getZ(), 16, 0.3, 0.3, 0.3, 0.04);
		level.playSound(null, allay.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 1.35F);
		allay.discard();
		return glimmer;
	}
}
