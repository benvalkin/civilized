package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import java.util.Optional;

import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.CreateMemoryParams;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;
import net.minecraft.network.chat.Component;

public class AteMealMemoryFactory extends MemoryMoodModifierFactory {

   private static final int FINE_MEAL_NUTRITION = 6;
   private static final int LAVISH_MEAL_NUTRITION = 10;

   public AteMealMemoryFactory() {
      super("ate_meal");
   }

   public Optional<ActiveMemoryMoodModifier> tryCreate(int nutrition, long currentDayTime) {
      if (nutrition >= LAVISH_MEAL_NUTRITION)
         return Optional.of(
               create(
                     new CreateMemoryParams(
                           12,
                           0.5f,
                           Component.translatable("villager.mood.modifier.ate_meal.lavish"),
                           Component.translatable("villager.mood.modifier.ate_meal.lavish.description")),
                     currentDayTime));

      if (nutrition >= FINE_MEAL_NUTRITION)
         return Optional.of(
               create(
                     new CreateMemoryParams(
                           5,
                           0.5f,
                           Component.translatable("villager.mood.modifier.ate_meal.fine"),
                           Component.translatable("villager.mood.modifier.ate_meal.fine.description")),
                     currentDayTime));

      return Optional.empty();
   }
}
