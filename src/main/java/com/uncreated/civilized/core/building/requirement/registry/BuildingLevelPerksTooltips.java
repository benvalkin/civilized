package com.uncreated.civilized.core.building.requirement.registry;

import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.SermonOrchestrator;
import com.uncreated.civilized.core.recruitment.SettlementAttractiveness;
import com.uncreated.civilized.entity.data.VillagerXpCollector;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.HomeLevelMoodBuff;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The perks each building level gives, as tooltip text. The values come from the same places that apply them, so the
 * tooltips stay correct when the perks are rebalanced.
 */
public class BuildingLevelPerksTooltips {

   /** Puts the perks under a heading, ready to be used as a single tooltip. */
   public static MutableComponent withHeading(Component heading, Component perks) {
      return heading.copy().append("\n\n").append(perks);
   }

   public static Component descriptionL2GenericHousePerks() {
      return familyHomePerks(2);
   }

   public static Component descriptionL3GenericHousePerks() {
      return familyHomePerks(3);
   }

   public static Component descriptionL2WorkerHousePerks() {
      return workerHousePerks(2);
   }

   public static Component descriptionL3WorkerHousePerks() {
      return workerHousePerks(3);
   }

   public static Component descriptionL1TownHallPerks() {
      return townHallPerks(1);
   }

   public static Component descriptionL2TownHallPerks() {
      return townHallPerks(2);
   }

   public static Component descriptionL3TownHallPerks() {
      return townHallPerks(3);
   }

   public static Component descriptionL1TavernPerks() {
      return tavernPerks(1);
   }

   public static Component descriptionL2TavernPerks() {
      return tavernPerks(2).append("\n\n").append(workerHousePerks(2));
   }

   public static Component descriptionL3TavernPerks() {
      return tavernPerks(3).append("\n\n").append(workerHousePerks(3));
   }

   public static Component descriptionL1ChurchPerks() {
      return churchPerks(1);
   }

   public static Component descriptionL2ChurchPerks() {
      return churchPerks(2).append("\n\n").append(workerHousePerks(2));
   }

   public static Component descriptionL3ChurchPerks() {
      return churchPerks(3).append("\n\n").append(workerHousePerks(3));
   }

   private static MutableComponent workerHousePerks(int level) {
      int xpPercent = Math.round((VillagerXpCollector.upgradeMultiplier(level) - 1) * 100);
      return lines(perk("work_xp", "+" + xpPercent + "%"), familyHomePerks(level));
   }

   private static MutableComponent familyHomePerks(int level) {
      return lines(perk("resident_mood", "+" + HomeLevelMoodBuff.moodForHomeLevel(level)));
   }

   private static MutableComponent townHallPerks(int level) {
      return lines(
            perk(
                  "attractiveness",
                  "+" + level * SettlementAttractiveness.PER_TOWN_HALL_LEVEL,
                  Colors.VALIDATION_PARTIAL_SUCCESS));
   }

   private static MutableComponent tavernPerks(int level) {
      return lines(
            perk("entertainment_mood", "+" + MoodModifiers.Memory.ENJOYED_TAVERN.moodFromTavernLevel(level)),
            perk("attractiveness", "+" + SettlementAttractiveness.TAVERN, Colors.VALIDATION_PARTIAL_SUCCESS));
   }

   private static MutableComponent churchPerks(int level) {
      return lines(
            perk("church_visit_mood", "+" + MoodModifiers.Memory.VISITED_CHURCH.moodFromChurchLevel(level)),
            perk("sermon_capacity", String.valueOf(SermonOrchestrator.maxCongregation(level))),
            perk("attractiveness", "+" + SettlementAttractiveness.CHURCH, Colors.VALIDATION_PARTIAL_SUCCESS));
   }

   /** Joins the components into one, each on its own line. */
   private static MutableComponent lines(Component... lines) {
      MutableComponent joined = Component.empty();
      for (int i = 0; i < lines.length; i++) {
         if (i > 0)
            joined.append("\n");
         joined.append(lines[i]);
      }
      return joined;
   }

   private static Component perk(String key, String value) {
      return perk(key, value, Colors.VALIDATION_SUCCESS);
   }

   private static Component perk(String key, String value, int color) {
      return Component.translatable("menu.building.level_perks." + key, Component.literal(value).withColor(color))
            .withColor(Colors.TEXT_LIGHT_MUTED);
   }
}
