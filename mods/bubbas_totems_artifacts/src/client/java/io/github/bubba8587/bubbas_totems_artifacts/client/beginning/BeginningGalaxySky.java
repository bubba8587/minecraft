// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.beginning;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * The Beginning's galaxy: a cube map ({@code textures/environment/beginning_galaxy.png}, faces in a 3x2 grid)
 * drawn additively in place of the sun, moon and stars, as bright as {@code visual/star_brightness}.
 */
public final class BeginningGalaxySky {
	public static final Identifier TEXTURE = BubbasTotemsArtifacts.id("textures/environment/beginning_galaxy.png");
	private static final float DISTANCE = 100.0F;
	/** Face directions (forward, right, up), with right x up = forward; same order and frames as make_beginning_sky.py. */
	private static final float[][][] FACES = {
			{{1, 0, 0}, {0, 0, -1}, {0, 1, 0}},
			{{-1, 0, 0}, {0, 0, 1}, {0, 1, 0}},
			{{0, 1, 0}, {1, 0, 0}, {0, 0, -1}},
			{{0, -1, 0}, {1, 0, 0}, {0, 0, 1}},
			{{0, 0, 1}, {1, 0, 0}, {0, 1, 0}},
			{{0, 0, -1}, {-1, 0, 0}, {0, 1, 0}},
	};
	private static @Nullable GpuBuffer cube;
	private static @Nullable TextureHandle texture;

	private BeginningGalaxySky() {
	}

	/** Whether the sky being drawn is The Beginning's (its sun, moon and vanilla stars never show). */
	public static boolean active() {
		var level = Minecraft.getInstance().level;
		return level != null && BeginningTuning.isBeginning(level);
	}

	/** Before the sky pass opens: loads the texture and builds the cube (neither may happen inside a render pass). */
	public static void prepare() {
		if (!active()) {
			texture = null;
			return;
		}
		if (cube == null) {
			cube = buildCube();
		}
		texture = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE);
	}

	public static void render(RenderPass renderPass, float brightness) {
		TextureHandle texture = BeginningGalaxySky.texture;
		if (brightness <= 0.0F || cube == null || texture == null) {
			return;
		}
		RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
		GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
				.writeTransform(RenderSystem.getModelViewMatrixCopy(), new Vector4f(1.0F, 1.0F, 1.0F, Math.min(brightness, 1.0F)));
		renderPass.pushDebugGroup(() -> "Beginning galaxy");
		renderPass.setPipeline(RenderSystem.getCompiledPipeline(
				RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.CELESTIAL)), renderPass.activeSubpass()));
		RenderSystem.bindDefaultUniforms(renderPass);
		renderPass.setUniform("DynamicTransforms", transforms);
		renderPass.setUniform("Sampler0", texture.textureView(), texture.sampler());
		renderPass.setVertexBuffer(0, cube.slice());
		renderPass.setIndexBuffer(indices.getBuffer(36), indices.type());
		renderPass.drawIndexed(36, 1, 0, 0, 0);
		renderPass.popDebugGroup();
	}

	private static GpuBuffer buildCube() {
		int[][] corners = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
		// A quarter texel (32x) in from each face's edge, so nearest sampling never reads the neighbouring face
		float inset = 0.25F / 2048.0F;
		try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(24 * DefaultVertexFormat.POSITION_TEX.getVertexSize())) {
			BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX);
			for (int i = 0; i < FACES.length; i++) {
				float[] f = FACES[i][0];
				float[] r = FACES[i][1];
				float[] u = FACES[i][2];
				int col = i % 3;
				int row = i / 3;
				for (int[] c : corners) {
					float a = 2 * c[0] - 1;
					float b = 2 * c[1] - 1;
					float s = Math.clamp(c[0], inset, 1 - inset);
					float t = Math.clamp(c[1], inset, 1 - inset);
					builder.addVertex(DISTANCE * (f[0] + a * r[0] - b * u[0]), DISTANCE * (f[1] + a * r[1] - b * u[1]),
							DISTANCE * (f[2] + a * r[2] - b * u[2])).setUv((col + s) / 3.0F, (row + t) / 2.0F);
				}
			}
			try (MeshData mesh = builder.buildOrThrow()) {
				return RenderSystem.getDevice().createBuffer(() -> "Beginning galaxy cube", 32, mesh.vertexBuffer());
			}
		}
	}
}
