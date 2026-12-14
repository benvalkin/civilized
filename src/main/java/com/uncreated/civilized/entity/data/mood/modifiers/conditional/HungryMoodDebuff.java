package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.VillagerHunger;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class HungryMoodDebuff extends ConditionalMoodModifier {

   private static final int STARVING_MOOD = -20;
   /** Starving gets worse over time. */
   private static final int STARVING_MOOD_STEP = -10;
   private static final int STARVING_STEP_TICKS = 6000; // a quarter of a day
   private static final int WORST_STARVING_MOOD = -80;

   public HungryMoodDebuff() {
      super("hungry");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      if (villager.getHunger().isStarving())
         return ActiveMoodModifier.of(
               key,
               starvingMood(villager.getHunger()),
               Component.translatable("villager.mood.modifier.hungry.starving"),
               Component.translatable("villager.mood.modifier.hungry.starving.description"));
      if (villager.getHunger().isVeryHungry())
         return ActiveMoodModifier.of(
               key,
               -12,
               Component.translatable("villager.mood.modifier.hungry.very_hungry"),
               Component.translatable("villager.mood.modifier.hungry.very_hungry.description"));
      if (villager.getHunger().isHungry())
         return ActiveMoodModifier.of(
               key,
               -6,
               Component.translatable("villager.mood.modifier.hungry.hungry"),
               Component.translatable("villager.mood.modifier.hungry.hungry.description"));

      return ActiveMoodModifier.none();
   }

   private int starvingMood(VillagerHunger hunger) {
      int steps = hunger.ticksSpentStarving() / STARVING_STEP_TICKS;
      return Math.max(STARVING_MOOD + steps * STARVING_MOOD_STEP, WORST_STARVING_MOOD);
   }
}
