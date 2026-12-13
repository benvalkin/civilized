package com.uncreated.civilized.core.recruitment;

import static com.uncreated.civilized.core.dialogue.DialogueLines.text;

import java.util.List;
import java.util.UUID;

import com.uncreated.civilized.core.building.BuildingStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerStore;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public record Impression(List<AttractivenessSource> attractiveness, int hospitality, int required) {

   private static final String TOOLTIPS = "recruitment/tooltips";

   public static Impression compute(
         VillagerInfo visitor,
         VisitorHospitality hospitality,
         UUID settlementId,
         BuildingStore buildingStore,
         VillagerStore villagerStore) {
      return new Impression(
            SettlementAttractiveness.compute(settlementId, buildingStore, villagerStore),
            hospitality.getWholePoints(),
            impressionRequired(visitor));
   }

   private static int impressionRequired(VillagerInfo visitor) {
      ImpressionRequirement impressionRequirement = visitor.getNpcRole().recruitTier();
      if (impressionRequirement == ImpressionRequirement.NOT_RECRUITABLE
            || impressionRequirement == ImpressionRequirement.LOW)
         // temperament multiplier doesn't work on not recruitable due to int overflow, and LOW is best left constant to
         // avoid accidentally making it impossible to acquire starter villagers
         return impressionRequirement.impressionRequired();

      float temperamentMultiplier = visitor.perLifetimeRandom(5).nextInt(80, 120) / 100f;
      // multiplied and rounded to nearest 5
      return (int) Math.round(impressionRequirement.impressionRequired() * temperamentMultiplier / 5.0) * 5;
   }

   public int total() {
      return SettlementAttractiveness.total(attractiveness) + hospitality;
   }

   public boolean isWillingToJoin() {
      return total() >= required;
   }

      public MutableComponent breakdown() {
      MutableComponent tooltip = text(TOOLTIPS, "impression", total());
      for (AttractivenessSource source : attractiveness)
         tooltip.append("\n")
               .append(text(TOOLTIPS, "source", source.name(), source.value()).withColor(Colors.TEXT_LIGHT_MUTED));

      if (hospitality > 0)
         tooltip.append("\n").append(text(TOOLTIPS, "hospitality", hospitality).withColor(Colors.FAMILY));
      return tooltip;
   }

   public MutableComponent notWillingTooltip(VillagerInfo visitor) {
      return text(TOOLTIPS, "not_willing", visitor.getFirstName(), required).withColor(Colors.VALIDATION_ERROR)
            .append("\n")
            .append(
                  text(
                        TOOLTIPS,
                        "impression_needed",
                        Component.literal(String.valueOf(required)).withStyle(ChatFormatting.WHITE))
                        .withColor(Colors.TEXT_LIGHT_MUTED));
   }

   public MutableComponent willingTooltip(VillagerInfo visitor) {
      return text(TOOLTIPS, "willing", visitor.getFirstName()).withColor(Colors.VALIDATION_SUCCESS);
   }
}
