package com.uncreated.civilized.ui.components.widget;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodLevel;
import com.uncreated.civilized.entity.data.mood.VillagerMood;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class MoodBarWidget extends AbstractWidget {

   private static final int BAR_TRACK_COLOUR = 0x77000000;
   private static final int TEXT_INSET = 3;
   private static final int ARROW_HEIGHT = 3;
   private static final int ARROW_COLOUR = 0xffffffff;

   private final Font font;
   private final VillagerMood mood;

   public MoodBarWidget(Font font, int x, int y, int width, CivilizedVillager villager) {
      super(x, y, width, heightFor(font), Component.translatable("menu.villager.tab.mood"));
      this.font = font;
      this.mood = villager.getMood();
   }

   public static int heightFor(Font font) {
      return barHeight(font) + ARROW_HEIGHT;
   }

   private static int barHeight(Font font) {
      return font.lineHeight + 2;
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int currentMood = mood.currentMood();
      MoodLevel currentMoodLevel = MoodLevel.fromMoodValue(currentMood);

      int color;
      if (currentMoodLevel == MoodLevel.CONTENT || currentMoodLevel == MoodLevel.HAPPY)
         color = Colors.MOOD_HAPPY;
      else if (currentMoodLevel == MoodLevel.NEUTRAL)
         color = Colors.MOOD_NEUTRAL;
      else
         color = Colors.MOOD_UNHAPPY;

      int barBottom = getY() + barHeight(font);
      graphics.fill(getX(), getY(), getRight(), barBottom, BAR_TRACK_COLOUR);
      graphics.fill(getX(), getY(), moodX(currentMood), barBottom, ARGB.opaque(color));
      graphics.drawString(
            font,
            MoodLevel.fromMoodValue(currentMood).translation(),
            getX() + TEXT_INSET,
            getY() + 2,
            Colors.TEXT_LIGHT);

      renderSmallTargetArrow(graphics, moodX(mood.targetMood()), barBottom);

      if (isHovered())
         graphics.renderTooltip(
               font,
               Component.translatable("menu.villager.mood.value", currentMood, VillagerMood.MAX_MOOD),
               mouseX,
               mouseY);
   }

   private int moodX(int moodValue) {
      // mood can be negative, so the bar's left edge is the lowest possible mood instead of just 0
      float moodRange = VillagerMood.MAX_MOOD - VillagerMood.MIN_MOOD;
      int clampedMood = Mth.clamp(moodValue, VillagerMood.MIN_MOOD, VillagerMood.MAX_MOOD);
      return getX() + Math.round(width * (clampedMood - VillagerMood.MIN_MOOD) / moodRange);
   }

   private void renderSmallTargetArrow(GuiGraphics graphics, int targetX, int y) {
      // manually draw an upwards pointing arrow on pixel row at a time :/
      int tipX = Mth.clamp(targetX, getX() + ARROW_HEIGHT - 1, getRight() - ARROW_HEIGHT);
      for (int row = 0; row < ARROW_HEIGHT; row++)
         graphics.fill(tipX - row, y + row, tipX + row + 1, y + row + 1, ARROW_COLOUR);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
