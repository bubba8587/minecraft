// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.client.grave;

import com.mojang.math.Axis;
import io.github.bubba8587.bubbas_reworked_mobs.grave.GraveTextLayout;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.client.renderer.blockentity.state.StandingSignRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * A gravestone's carved text: vanilla's sign text renderer, placed on the stone's face (specs/graveyards.md
 * "Rendering").
 */
public class GravestoneRenderer extends AbstractSignRenderer<StandingSignRenderState> {
	/** Text offsets from the block's centre, just proud of the face. */
	private static final float FACE_OFFSET = (GraveTextLayout.FACE_Z - 8.0F) / 16.0F + 0.003F;
	private static final float TEXT_HEIGHT = (GraveTextLayout.TEXT_CENTRE_Y - 8.0F) / 16.0F;
	private static final float SCALE = 1.0F / (16.0F * GraveTextLayout.FONT_PX_PER_BLOCK_PX);
	private static final SignRenderState.SignTransformations[] TRANSFORMATIONS = buildTransformations();

	public GravestoneRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public StandingSignRenderState createRenderState() {
		return new StandingSignRenderState();
	}

	@Override
	public void extractRenderState(SignBlockEntity blockEntity, StandingSignRenderState state, float partialTicks, Vec3 cameraPosition,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
		int rotation = blockEntity.getBlockState().getValue(StandingSignBlock.ROTATION) & 15;
		state.transformations = TRANSFORMATIONS[rotation];
	}

	private static SignRenderState.SignTransformations[] buildTransformations() {
		SignRenderState.SignTransformations[] out = new SignRenderState.SignTransformations[16];
		for (int i = 0; i < 16; i++) {
			float angle = RotationSegment.convertToDegrees(i);
			out[i] = new SignRenderState.SignTransformations(text(angle, true), text(angle, false));
		}
		return out;
	}

	private static Transformation text(float angle, boolean front) {
		Matrix4f m = new Matrix4f().translate(0.5F, 0.5F, 0.5F).rotate(Axis.YP.rotationDegrees(-angle));
		if (!front) {
			m.rotate(Axis.YP.rotationDegrees(180.0F));
		}
		return new Transformation(m.translate(0.0F, TEXT_HEIGHT, FACE_OFFSET).scale(SCALE, -SCALE, SCALE));
	}
}
