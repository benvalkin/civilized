package com.uncreated.civilized.ui.components.widget;

import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodLevel;
import com.uncreated.civilized.entity.data.mood.VillagerMood;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class SocialDevelopmentProgressWidget extends AbstractWidget {

   private static final String UP_ARROW = "\u2191";
   private static final String DOWN_ARROW = "\u2193";
   private static final String WIDEST_TEXT = "100% " + UP_ARROW;

   private final Font font;
   private final CivilizedVillager villager;
   private final VillagerMood mood;

   public SocialDevelopmentProgressWidget(Font font, int x, int y, CivilizedVillager villager) {
      super(x, y, widgetMaxWidth(font), MoodBarWidget.heightFor(font), Component.empty());
      this.font = font;
      this.villager = villager;
      this.mood = villager.getMood();
   }

   public static int widgetMaxWidth(Font font) {
      return font.width(WIDEST_TEXT);
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      if (villager.getInfo().getSocialClass() >= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         return; // there is no higher class to develop towards, so this widget will be invisible

      float points = mood.socialDevelopmentPoints();
      MoodLevel moodLevel = mood.currentMoodLevel();

      String text = (int) points + "%" + directionArrow(moodLevel, points);
      // right aligned so that the arrow and '%' symbol is always in the same place
      int textX = getRight() - font.width(text);
      graphics.drawString(font, text, textX, getY() + 2, colourFor(moodLevel));
   }

   private static int colourFor(MoodLevel moodLevel) {
      if (moodLevel == MoodLevel.HAPPY)
         return Colors.MOOD_HAPPY;
      if (moodLevel == MoodLevel.AGITATED || moodLevel == MoodLevel.UNHAPPY)
         return Colors.MOOD_UNHAPPY;

      return Colors.TEXT_LIGHT_MUTED;
   }

   private static String directionArrow(MoodLevel moodLevel, float points) {
      if (moodLevel == MoodLevel.HAPPY)
         return " " + UP_ARROW;
      if ((moodLevel == MoodLevel.AGITATED || moodLevel == MoodLevel.UNHAPPY) && points > 0)
         return " " + DOWN_ARROW;
      return "";
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
