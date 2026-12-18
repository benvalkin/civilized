package com.uncreated.civilized.ui.components.widget;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodLevel;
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
   private final VillagerInfo info;
   private final List<CivilizedVillager> householdAdults;
   private boolean shadow = true;

   public SocialDevelopmentProgressWidget(Font font, int x, int y, CivilizedVillager villager) {
      this(font, x, y, villager.getInfo(), List.of(villager));
   }

   public SocialDevelopmentProgressWidget(
         Font font,
         int x,
         int y,
         VillagerInfo info,
         List<CivilizedVillager> householdAdults) {
      super(x, y, widgetMaxWidth(font), MoodBarWidget.heightFor(font), Component.empty());
      this.font = font;
      this.info = info;
      this.householdAdults = householdAdults;
   }

   public SocialDevelopmentProgressWidget lightMode() {
      this.shadow = false;
      return this;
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
      if (info.getSocialClass() >= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         return; // there is no higher class to develop towards, so this widget will be invisible

      float points = info.getSocialDevelopmentPoints();
      Optional<MoodLevel> moodLevel = calculateHouseholdAverageMood();

      String text = (int) points + "%" + moodLevel.map(level -> directionArrow(level, points)).orElse("");
      // right aligned so that the arrow and '%' symbol is always in the same place
      int textX = getRight() - font.width(text);
      int colour = moodLevel.map(SocialDevelopmentProgressWidget::colourFor).orElse(Colors.TEXT_LIGHT_MUTED);
      graphics.drawString(font, text, textX, getY() + 2, colour, shadow);

      if (isHovered())
         graphics.renderTooltip(font, buildTooltip(info), mouseX, mouseY);
   }

   private Optional<MoodLevel> calculateHouseholdAverageMood() {

      if (householdAdults.isEmpty())
         return Optional.empty();

      float averageMood = (float) householdAdults.stream().mapToInt(v -> v.getMood().currentMood()).average().orElse(0);
      return Optional.of(MoodLevel.fromMoodValue(Math.round(averageMood)));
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
