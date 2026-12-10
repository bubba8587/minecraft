// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.rope;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Rope & Swinging Vine registrations, anchor interactions, and natural vine worldgen. */
public final class Ropes {
	private static final ResourceKey<Block> HANGING_ROPE_KEY = ResourceKey.create(Registries.BLOCK, BubbasWorldTweaks.id("hanging_rope"));
	public static final Block HANGING_ROPE = Registry.register(BuiltInRegistries.BLOCK, HANGING_ROPE_KEY,
			new HangingRopeBlock(false, BlockBehaviour.Properties.of()
					.mapColor(MapColor.WOOL).noCollision().instabreak().sound(BlockSoundSets.WOOL)
					.pushReaction(PushReaction.POPPED).setId(HANGING_ROPE_KEY)));

	private static final ResourceKey<Block> HANGING_VINE_KEY = ResourceKey.create(Registries.BLOCK, BubbasWorldTweaks.id("hanging_vine"));
	public static final Block HANGING_VINE = Registry.register(BuiltInRegistries.BLOCK, HANGING_VINE_KEY,
			new HangingRopeBlock(true, BlockBehaviour.Properties.of()
					.mapColor(MapColor.PLANT).noCollision().instabreak().sound(BlockSoundSets.VINE)
					.pushReaction(PushReaction.POPPED).setId(HANGING_VINE_KEY)));

