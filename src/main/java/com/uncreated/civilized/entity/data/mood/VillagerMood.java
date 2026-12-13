package com.uncreated.civilized.entity.data.mood;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.uncreated.civilized.entity.CivilizedVillager;
import lombok.experimental.Accessors;
import net.minecraft.nbt.CompoundTag;

@Accessors(fluent = true)
public class VillagerMood {

   private static final int TARGET_MOOD_UPDATE_INTERVAL_TICKS = 3 * 20;
   private static final int CURRENT_MOOD_UPDATE_INTERVAL_TICKS = 3 * 20;

   private final CivilizedVillager villager;
   private int targetMood;
   private int currentMood;

   private final Map<String, ActiveMoodModifier> activeConditionalModifiers;
   private final Map<String, ActiveMemoryMoodModifier> activeMemoryModifiers;

   private static final String FIELD_CURRENT_MOOD = "current_mood";

   public VillagerMood(CivilizedVillager villager) {
      this.villager = villager;
      targetMood = 50;
      currentMood = 50;
      activeConditionalModifiers = new HashMap<>();
      activeMemoryModifiers = new HashMap<>();
   }

   public void save(CompoundTag tag) {
      tag.putInt(FIELD_CURRENT_MOOD, currentMood);
   }

   public void load(CompoundTag tag) {
      if (!tag.contains(FIELD_CURRENT_MOOD))
         return;

      villager.getEntityData().set(CivilizedVillager.CURRENT_MOOD, tag.getInt(FIELD_CURRENT_MOOD));
   }

   public void serverTickMood(long gameTime, long dateTime) {

      int currentMood = villager.getEntityData().get(CivilizedVillager.CURRENT_MOOD);
      int targetMood = villager.getEntityData().get(CivilizedVillager.TARGET_MOOD);

      int oldCurrentMood = currentMood;
      int oldTargetMood = targetMood;

      // prevents villagers mood all updating on the same tick
      long staggeredTime = gameTime + villager.getId();

      if (staggeredTime % TARGET_MOOD_UPDATE_INTERVAL_TICKS == 0) {

         targetMood = recalculateTargetMood(dateTime);

         if (targetMood != oldTargetMood)
            villager.getEntityData().set(CivilizedVillager.TARGET_MOOD, targetMood);
      }

      if (staggeredTime % CURRENT_MOOD_UPDATE_INTERVAL_TICKS == 0) {
         if (targetMood > currentMood)
            currentMood++;
         else if (targetMood < currentMood)
            currentMood--;
         currentMood = Math.clamp(currentMood, 0, 100);

         if (currentMood != oldCurrentMood)
            villager.getEntityData().set(CivilizedVillager.CURRENT_MOOD, currentMood);
      }
   }

   private int recalculateTargetMood(long currentDayTime) {

      tickActiveMemories(currentDayTime);

      int aggregateMoodFromConditions = tickActiveConditions(currentDayTime);
      int aggregateMoodFromMemories = tickActiveMemories(currentDayTime);

      return aggregateMoodFromConditions + aggregateMoodFromMemories;
   }

   private int tickActiveConditions(long currentDayTime) {

      for (ConditionalMoodModifier conditionalModifier : MoodModifiers.Conditional.REGISTRY) {
         String key = conditionalModifier.key();
         Optional<ActiveMoodModifier> activeModifier = conditionalModifier.checkActive(villager, currentDayTime);
         if (activeModifier.isPresent())
            activeConditionalModifiers.put(conditionalModifier.key(), activeModifier.get());
         else
            activeConditionalModifiers.remove(key);
      }

      return activeConditionalModifiers.values().stream().mapToInt(ActiveMoodModifier::value).sum();
   }

   private int tickActiveMemories(long currentDayTime) {
      Set<String> expiredMemories = new HashSet<>();
      for (ActiveMemoryMoodModifier activeMemory : activeMemoryModifiers.values()) {

         long ticksToExpire = (long) (activeMemory.daysToExpire() * 24000L);
         if (currentDayTime > activeMemory.startDayTime() + ticksToExpire)
            expiredMemories.add(activeMemory.key());
      }

      for (String expiredMemory : expiredMemories) {
         activeMemoryModifiers.remove(expiredMemory);
      }

      return activeMemoryModifiers.values().stream().mapToInt(ActiveMoodModifier::value).sum();
   }
}
