// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.Locale;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A puzzle site: its kind, the one block whose state solves it, and whether it has paid (specs/wanderings/README.md). */
public record Site(Kind kind, BlockPos pos, boolean solved) {
	public static final Codec<Site> CODEC = RecordCodecBuilder.create(i -> i.group(
			Kind.CODEC.fieldOf("kind").forGetter(Site::kind),
			BlockPos.CODEC.fieldOf("pos").forGetter(Site::pos),
			Codec.BOOL.optionalFieldOf("solved", false).forGetter(Site::solved)).apply(i, Site::new));

	public Site(Kind kind, BlockPos pos) {
		this(kind, pos.immutable(), false);
	}

	public Site asSolved() {
		return new Site(kind, pos, true);
	}

	/** Whether this state at the site's block solves it. */
	public boolean solvedBy(BlockState state) {
		return kind.solvedBy(state);
	}

	public enum Kind implements StringRepresentable {
		/** A lone out-of-place block: solved when it is broken. */
		LONE_BLOCK,
		/** The centre of an X of ground blocks: solved when it is dug out. */
		DIG,
		/** A cold campfire: solved when a campfire there is lit. */
		CAMPFIRE;

		public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

		public boolean solvedBy(BlockState state) {
			return switch (this) {
				case LONE_BLOCK, DIG -> state.canBeReplaced();
				case CAMPFIRE -> state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT);
			};
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
