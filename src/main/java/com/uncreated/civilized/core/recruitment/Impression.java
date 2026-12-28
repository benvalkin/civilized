package com.uncreated.civilized.core.recruitment;

import static com.uncreated.civilized.core.dialogue.DialogueLines.text;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.uncreated.civilized.core.building.BuildingStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerStore;
import com.uncreated.civilized.entity.data.mood.MoodLevel;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.network.chat.MutableComponent;

public record Impression(List<AttractivenessSource> attractiveness, MoodLevel moodLevel, int hospitality,
      int required) {

   private static final int DIFFICULTY_PER_CITIZEN_LEVEL1 = 2;

   private static final String TOOLTIPS = "recruitment/tooltips";
   private static final int DIFFICULTY_PER_CITIZEN_LEVEL2 = 3;

   public static Impression compute(
         VillagerInfo visitor,
         VisitorHospitality hospitality,
         MoodLevel moodLevel,
         UUID settlementId,
         BuildingStore buildingStore,
         VillagerStore villagerStore) {
      Set<VillagerInfo> citizens = villagerStore.getCitizens(settlementId);
      return new Impression(
            SettlementAttractiveness.compute(settlementId, citizens, buildingStore, villagerStore),
            moodLevel,
            hospitality.getWholePoints(),
            impressionRequired(visitor, citizens.size()));
   }

   private static int impressionRequired(VillagerInfo visitor, int settlementPopulation) {
      ImpressionRequirement impressionRequirement = visitor.getNpcRole().recruitTier();
      if (impressionRequirement == ImpressionRequirement.NOT_RECRUITABLE
            || impressionRequirement == ImpressionRequirement.LOW)
         // temperament multiplier doesn't work on not recruitable due to int overflow, and LOW is best left constant to
         // avoid accidentally making it impossible to acquire starter villagers
         return impressionRequirement.impressionRequired();

      int difficultyPerCitizen;
      if (settlementPopulation < 10)
         difficultyPerCitizen = DIFFICULTY_PER_CITIZEN_LEVEL1;
      else
         difficultyPerCitizen = DIFFICULTY_PER_CITIZEN_LEVEL2;

      int baseRequired = impressionRequirement.impressionRequired() + settlementPopulation * difficultyPerCitizen;

      float temperamentMultiplier = visitor.perLifetimeRandom(5).nextInt(80, 120) / 100f;
      // multiplied and rounded to nearest 5
      return (int) Math.round(baseRequired * temperamentMultiplier / 5.0) * 5;
   }

   public int total() {
      return SettlementAttractiveness.total(attractiveness) + hospitality + impressionFromMoodLevel();
   }

   private int impressionFromMoodLevel() {
      return switch (moodLevel) {
      case HAPPY -> 5;
      case CONTENT -> 2;
      case NEUTRAL -> 0;
      case AGITATED -> -3;
      case UNHAPPY -> -6;
      };
   }

   public boolean isWillingToJoin() {
      return total() >= required;
   }

   public MutableComponent breakdown() {
      MutableComponent tooltip =
            text(TOOLTIPS, "impression", total(), required)
                  .withColor(total() >= required ? Colors.VALIDATION_SUCCESS : Colors.TEXT_LIGHT);

      // settlement attractiveness
      for (AttractivenessSource source : attractiveness) {
         if (source.value() < 0)
            tooltip.append("\n")
                  .append(
                        text(TOOLTIPS, "negative_source", source.name(), source.value())
                              .withColor(Colors.VALIDATION_ERROR_MUTED));
         else
            tooltip.append("\n")
                  .append(text(TOOLTIPS, "source", source.name(), source.value()).withColor(Colors.TEXT_LIGHT_MUTED));
      }

      // mood
      int impressionFromMoodLevel = impressionFromMoodLevel();
      if (impressionFromMoodLevel > 0)
         tooltip.append("\n")
               .append(text(TOOLTIPS, "good_mood", impressionFromMoodLevel).withColor(Colors.TEXT_LIGHT_MUTED));
      else if (impressionFromMoodLevel < 0)
         tooltip.append("\n")
               .append(text(TOOLTIPS, "poor_mood", impressionFromMoodLevel).withColor(Colors.VALIDATION_ERROR_MUTED));

      // hospitality
      if (hospitality > 0)
         tooltip.append("\n").append(text(TOOLTIPS, "hospitality", hospitality).withColor(Colors.FAMILY));

      return tooltip;
   }

   public MutableComponent notWillingTooltip(VillagerInfo visitor) {
      return text(TOOLTIPS, "not_willing", visitor.getFirstName(), required).withColor(Colors.VALIDATION_ERROR);
   }

   public MutableComponent willingTooltip(VillagerInfo visitor) {
      return text(TOOLTIPS, "willing", visitor.getFirstName()).withColor(Colors.VALIDATION_SUCCESS);
   }
}
