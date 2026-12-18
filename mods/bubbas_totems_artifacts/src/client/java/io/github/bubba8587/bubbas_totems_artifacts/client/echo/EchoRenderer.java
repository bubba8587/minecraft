// dte:C6,B16
package io.github.bubba8587.bubbas_totems_artifacts.client.echo;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

/** An Echo drawn as its carrier: vanilla's player model, skin, armour and held items; nothing while hidden. */
public class EchoRenderer extends LivingEntityRenderer<EchoEntity, AvatarRenderState, PlayerModel> {
	private final PlayerModel wide;
	private final PlayerModel slim;
	private final PlayerSkinRenderCache skins;

	public EchoRenderer(EntityRendererProvider.Context context) {
		super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
		this.wide = this.model;
		this.slim = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
		this.skins = context.getPlayerSkinRenderCache();
		this.addLayer(new HumanoidArmorLayer<>(this,
				ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), part -> new PlayerModel(part, false)),
				context.getEquipmentRenderer()));
		this.addLayer(new PlayerItemInHandLayer<>(this));
		this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getPlayerSkinRenderCache()));
		this.addLayer(new WingsLayer<>(this, context.getModelSet(), context.getEquipmentRenderer()));
	}

	@Override
	public AvatarRenderState createRenderState() {
		return new AvatarRenderState();
	}

	@Override
	public void extractRenderState(EchoEntity echo, AvatarRenderState state, float partialTicks) {
		super.extractRenderState(echo, state, partialTicks);
		HumanoidMobRenderer.extractHumanoidRenderState(echo, state, partialTicks, this.itemModelResolver);
		HumanoidModel.ArmPose held = echo.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
		boolean right = echo.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
		state.rightArmPose = right ? held : HumanoidModel.ArmPose.EMPTY;
		state.leftArmPose = right ? HumanoidModel.ArmPose.EMPTY : held;
		state.skin = this.skins.getOrDefault(echo.profile()).playerSkin();
		state.id = echo.getId();
	}

	@Override
	public void submit(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		this.model = state.skin.model() == PlayerModelType.SLIM ? this.slim : this.wide;
		super.submit(state, poseStack, collector, camera);
	}

	@Override
	public Identifier getTextureLocation(AvatarRenderState state) {
		return state.skin.body().texturePath();
	}

	@Override
	protected void scale(AvatarRenderState state, PoseStack poseStack) {
		poseStack.scale(0.9375F, 0.9375F, 0.9375F);
	}

	/** Names only as a mob's: a custom name under the crosshair. */
	@Override
	protected boolean shouldShowName(EchoEntity echo, double distanceToCameraSq) {
		return super.shouldShowName(echo, distanceToCameraSq)
				&& (echo.shouldShowName() || echo.hasCustomName() && echo == this.entityRenderDispatcher.crosshairPickEntity);
	}

	@Override
	public boolean shouldRender(EchoEntity echo, Frustum culler, double camX, double camY, double camZ, float partialTicks) {
		return !echo.isHidden() && super.shouldRender(echo, culler, camX, camY, camZ, partialTicks);
	}
}
