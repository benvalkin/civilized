package com.uncreated.civilized.entity.data.mood;

import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;

public abstract class ConditionalMoodModifier extends MoodModifier {

   public ConditionalMoodModifier(String key) {
      super(key);
   }

   public abstract Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime);
}
