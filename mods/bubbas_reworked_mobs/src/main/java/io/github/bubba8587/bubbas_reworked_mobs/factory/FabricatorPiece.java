// dte:C1,B15,B17,B19
package io.github.bubba8587.bubbas_reworked_mobs.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jspecify.annotations.Nullable;

/**
 * Structure piece for an Ancient Fabricator (specs/mob-factory/real-structures.md). Uses a cheap conservative bounding
 * box at STRUCTURE_STARTS time so locating never builds the full FactoryDesign; postProcess places each chunk's slice.
 */
public class FabricatorPiece extends StructurePiece {
	private final FabricatorSite site;

	public FabricatorPiece(FabricatorSite site) {
		super(Fabricators.PIECE_TYPE, 0, conservativeBox(site));
		this.site = site;
	}

	public FabricatorPiece(CompoundTag tag) {
		super(Fabricators.PIECE_TYPE, tag);
		BlockPos origin = BlockPos.of(tag.getLongOr("Origin", 0L));
		Rotation rotation = Rotation.values()[Math.floorMod(tag.getIntOr("Turns", 0), 4)];
		long seed = tag.getLongOr("Seed", 0L);
		FactoryDesign.Mob mob = FactoryDesign.Mob.byId(tag.getStringOr("Mob", FactoryDesign.Mob.ZOMBIE.id()));
		@Nullable BlockPos cityLocal = tag.getBooleanOr("HasCity", false)
				? new BlockPos(tag.getIntOr("CityX", 0), tag.getIntOr("CityY", 0), tag.getIntOr("CityZ", 0))
				: null;
		this.site = new FabricatorSite(origin, rotation, seed, mob, cityLocal);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putLong("Origin", this.site.origin().asLong());
		tag.putInt("Turns", this.site.rotation().ordinal());
		tag.putLong("Seed", this.site.seed());
		tag.putString("Mob", this.site.mob().id());
		BlockPos city = this.site.cityLocal();
		tag.putBoolean("HasCity", city != null);
		if (city != null) {
			tag.putInt("CityX", city.getX());
			tag.putInt("CityY", city.getY());
			tag.putInt("CityZ", city.getZ());
		}
	}

	public FabricatorSite site() {
		return this.site;
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
			BoundingBox box, ChunkPos chunkPos, BlockPos pos) {
		this.site.design().placeIn(level, generator, this.site.origin(), this.site.rotation(), box,
				RandomSource.create(this.site.seed() ^ box.minX() * 31L ^ box.minZ()));
	}

	/** Conservative world box covering the cavern and (if linked) the tunnel up to its end, without building FactoryDesign. */
	private static BoundingBox conservativeBox(FabricatorSite site) {
		BlockPos a = site.world(new BlockPos(-36, -15, -36));
		BlockPos b = site.world(new BlockPos(36, 36, 56));
		int minX = Math.min(a.getX(), b.getX());
		int minY = Math.min(a.getY(), b.getY());
		int minZ = Math.min(a.getZ(), b.getZ());
		int maxX = Math.max(a.getX(), b.getX());
		int maxY = Math.max(a.getY(), b.getY());
		int maxZ = Math.max(a.getZ(), b.getZ());
		BlockPos cityLocal = site.cityLocal();
		if (cityLocal != null) {
			double dx = cityLocal.getX();
			double dz = cityLocal.getZ() - 12.0;
			double len = Math.hypot(dx, dz);
			double run = Math.max(8.0, len - FactoryDesign.CITY_TUNNEL_END);
			double ratio = len > 0.0 ? run / len : 0.0;
			BlockPos endLocal = new BlockPos((int) Math.round(dx * ratio), Math.max(-6, Math.min(6, cityLocal.getY())), (int) Math.round(12.0 + dz * ratio));
			BlockPos endWorld = site.world(endLocal);
			minX = Math.min(minX, endWorld.getX() - 8);
			minY = Math.min(minY, endWorld.getY() - 8);
			minZ = Math.min(minZ, endWorld.getZ() - 8);
			maxX = Math.max(maxX, endWorld.getX() + 8);
			maxY = Math.max(maxY, endWorld.getY() + 10);
			maxZ = Math.max(maxZ, endWorld.getZ() + 8);
		}
		return new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
	}
}
