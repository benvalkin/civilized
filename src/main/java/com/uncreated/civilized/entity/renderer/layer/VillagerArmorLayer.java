package com.uncreated.civilized.entity.renderer.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.uncreated.civilized.entity.renderer.CivilizedVillagerRenderState;
import com.uncreated.civilized.entity.renderer.CivilizedVillagerRenderer;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

public class VillagerArmorLayer
      extends RenderLayer<CivilizedVillagerRenderState, HumanoidModel<CivilizedVillagerRenderState>> {

   private final HumanoidArmorLayer<CivilizedVillagerRenderState, HumanoidModel<CivilizedVillagerRenderState>, HumanoidModel<CivilizedVillagerRenderState>> wideArmor;
   private final HumanoidArmorLayer<CivilizedVillagerRenderState, HumanoidModel<CivilizedVillagerRenderState>, HumanoidModel<CivilizedVillagerRenderState>> slimArmor;

   public VillagerArmorLayer(CivilizedVillagerRenderer renderer, EntityRendererProvider.Context context) {
      super(renderer);
      wideArmor = createArmorLayer(renderer, context, ModelLayers.PLAYER_ARMOR);
      slimArmor = createArmorLayer(renderer, context, ModelLayers.PLAYER_SLIM_ARMOR);
   }

   private static HumanoidArmorLayer<CivilizedVillagerRenderState, HumanoidModel<CivilizedVillagerRenderState>, HumanoidModel<CivilizedVillagerRenderState>> createArmorLayer(
         CivilizedVillagerRenderer renderer,
         EntityRendererProvider.Context context,
         ArmorModelSet<ModelLayerLocation> armorModels) {
      return new HumanoidArmorLayer<>(
            renderer,
            ArmorModelSet.bake(armorModels, context.getModelSet(), HumanoidModel::new),
            context.getEquipmentRenderer());
   }

   @Override
   public void submit(
         PoseStack poseStack,
         SubmitNodeCollector collector,
         int packedLight,
         CivilizedVillagerRenderState renderState,
         float yRot,
         float xRot) {
      HumanoidArmorLayer<CivilizedVillagerRenderState, ?, ?> armor =
            renderState.useSlimArmsPlayerModel ? slimArmor : wideArmor;
      armor.submit(poseStack, collector, packedLight, renderState, yRot, xRot);
   }
}
