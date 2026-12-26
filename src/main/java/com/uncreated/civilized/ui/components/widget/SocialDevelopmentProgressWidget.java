package com.uncreated.civilized.ui.components.widget;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.jetbrains.annotations.Nullable;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodLevel;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;

public class SocialDevelopmentProgressWidget extends AbstractWidget {

   private static final String UP_ARROW = "\u2191";
   private static final String DOWN_ARROW = "\u2193";
   private static final String WIDEST_TEXT = "100% " + UP_ARROW;
   private static final int TOOLTIP_MAX_WIDTH = 200;

   private final Font font;
   private int defaultTextColor;
   private final VillagerInfo citizen;
   private final List<CivilizedVillager> householdAdults;
   private boolean shadow = true;

   public SocialDevelopmentProgressWidget(Font font, int x, int y, VillagerInfo citizen) {
      super(x, y, widgetMaxWidth(font), MoodBarWidget.heightFor(font), Component.empty());
      this.font = font;
      this.defaultTextColor = Colors.TEXT_LIGHT_MUTED;
      this.citizen = citizen;
      this.householdAdults = findClientLoadedHouseholdAdults(citizen);
   }

   public SocialDevelopmentProgressWidget lightMode() {
      this.shadow = false;
      this.defaultTextColor = Colors.TEXT_DARK_MUTED;
      return this;
   }

   public static int widgetMaxWidth(Font font) {
      return font.width(WIDEST_TEXT);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      if (citizen.getSocialClass() >= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         return; // there is no higher class to develop towards, so this widget will be invisible

      float points = citizen.getSocialDevelopmentPoints();
      Optional<Integer> householdMood = calculateHouseholdAverageMood();
      Optional<MoodLevel> moodLevel = householdMood.map(MoodLevel::fromMoodValue);

      String text = (int) points + "%" + moodLevel.map(level -> directionArrow(level, points)).orElse("");
      // right aligned so that the arrow and '%' symbol is always in the same place
      int textX = getRight() - font.width(text);
      int colour = moodLevel.map(this::colourFor).orElse(defaultTextColor);
      graphics.text(font, text, textX, getY() + 2, colour, shadow);

      if (isHovered())
         graphics.setTooltipForNextFrame(font, buildTooltip(citizen, householdMood.orElse(null)), mouseX, mouseY);
   }

   private Optional<Integer> calculateHouseholdAverageMood() {

      if (householdAdults.isEmpty())
         return Optional.empty();

      float averageMood = (float) householdAdults.stream().mapToInt(v -> v.getMood().currentMood()).average().orElse(0);
      return Optional.of(Math.round(averageMood));
   }

   private List<FormattedCharSequence> buildTooltip(VillagerInfo info, @Nullable Integer householdMood) {
      Component nextClass =
            VillagerInfo.getSocialClassTranslation(info.getSocialClass() + 1).copy().withColor(Colors.SOCIAL_CLASS);
      Component progress = Component.translatable("menu.villager.social_development.progress", nextClass);

      List<FormattedCharSequence> lines = new ArrayList<>(font.split(progress, TOOLTIP_MAX_WIDTH));

      Component description =
            Component.translatable("menu.villager.social_development.description").withColor(Colors.TEXT_LIGHT_MUTED);

      lines.add(FormattedCharSequence.EMPTY);
      lines.addAll(font.split(description, TOOLTIP_MAX_WIDTH));

      if (householdMood != null) {
         // householdMood may be unknown when none of the household's adults are loaded on the client

         lines.add(FormattedCharSequence.EMPTY);

         MoodLevel moodLevel = MoodLevel.fromMoodValue(householdMood);
         Component level = moodLevel.translation().copy().withColor(MoodBarWidget.colourFor(moodLevel));
         Component householdMoodLine =
               Component.translatable("menu.villager.social_development.household_mood", level, householdMood)
                     .withColor(Colors.TEXT_LIGHT_MUTED);
         lines.addAll(font.split(householdMoodLine, TOOLTIP_MAX_WIDTH));
      }

      return lines;
   }

   private int colourFor(MoodLevel moodLevel) {
      if (moodLevel == MoodLevel.HAPPY)
         return Colors.SOCIAL_CLASS;
      if (moodLevel == MoodLevel.AGITATED || moodLevel == MoodLevel.UNHAPPY)
         return Colors.VALIDATION_ERROR;

      return defaultTextColor;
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

   private List<CivilizedVillager> findClientLoadedHouseholdAdults(VillagerInfo citizen) {

      Set<VillagerInfo> householdAdults =
            ClientVillagerStore.INSTANCE.getOccupants(citizen.getHomeBuildingId())
                  .stream()
                  .filter(v -> !v.isChild())
                  .collect(Collectors.toSet());

      List<CivilizedVillager> found = new ArrayList<>();
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null || householdAdults.isEmpty())
         return found;

      for (Entity entity : level.entitiesForRendering()) {
         if (entity instanceof CivilizedVillager villager && householdAdults.contains(villager.getInfo()))
            found.add(villager);
      }
      return found;
   }
}
