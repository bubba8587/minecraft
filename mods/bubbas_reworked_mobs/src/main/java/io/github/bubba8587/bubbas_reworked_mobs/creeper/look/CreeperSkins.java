// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.creeper.look;

import java.util.Comparator;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.WatcherSpawning;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

/**
 * Creeper skins: picked once where a creeper first appears, saved and synced to clients. Underground in a dimension
 * with a sky (no open sky above it, leaves aside): stone or deepslate by the ground it stands on; elsewhere the biome's skin.
 */
public final class CreeperSkins {
	/** Biome tag folder: data/<ns>/tags/worldgen/biome/creeper_skin/<skin>.json. */
	public static final String TAG_PREFIX = "creeper_skin/";
	/** Saved for creepers whose biome has no skin. */
	public static final Identifier VANILLA = BubbasReworkedMobs.id("vanilla");
	/** Underground skins. */
	public static final Identifier STONE = BubbasReworkedMobs.id("stone");
	public static final Identifier DEEPSLATE = BubbasReworkedMobs.id("deepslate");
	/** Ground blocks that give the deepslate skin underground (below y 0 it is deepslate anyway). */
	public static final TagKey<Block> DEEPSLATE_GROUND = TagKey.create(Registries.BLOCK, BubbasReworkedMobs.id("creeper_deepslate_ground"));
	/** Cave biomes whose own skin also applies underground. */
	public static final TagKey<Biome> KEPT_UNDERGROUND = TagKey.create(Registries.BIOME, BubbasReworkedMobs.id("creeper_skin_kept_underground"));

	public static final AttachmentType<Identifier> SKIN = AttachmentRegistry.create(BubbasReworkedMobs.id("creeper_skin"),
			builder -> builder.persistent(Identifier.CODEC).syncWith(Identifier.STREAM_CODEC, AttachmentSyncPredicate.all()));

	private CreeperSkins() {
	}

	public static void initialize() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Creeper creeper && !creeper.hasAttached(SKIN)) {
				pick(creeper);
			}
		});
	}

	/** The skin for a biome: its creeper_skin/ tag (first by id when several match), else {@link #VANILLA}. */
	public static Identifier skinFor(Holder<Biome> biome) {
		return biome.tags()
				.map(TagKey::location)
				.filter(id -> id.getPath().startsWith(TAG_PREFIX) && id.getPath().length() > TAG_PREFIX.length())
				.min(Comparator.comparing(Identifier::toString))
				.map(id -> id.withPath(id.getPath().substring(TAG_PREFIX.length())))
				.orElse(VANILLA);
	}

	public static void pick(Creeper creeper) {
		Level level = creeper.level();
		BlockPos pos = creeper.blockPosition();
		Holder<Biome> biome = level.getBiome(pos);
		boolean underground = level.dimensionType().hasSkyLight() && !WatcherSpawning.underSky(level, pos) && !biome.is(KEPT_UNDERGROUND);
		creeper.setAttached(SKIN, underground ? undergroundSkin(level, BlockPos.containing(creeper.getX(), creeper.getY() - 0.2, creeper.getZ())) : skinFor(biome));
	}

	/** Stone or deepslate, by the ground block. */
	public static Identifier undergroundSkin(Level level, BlockPos ground) {
		return ground.getY() < 0 || level.getBlockState(ground).is(DEEPSLATE_GROUND) ? DEEPSLATE : STONE;
	}

	public static Identifier skin(Creeper creeper) {
		return creeper.getAttachedOrElse(SKIN, VANILLA);
	}
}