	private static final ResourceKey<Item> ROPE_KEY = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id("rope"));
	public static final Item ROPE = Registry.register(BuiltInRegistries.ITEM, ROPE_KEY,
			new RopeItem(false, new Item.Properties().setId(ROPE_KEY)));

	private static final ResourceKey<Item> SWINGING_VINE_KEY = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id("swinging_vine"));
	public static final Item SWINGING_VINE = Registry.register(BuiltInRegistries.ITEM, SWINGING_VINE_KEY,
			new RopeItem(true, new Item.Properties().setId(SWINGING_VINE_KEY)));

	private static final ResourceKey<EntityType<?>> ANCHOR_KEY = ResourceKey.create(Registries.ENTITY_TYPE, BubbasWorldTweaks.id("rope_anchor"));
	public static final EntityType<RopeAnchorEntity> ROPE_ANCHOR = Registry.register(BuiltInRegistries.ENTITY_TYPE, ANCHOR_KEY,
			EntityType.Builder.<RopeAnchorEntity>of(RopeAnchorEntity::new, MobCategory.MISC)
					.sized(0.25F, 0.25F).clientTrackingRange(12).updateInterval(2).noSummon().build(ANCHOR_KEY));

	public static final MapCodec<SwingingVineFeature> SWINGING_VINE_FEATURE = Registry.register(BuiltInRegistries.FEATURE_TYPE,
			BubbasWorldTweaks.id("swinging_vine"), SwingingVineFeature.CODEC);

	public static final ResourceKey<PlacedFeature> SWINGING_VINE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE,
			BubbasWorldTweaks.id("swinging_vine"));

	private Ropes() {
	}

	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			output.insertAfter(Items.LEAD, ROPE);
			output.insertAfter(ROPE, SWINGING_VINE);
		});
		BiomeModifications.addFeature(
				BiomeSelectors.includeByKey(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE,
						Biomes.SWAMP, Biomes.MANGROVE_SWAMP),
				GenerationStep.Decoration.VEGETAL_DECORATION,
				SWINGING_VINE_PLACED);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			return onUseAnchor(player, level, hit.getBlockPos());
		});
	}

	public static boolean isValidAnchorBlock(BlockState state, boolean vine) {
		if (state.is(Blocks.TRIPWIRE_HOOK)) {
			return true;
		}
		return vine && state.is(BlockTags.LEAVES);
	}

	/** Handles attaching, extending, spanning, detaching, and gathering Rope/Swinging Vine at Hook or Leaf anchors. */
	public static InteractionResult onUseAnchor(Player player, Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		ItemStack held = player.getMainHandItem();

		// 1. If currently swinging, clicking a second valid anchor snaps the held end onto it (SPANNED)
		RopeAnchorEntity swinging = RopeSwingPhysics.activeSwing(player);
		if (swinging != null && isValidAnchorBlock(state, swinging.isVine()) && !pos.equals(swinging.anchorPos())) {
			if (level.isClientSide()) {
				return swinging.couldAttachFarEnd(pos) ? InteractionResult.SUCCESS : InteractionResult.PASS;
			}
			if (swinging.attachFarEnd(pos)) {
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}

		// 2. Holding Rope or Swinging Vine on a valid anchor -> attach new or extend existing
		if (held.getItem() instanceof RopeItem ropeItem && isValidAnchorBlock(state, ropeItem.isVine())) {
			boolean vine = ropeItem.isVine();
			RopeAnchorEntity existing = findAnchorAt(level, pos);
			if (level.isClientSide()) {
				// The client answers as the server will, so a refused click falls through to the off hand
				boolean acts = existing != null
						? existing.isVine() == vine && existing.mode() == RopeAnchorEntity.MODE_HANGING
								&& existing.ropeLength() < WorldTweaksTuning.ROPE_MAX_LENGTH
						: ((HangingRopeBlock) (vine ? HANGING_VINE : HANGING_ROPE)).canHangIn(level.getBlockState(pos.below()));
				return acts ? InteractionResult.SUCCESS : InteractionResult.PASS;
			}
			if (existing != null) {
				if (existing.isVine() == vine && existing.extend()) {
					if (!player.getAbilities().instabuild) {
						held.shrink(1);
					}
					level.playSound(null, pos, vine ? SoundEvents.VINE.placeSound().orElseThrow().value() : SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 0.9F, 1.15F);
					return InteractionResult.SUCCESS;
				}
				return InteractionResult.PASS;
			}
			if (!((HangingRopeBlock) (vine ? HANGING_VINE : HANGING_ROPE)).canHangIn(level.getBlockState(pos.below()))) {
				return InteractionResult.PASS;
			}
			RopeAnchorEntity created = ROPE_ANCHOR.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
			if (created != null) {
				created.configure(pos, vine, WorldTweaksTuning.ROPE_SEGMENT_LENGTH, 0, false);
				level.addFreshEntity(created);
				created.deployHanging();
				if (!player.getAbilities().instabuild) {
					held.shrink(1);
				}
				level.playSound(null, pos, vine ? SoundEvents.VINE.placeSound().orElseThrow().value() : SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 0.9F, 1.0F);
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}

		// 3. Empty hand on an anchor with an attached rope/vine -> gather (hanging or sneak) or detach end to swing (spanned)
		if (held.isEmpty() && (state.is(Blocks.TRIPWIRE_HOOK) || state.is(BlockTags.LEAVES))) {
			RopeAnchorEntity existing = findAnchorAt(level, pos);
			if (existing != null) {
				if (level.isClientSide()) {
					return InteractionResult.SUCCESS;
				}
				if (existing.mode() == RopeAnchorEntity.MODE_SPANNED && !player.isShiftKeyDown()) {
					if (existing.detachEndToSwing(pos, player)) {
						return InteractionResult.SUCCESS;
					}
				} else {
					existing.gather(player);
					return InteractionResult.SUCCESS;
				}
			}
		}

		return InteractionResult.PASS;
	}

	/** Finds a RopeAnchorEntity whose anchorPos or farAnchorPos matches {@code pos}. */
	public static @Nullable RopeAnchorEntity findAnchorAt(Level level, BlockPos pos) {
		AABB box = new AABB(pos).inflate(WorldTweaksTuning.ROPE_MAX_LENGTH + 2.0);
		List<RopeAnchorEntity> list = level.getEntitiesOfClass(RopeAnchorEntity.class, box,
				e -> e.isAlive() && (pos.equals(e.anchorPos()) || (e.mode() == RopeAnchorEntity.MODE_SPANNED && pos.equals(e.farAnchorPos()))));
		return list.isEmpty() ? null : list.getFirst();
	}

	/** Walks upward from a hanging rope/vine block to find its controlling RopeAnchorEntity. */
	public static @Nullable RopeAnchorEntity findAnchorAbove(Level level, BlockPos ropePos, boolean vine) {
		Block block = vine ? HANGING_VINE : HANGING_ROPE;
		BlockPos cur = ropePos;
		for (int i = 0; i <= WorldTweaksTuning.ROPE_MAX_LENGTH + 2; i++) {
			cur = cur.above();
			BlockState st = level.getBlockState(cur);
			if (st.is(block)) {
				continue;
			}
			if (isValidAnchorBlock(st, vine)) {
				return findAnchorAt(level, cur);
			}
			break;
		}
		return null;
	}
}
