package com.uncreated.civilized.ui.components.widget;

import java.util.List;

import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.core.villagerinfo.skills.MoodEffects;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodLevel;
import com.uncreated.civilized.entity.data.mood.VillagerMood;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class MoodBarWidget extends AbstractWidget {

   private static final int TEXT_INSET = 3;
   private static final int ARROW_HEIGHT = 3;
   private static int arrowColor = 0xffffffff;
   private static int barTrackColor = 0x77000000;

   private final Font font;
   private final CivilizedVillager villager;
   private final VillagerMood mood;

   public MoodBarWidget(Font font, int x, int y, int width, CivilizedVillager villager) {
      super(x, y, width, heightFor(font), Component.translatable("menu.villager.tab.mood"));
      this.font = font;
      this.villager = villager;
      this.mood = villager.getMood();
   }

   public MoodBarWidget lightMode() {
      barTrackColor = 0x99000000;
      arrowColor = barTrackColor;
      return this;
   }

   public static int heightFor(Font font) {
      return barHeight(font) + ARROW_HEIGHT;
   }

   private static int barHeight(Font font) {
      return font.lineHeight + 2;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      int currentMood = mood.currentMood();
      MoodLevel currentMoodLevel = mood.currentMoodLevel();

      int color = colourFor(currentMoodLevel);

      int barBottom = getY() + barHeight(font);
      graphics.fill(getX(), getY(), getRight(), barBottom, barTrackColor);
      graphics.fill(getX(), getY(), moodX(currentMood), barBottom, ARGB.opaque(color));
      graphics.text(font, currentMoodLevel.translation(), getX() + TEXT_INSET, getY() + 2, Colors.TEXT_LIGHT);

      renderSmallTargetArrow(graphics, moodX(mood.targetMood()), barBottom);

      if (isHovered())
         graphics.setComponentTooltipForNextFrame(font, buildTooltip(currentMood, currentMoodLevel), mouseX, mouseY);
   }

   public static int colourFor(MoodLevel moodLevel) {
      if (moodLevel == MoodLevel.CONTENT || moodLevel == MoodLevel.HAPPY)
         return Colors.MOOD_HAPPY;
      if (moodLevel == MoodLevel.NEUTRAL)
         return Colors.MOOD_NEUTRAL;
      return Colors.MOOD_UNHAPPY;
   }

   private List<Component> buildTooltip(int currentMood, MoodLevel moodLevel) {
      Component moodLine = Component.translatable("menu.villager.mood.value", currentMood);

      VillagerInfo info = villager.getInfo();
      if (info.getSettlementId() == null || info.getOccupation().is(VillagerOccupations.UNEMPLOYED))
         return List.of(moodLine);

      int percent = Math.round((MoodEffects.moodMultiplier(moodLevel) - 1) * 100);

      if (mood.isUnhappyEnoughToStrike())
         return List.of(
               moodLine,
               Component.translatable("menu.villager.mood.too_unhappy_to_work").withColor(Colors.VALIDATION_ERROR));

      int percentColour;
      if (percent > 0)
         percentColour = Colors.VALIDATION_SUCCESS;
      else if (percent < 0)
         percentColour = Colors.VALIDATION_ERROR;
      else
         return List.of(moodLine);

      return List.of(
            moodLine,
            Component.translatable("menu.villager.mood.work_speed", String.format("%+d%%", percent))
                  .withColor(percentColour));
   }

   private int moodX(int moodValue) {
      // mood can be negative, so the bar's left edge is the lowest possible mood instead of just 0
      float moodRange = VillagerMood.MAX_MOOD - VillagerMood.MIN_MOOD;
      int clampedMood = Mth.clamp(moodValue, VillagerMood.MIN_MOOD, VillagerMood.MAX_MOOD);
      return getX() + Math.round(width * (clampedMood - VillagerMood.MIN_MOOD) / moodRange);
   }

   private void renderSmallTargetArrow(GuiGraphicsExtractor graphics, int targetX, int y) {
      // manually draw an upwards pointing arrow on pixel row at a time :/
      int tipX = Mth.clamp(targetX, getX() + ARROW_HEIGHT - 1, getRight() - ARROW_HEIGHT);
      for (int row = 0; row < ARROW_HEIGHT; row++)
         graphics.fill(tipX - row, y + row, tipX + row + 1, y + row + 1, arrowColor);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
