package com.uncreated.civilized.entity.renderer;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import com.mojang.blaze3d.vertex.PoseStack;
import com.uncreated.civilized.core.villagerinfo.Gender;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.VillagerHunger;
import com.uncreated.civilized.entity.renderer.layer.ClothingLayer;
import com.uncreated.civilized.entity.renderer.layer.EyesLayer;
import com.uncreated.civilized.entity.renderer.layer.HairLayer;
import com.uncreated.civilized.entity.renderer.layer.VillagerArmorLayer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;

public class CivilizedVillagerRenderer extends
      HumanoidMobRenderer<CivilizedVillager, CivilizedVillagerRenderState, HumanoidModel<CivilizedVillagerRenderState>> {

   public static final boolean DEBUG = false;

   // Models with a lower order are drawn first. The base skin has order of 0. These layers all use the same model as
   // the skin, so without an order they could be drawn over each other in any order.
   public static final int EYES_ORDER = 1;
   public static final int CLOTHING_ORDER = 2;
   public static final int HAIR_ORDER = 3; // hair renders over clothing

   // Wide player model (Steve) for male villagers
   private final HumanoidModel<CivilizedVillagerRenderState> wideModel;
   // Slim player model (Alex) for female villagers
   private final HumanoidModel<CivilizedVillagerRenderState> slimModel;

   public CivilizedVillagerRenderer(EntityRendererProvider.Context context) {
      super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 1);
      this.wideModel = this.model;
      this.slimModel = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM));

      // note that the order at which layers are added does not matter since 26.1. The layer's themselves use render
      // order indices.
      this.addLayer(new EyesLayer(this));
      this.addLayer(new ClothingLayer(this, context.getModelSet()));
      this.addLayer(new HairLayer(this, context.getModelSet()));
      this.addLayer(new VillagerArmorLayer(this, context)); // armour obviously renders over everything
   }

   @Override
   public CivilizedVillagerRenderState createRenderState() {
      return new CivilizedVillagerRenderState();
   }

   @Override
   public void extractRenderState(CivilizedVillager villager, CivilizedVillagerRenderState state, float partialTick) {
      super.extractRenderState(villager, state, partialTick);

      // children are drawn as scaled down adults, so vanilla must not position their held items, or pick their armour
      // textures, for its own baby models
      state.isChild = state.isBaby;
      state.isBaby = false;

      // floor sleepers are laid out as if they were in a bed facing their sleeping direction, so they fill exactly the
      // two blocks that were checked to be clear for them
      state.sleepingOnFloor = villager.isSleepingOnFloor();
      // females use the slim arms player model
      state.useSlimArmsPlayerModel = villager.getInfo().getGender() == Gender.FEMALE;
      if (state.sleepingOnFloor)
         state.bedOrientation = villager.getFloorSleepingDirection();

      // vanilla moves a sleeper back from the centre of its head block by (eyeHeight - 0.1). That suits players, but
      // our
      // villager has a lower eye height while using the full size player model, which pokes its head out past the end
      // of its bed. Setting it from the model's length instead fits the model exactly into its two blocks.
      if (state.hasPose(Pose.SLEEPING))
         state.eyeHeight = SLEEPING_MODEL_LENGTH - 0.5F + 0.1F;
      state.villagerName = villager.getInfo().getFullNameComponent();
      state.occupation = villager.getInfo().getOccupation();
      state.skin = villager.getSkin();
      state.hair = villager.getHair();
      state.eyes = villager.getEyes();
      state.clothing = villager.getClothing();
      state.health = villager.getHealth();
      state.maxHealth = villager.getMaxHealth();
      int hunger = villager.getHunger().hunger();
      Component title = villager.getInfo().getTitleTranslation();
      if (DEBUG) {
         state.title =
               Component.translatable(
                     "villager.renderer.title.extended",
                     title,
                     healthIcon(state.health, state.maxHealth),
                     Math.ceil(state.health),
                     hungerIcon(hunger),
                     hunger);
      } else {
         Component healthC =
               state.health < state.maxHealth ? healthIcon(state.health, state.maxHealth) : Component.empty();
         Component hungerC = hunger <= VillagerHunger.HUNGRY_THRESHOLD ? hungerIcon(hunger) : Component.empty();
         state.title = Component.translatable("villager.renderer.title", title, healthC, hungerC, hungerIcon(hunger));
      }
      state.currentActivity = villager.getEntityData().get(CivilizedVillager.ACTIVITY_DESCRIPTION);
      state.tagsVisible = nameTagsVisible(state);
   }

   private static final double TAG_VISIBLE_DISTANCE = 16;
   private static final double TAG_ALWAYS_VISIBLE_DISTANCE = 5;
   private static final double TAG_VISIBLE_MIN_LOOK_DOT = Math.cos(Math.toRadians(25));

   /** Villager's name tags are only visible is the player is nearby and roughly looking at the villager's direction. */
   private boolean nameTagsVisible(CivilizedVillagerRenderState state) {
      if (state.distanceToCameraSq > TAG_VISIBLE_DISTANCE * TAG_VISIBLE_DISTANCE)
         return false;
      if (state.distanceToCameraSq < TAG_ALWAYS_VISIBLE_DISTANCE * TAG_ALWAYS_VISIBLE_DISTANCE)
         return true;

      Camera camera = this.entityRenderDispatcher.camera;
      Vec3 bodyCentre = new Vec3(state.x, state.y + state.boundingBoxHeight / 2, state.z);
      Vec3 toVillager = bodyCentre.subtract(camera.position()).normalize();
      return toVillager.dot(new Vec3(camera.forwardVector())) >= TAG_VISIBLE_MIN_LOOK_DOT;
   }

   /**
    * Custom fonts for drawing icons in the villager's name tags {@code assets/civilized/font/icons.json}) Hunger and
    * Health icons are drawn as they are in vanilla, that's why we have so many different icons - each one is for an
    * overlay of some sort
    */
   private static final FontDescription ICON_FONT =
         new FontDescription.Resource(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "icons"));
   private static final String FOOD_FULL_GLYPH = "\uE000";
   private static final String FOOD_HALF_GLYPH = "\uE001";
   private static final String FOOD_EMPTY_GLYPH = "\uE002";
   private static final String HEART_CONTAINER_GLYPH = "\uE003";
   private static final String HEART_FULL_GLYPH = "\uE004";
   private static final String HEART_HALF_GLYPH = "\uE005";
   /**
    * Steps back over an icon's container, so the icon is drawn on top of it the way vanilla's health and hunger bars
    * are. Every container is 9 pixels wide.
    */
   private static final String BACK_OVER_CONTAINER = "\uE00F";
   /**
    * Pads an icon out to its container's width, so the text after it lines up the same whichever icon was drawn. The
    * font trims empty columns off each sprite, which leaves the icons narrower than their containers.
    */
   private static final String PADDING_1 = "\uE00E";
   private static final String PADDING_4 = "\uE00D";

   /** An icon drawn over its container, then padded so it takes up exactly the container's width. */
   private static String overContainer(String container, String icon, String padding) {
      return container + BACK_OVER_CONTAINER + icon + padding;
   }

   private static Component healthIcon(float health, float maxHealth) {
      String glyphs;
      if (health >= maxHealth)
         glyphs = overContainer(HEART_CONTAINER_GLYPH, HEART_FULL_GLYPH, PADDING_1);
      else if (health > 0)
         glyphs = overContainer(HEART_CONTAINER_GLYPH, HEART_HALF_GLYPH, PADDING_4);
      else
         glyphs = HEART_CONTAINER_GLYPH;

      return appendedIcon(glyphs);
   }

   private static Component hungerIcon(int hunger) {
      // like hearts, vanilla draws the empty food icon as the outline behind the full and half ones
      String glyphs;
      if (hunger > VillagerHunger.HUNGRY_THRESHOLD)
         glyphs = overContainer(FOOD_EMPTY_GLYPH, FOOD_FULL_GLYPH, PADDING_1);
      else if (hunger > 0)
         glyphs = overContainer(FOOD_EMPTY_GLYPH, FOOD_HALF_GLYPH, PADDING_1);
      else
         glyphs = FOOD_EMPTY_GLYPH;

      return appendedIcon(glyphs);
   }

   private static Component icon(String glyphs) {
      return Component.literal(glyphs).withStyle(style -> style.withFont(ICON_FONT).withColor(ChatFormatting.WHITE));
   }

   private static Component appendedIcon(String glyphs) {
      Component icon = icon(glyphs);
      return Component.translatable("villager.renderer.icon", icon);
   }

   private static Component appendIconWithValue(String glyphs, int value) {
      Component icon = icon(glyphs);
      return Component.translatable("villager.renderer.icon_with_value", icon, value);
   }

   private static final float SLEEPING_MODEL_LENGTH = 2.0F;
   private static final float STANDING_MODEL_HEIGHT = SLEEPING_MODEL_LENGTH;

   /**
    * How far a villager sleeping without a bed is drawn above the floor, in blocks. This was added because floor
    * sleepers look a little weird being halfway into the floor.
    */
   private static final float FLOOR_SLEEPING_RENDER_OFFSET = 3 / 16F;

   @Override
   protected void setupRotations(
         CivilizedVillagerRenderState renderState,
         PoseStack poseStack,
         float bodyRot,
         float scale) {
      if (renderState.hasPose(Pose.SLEEPING) && renderState.sleepingOnFloor)
         poseStack.translate(0.0F, FLOOR_SLEEPING_RENDER_OFFSET, 0.0F);

      super.setupRotations(renderState, poseStack, bodyRot, scale);
   }

   /**
    * We had to implement toggling of the wide/slim player model in this method instead of in {@code .submit}. This is
    * because the super method here {@code AgeableMobRenderer.submit} sets the model back to its adult model before
    * drawing, which would overwrite any setting of this.model we made in our implementation of .submit.
    */
   @Override
   protected void scale(CivilizedVillagerRenderState renderState, PoseStack poseStack) {
      this.model = renderState.useSlimArmsPlayerModel ? slimModel : wideModel;
      super.scale(renderState, poseStack);

      if (renderState.isChild)
         poseStack.scale(renderState.ageScale, renderState.ageScale, renderState.ageScale);
   }

   @Override
   protected float getShadowRadius(CivilizedVillagerRenderState renderState) {
      float radius = super.getShadowRadius(renderState);
      return renderState.isChild ? radius * renderState.ageScale : radius;
   }

   @Override
   protected HumanoidModel.ArmPose getArmPose(CivilizedVillager villager, HumanoidArm arm) {
      InteractionHand hand = arm == villager.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
      if (villager.isAggressive() && villager.getItemInHand(hand).getItem() instanceof BowItem)
         return HumanoidModel.ArmPose.BOW_AND_ARROW;

      return super.getArmPose(villager, arm);
   }

   @Override
   public Identifier getTextureLocation(CivilizedVillagerRenderState renderState) {
      return renderState.skin;
   }

   @Override
   protected boolean shouldShowName(CivilizedVillager p_115506_, double p_364446_) {
      return false;
   }

   @Override
   public void submit(
         CivilizedVillagerRenderState renderState,
         PoseStack pose,
         SubmitNodeCollector collector,
         CameraRenderState camera) {
      super.submit(renderState, pose, collector, camera);
      if (!renderState.tagsVisible)
         return;

      submitNameTag(renderState, pose, collector, camera);
      submitJobTag(renderState, pose, collector, camera);
      submitActivityDescription(renderState, pose, collector, camera);

      if (DEBUG)
         submitDebugInfo(renderState, pose, collector, camera);
   }

   private static final int NAME_TAG_COLOUR = 0xFFFFFF;
   private static final int TAG_COLOUR = 0xCCCCCC;

   protected void submitNameTag(
         CivilizedVillagerRenderState renderState,
         PoseStack poseStack,
         SubmitNodeCollector collector,
         CameraRenderState camera) {
      if (renderState.villagerName != null)
         submitTag(renderState.villagerName, 2.3, 0.021F, NAME_TAG_COLOUR, renderState, poseStack, collector, camera);
   }

   protected void submitJobTag(
         CivilizedVillagerRenderState renderState,
         PoseStack poseStack,
         SubmitNodeCollector collector,
         CameraRenderState camera) {
      if (renderState.title != null)
         submitTag(renderState.title, 2.05, 0.018F, TAG_COLOUR, renderState, poseStack, collector, camera);
   }

   protected void submitDebugInfo(
         CivilizedVillagerRenderState renderState,
         PoseStack poseStack,
         SubmitNodeCollector collector,
         CameraRenderState camera) {
      if (renderState.currentActivity != null) {
         submitTag(renderState.currentActivity, 2.8, 0.018F, TAG_COLOUR, renderState, poseStack, collector, camera);
      }
   }

   protected void submitActivityDescription(
         CivilizedVillagerRenderState renderState,
         PoseStack poseStack,
         SubmitNodeCollector collector,
         CameraRenderState camera) {
      if (renderState.currentActivity != null) {
         submitTag(renderState.currentActivity, 1.8, 0.018F, TAG_COLOUR, renderState, poseStack, collector, camera);
      }
   }

   /**
    * Draws a line of text above the villager's head in the same way vanilla draws name tags. The text is drawn twice:
    * <ul>
    * <li>Fully opaque solid text. Minecraft draws this with the solid parts of the world, before translucent things
    * such as water, so they can't alter the tag's text colour.</li>
    * <li>See-through text with a translucent background. Minecraft draws this last, and it shows through walls.</li>
    * </ul>
    *
    * @param height
    *           how far above an adult villager's feet, in blocks, before vanilla's usual half block
    */
   private void submitTag(
         Component text,
         double height,
         float scale,
         int colour,
         CivilizedVillagerRenderState renderState,
         PoseStack poseStack,
         SubmitNodeCollector collector,
         CameraRenderState camera) {
      // the font draws the tag's background even when there's no text, which shows up as a thin black line. Blank
      // tags happen whenever a translation is empty, e.g. when the villager isn't doing anything worth describing
      if (text.getString().isBlank())
         return;

      boolean seeThrough = !renderState.isDiscrete;

      double offset = renderState.isChild ? STANDING_MODEL_HEIGHT * (1 - renderState.ageScale) : 0;

      poseStack.pushPose();
      poseStack.translate(0, height + 0.5 - offset, 0);
      poseStack.rotate(camera.orientation);
      poseStack.scale(scale, -scale, scale);

      Font font = this.getFont();
      float x = -font.width(text) / 2.0F;
      int backgroundColour = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25F) * 255.0F) << 24;

      FormattedCharSequence line = text.getVisualOrderText();

      collector.submitText(
            poseStack,
            x,
            0,
            line,
            false,
            seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL,
            renderState.lightCoords,
            ARGB.color(0x80, colour),
            backgroundColour,
            0);

      if (seeThrough)
         collector.submitText(
               poseStack,
               x,
               0,
               line,
               false,
               Font.DisplayMode.NORMAL,
               LightCoordsUtil.lightCoordsWithEmission(renderState.lightCoords, 2),
               ARGB.opaque(colour),
               0,
               0);

      poseStack.popPose();
   }
}
