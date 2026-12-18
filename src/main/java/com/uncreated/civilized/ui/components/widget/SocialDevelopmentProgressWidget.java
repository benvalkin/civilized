package com.uncreated.civilized.ui.components.widget;

import java.util.ArrayList;
import java.util.List;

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
import net.minecraft.util.FormattedCharSequence;

public class SocialDevelopmentProgressWidget extends AbstractWidget {

   private static final String UP_ARROW = "\u2191";
   private static final String DOWN_ARROW = "\u2193";
   private static final String WIDEST_TEXT = "100% " + UP_ARROW;
   private static final int TOOLTIP_MAX_WIDTH = 200;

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
      VillagerInfo info = villager.getInfo();
      if (info.getSocialClass() >= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         return; // there is no higher class to develop towards, so this widget will be invisible

      float points = info.getSocialDevelopmentPoints();
      MoodLevel moodLevel = mood.currentMoodLevel();

      String text = (int) points + "%" + directionArrow(moodLevel, points);
      // right aligned so that the arrow and '%' symbol is always in the same place
      int textX = getRight() - font.width(text);
      graphics.drawString(font, text, textX, getY() + 2, colourFor(moodLevel));

      if (isHovered())
         graphics.renderTooltip(font, buildTooltip(info), mouseX, mouseY);
   }

   private List<FormattedCharSequence> buildTooltip(VillagerInfo info) {
      Component nextClass =
            VillagerInfo.getSocialClassTranslation(info.getSocialClass() + 1).copy().withColor(Colors.SOCIAL_CLASS);
      Component progress = Component.translatable("menu.villager.social_development.progress", nextClass);
      Component description =
            Component.translatable("menu.villager.social_development.description").withColor(Colors.TEXT_LIGHT_MUTED);

      List<FormattedCharSequence> lines = new ArrayList<>(font.split(progress, TOOLTIP_MAX_WIDTH));
      lines.add(FormattedCharSequence.EMPTY);
      lines.addAll(font.split(description, TOOLTIP_MAX_WIDTH));
      return lines;
   }

   private static int colourFor(MoodLevel moodLevel) {
      if (moodLevel == MoodLevel.HAPPY)
         return Colors.SOCIAL_CLASS;
      if (moodLevel == MoodLevel.AGITATED || moodLevel == MoodLevel.UNHAPPY)
         return Colors.VALIDATION_ERROR;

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
