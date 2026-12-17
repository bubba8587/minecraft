// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import com.mojang.serialization.Codec;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The four cardinal dimension slots in The Beginning nexus. */
public enum DimensionSlot implements StringRepresentable {
	OVERWORLD("overworld", ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("overworld")), Direction.NORTH, 0x1A2B3C4D5E6F0001L),
	NETHER("nether", ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("the_nether")), Direction.EAST, 0x1A2B3C4D5E6F0002L),
	END("end", ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("the_end")), Direction.WEST, 0x1A2B3C4D5E6F0003L),
	SIFT("sift", ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("the_sift")), Direction.SOUTH, 0x1A2B3C4D5E6F0004L);

	public static final Codec<DimensionSlot> CODEC = StringRepresentable.fromEnum(DimensionSlot::values);

	private final String id;
	private final ResourceKey<Level> dimension;
	private final Direction cardinal;
	private final long salt;

	DimensionSlot(String id, ResourceKey<Level> dimension, Direction cardinal, long salt) {
		this.id = id;
		this.dimension = dimension;
		this.cardinal = cardinal;
		this.salt = salt;
	}

	@Override
	public String getSerializedName() {
		return id;
	}

	public ResourceKey<Level> dimension() {
		return dimension;
	}

	public Direction cardinal() {
		return cardinal;
	}

	public long salt() {
		return salt;
	}

	/** Whether this slot's dimension exists on the running server. */
	public boolean isAvailable(MinecraftServer server) {
		return server.getLevel(dimension) != null;
	}

	public @Nullable ServerLevel level(MinecraftServer server) {
		return server.getLevel(dimension);
	}

	/** Slot for a level key, or null for The Beginning or unknown dimensions. */
	public static @Nullable DimensionSlot forDimension(ResourceKey<Level> key) {
		for (DimensionSlot slot : values()) {
			if (slot.dimension.equals(key)) {
				return slot;
			}
		}
		return null;
	}
}
