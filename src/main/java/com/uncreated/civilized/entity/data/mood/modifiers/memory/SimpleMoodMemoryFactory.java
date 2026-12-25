package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.CreateMemoryParams;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;

/**
 * For memories that have the same mood value, headline and description every time.
 */
public class SimpleMoodMemoryFactory extends MemoryMoodModifierFactory {

   private final CreateMemoryParams params;

   public SimpleMoodMemoryFactory(String key, CreateMemoryParams params) {
      super(key);
      this.params = params;
   }

   public ActiveMemoryMoodModifier create(long currentDayTime) {
      return create(params, currentDayTime);
   }
}
