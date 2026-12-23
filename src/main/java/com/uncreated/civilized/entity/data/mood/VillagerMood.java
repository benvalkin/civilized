package com.uncreated.civilized.entity.data.mood;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.IIntervalCheckMemory;
import com.uncreated.civilized.networking.packets.VillagerMoodModifiersUpdated;
import lombok.experimental.Accessors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.RegistryOps;

@Accessors(fluent = true)
public class VillagerMood {

   public static final int BASE_MOOD = -30;
   public static final int STARTING_MOOD = 0;
   public static final int MAX_MOOD = 60;
   public static final int MIN_MOOD = -40;

   private static final int TARGET_MOOD_UPDATE_INTERVAL_TICKS = 3 * 20;
   private static final int CURRENT_MOOD_UPDATE_INTERVAL_TICKS = 5 * 20;

   private final CivilizedVillager villager;

   private final Map<String, ActiveMoodModifier> activeConditionalModifiers;
   private final Map<String, ActiveMemoryMoodModifier> activeMemoryModifiers;

   private List<ActiveMoodModifier> lastSentModifiers = List.of();

   private static final String FIELD_CURRENT_MOOD = "current_mood";
   private static final String FIELD_MOOD_MEMORIES = "mood_memories";
   private static final String FIELD_MEMORY_KEY = "key";
   private static final String FIELD_MEMORY_START_DAY_TIME = "start_day_time";
   private static final String FIELD_MEMORY_VALUE = "value";
   private static final String FIELD_MEMORY_HEADLINE = "headline";
   private static final String FIELD_MEMORY_DESCRIPTION = "description";

   public VillagerMood(CivilizedVillager villager) {
      this.villager = villager;
      activeConditionalModifiers = new HashMap<>();
      activeMemoryModifiers = new HashMap<>();
   }

   public int currentMood() {
      return villager.getEntityData().get(CivilizedVillager.CURRENT_MOOD);
   }

   public MoodLevel currentMoodLevel() {
      return MoodLevel.fromMoodValue(currentMood());
   }

   public int targetMood() {
      return villager.getEntityData().get(CivilizedVillager.TARGET_MOOD);
   }

   /** Settlement members this unhappy go on strike until their mood improves. */
   public boolean isUnhappyEnoughToStrike() {
      return currentMoodLevel() == MoodLevel.UNHAPPY;
   }

   public List<ActiveMoodModifier> allActiveModifiers() {
      List<ActiveMoodModifier> modifiers = new ArrayList<>(activeConditionalModifiers.values());
      modifiers.addAll(activeMemoryModifiers.values());
      return modifiers;
   }

   /**
    * Adds a new memory for this villager. If the villager already has an active memory with the same key, the old one
    * will be overwritten with a new instance and fresh timer.
    */
   public void addMemory(MemoryMoodModifierFactory memory) {
      addMemory(memory, 1);
   }

   public void addMemory(MemoryMoodModifierFactory memory, float multiplier) {
      int value = Math.round(memory.value() * multiplier);
      activeMemoryModifiers.put(memory.key(), memory.create(villager.level().getDayTime(), value));
   }

   public void addMemory(ActiveMemoryMoodModifier prebuiltActiveMemory) {
      activeMemoryModifiers.put(prebuiltActiveMemory.key(), prebuiltActiveMemory);
   }

   public void removeMemory(MemoryMoodModifierFactory memory) {
      activeMemoryModifiers.remove(memory.key());
   }

   public boolean hasMemory(MemoryMoodModifierFactory memory) {
      return activeMemoryModifiers.containsKey(memory.key());
   }

   public void save(CompoundTag tag) {
      tag.putInt(FIELD_CURRENT_MOOD, currentMood());

      RegistryOps<Tag> ops = villager.registryAccess().createSerializationContext(NbtOps.INSTANCE);
      ListTag memoriesTag = new ListTag();
      for (ActiveMemoryMoodModifier activeMemory : activeMemoryModifiers.values()) {
         CompoundTag memoryTag = new CompoundTag();
         memoryTag.putString(FIELD_MEMORY_KEY, activeMemory.key());
         memoryTag.putLong(FIELD_MEMORY_START_DAY_TIME, activeMemory.startDayTime());
         memoryTag.putInt(FIELD_MEMORY_VALUE, activeMemory.value());
         // headline and description may have been overridden, so we need to save them
         ComponentSerialization.CODEC.encodeStart(ops, activeMemory.headline())
               .ifSuccess(headline -> memoryTag.put(FIELD_MEMORY_HEADLINE, headline));
         ComponentSerialization.CODEC.encodeStart(ops, activeMemory.description())
               .ifSuccess(description -> memoryTag.put(FIELD_MEMORY_DESCRIPTION, description));
         memoriesTag.add(memoryTag);
      }
      tag.put(FIELD_MOOD_MEMORIES, memoriesTag);
   }

   public void load(CompoundTag tag) {
      if (!tag.contains(FIELD_CURRENT_MOOD))
         return;

      villager.getEntityData().set(CivilizedVillager.CURRENT_MOOD, tag.getInt(FIELD_CURRENT_MOOD));

      activeMemoryModifiers.clear();

      RegistryOps<Tag> ops = villager.registryAccess().createSerializationContext(NbtOps.INSTANCE);

      for (Tag element : tag.getList(FIELD_MOOD_MEMORIES, Tag.TAG_COMPOUND)) {
         CompoundTag memoryTag = (CompoundTag) element;
         String key = memoryTag.getString(FIELD_MEMORY_KEY);

         MemoryMoodModifierFactory memory =
               MoodModifiers.Memory.REGISTRY.getValue(MoodModifiers.createResourceKey(key));
         if (memory == null)
            continue; // this type of memory no longer exists

         int value;
         if (memoryTag.contains(FIELD_MEMORY_VALUE))
            // value may be a custom one which would have been saved to NBT
            value = memoryTag.getInt(FIELD_MEMORY_VALUE);
         else
            // otherwise, just default factory value
            value = memory.value();

         long startDayTime = memoryTag.getLong(FIELD_MEMORY_START_DAY_TIME);

         Optional<Component> headline = loadComponent(ops, memoryTag, FIELD_MEMORY_HEADLINE);
         Optional<Component> description = loadComponent(ops, memoryTag, FIELD_MEMORY_DESCRIPTION);
         if (headline.isPresent() && description.isPresent())
            activeMemoryModifiers.put(key, memory.create(startDayTime, value, headline.get(), description.get()));
         else
            // memories saved without saved headlines and descriptions are loaded with factory defaults
            activeMemoryModifiers.put(key, memory.create(startDayTime, value));
      }
   }

   private static Optional<Component> loadComponent(RegistryOps<Tag> ops, CompoundTag tag, String field) {
      if (!tag.contains(field))
         return Optional.empty();
      return ComponentSerialization.CODEC.parse(ops, tag.get(field)).result();
   }

   public void serverTickMood(long gameTime, long dayTime) {

      int currentMood = currentMood();
      int targetMood = targetMood();

      int oldCurrentMood = currentMood;
      int oldTargetMood = targetMood;

      // prevents villagers mood all updating on the same tick
      long staggeredTime = gameTime + villager.getId();

      if (staggeredTime % TARGET_MOOD_UPDATE_INTERVAL_TICKS == 0) {

         targetMood = recalculateTargetMood(dayTime);
         replicateModifierChanges();

         if (targetMood != oldTargetMood)
            villager.getEntityData().set(CivilizedVillager.TARGET_MOOD, targetMood);
      }

      if (staggeredTime % CURRENT_MOOD_UPDATE_INTERVAL_TICKS == 0) {

         if (villager.isSleeping())
            return; // mood does not change while sleeping

         if (targetMood > currentMood)
            currentMood++;
         else if (targetMood < currentMood)
            currentMood--;
         currentMood = Math.clamp(currentMood, MIN_MOOD, MAX_MOOD);

         if (currentMood != oldCurrentMood)
            villager.getEntityData().set(CivilizedVillager.CURRENT_MOOD, currentMood);
      }
   }

   private void replicateModifierChanges() {
      List<ActiveMoodModifier> modifiers = allActiveModifiers();
      if (modifiers.equals(lastSentModifiers))
         return;

      lastSentModifiers = modifiers;
      villager.sendPacketToInteractingPlayers(new VillagerMoodModifiersUpdated(villager.getId(), modifiers));
   }

   private int recalculateTargetMood(long currentDayTime) {

      tryStartIntervalCheckMemories(currentDayTime);
      int aggregateMoodFromConditions = tickActiveConditions(currentDayTime);
      int aggregateMoodFromMemories = tickActiveMemories(currentDayTime);

      return Math.clamp(BASE_MOOD + aggregateMoodFromConditions + aggregateMoodFromMemories, MIN_MOOD, MAX_MOOD);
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

   private void tryStartIntervalCheckMemories(long currentDayTime) {
      for (IIntervalCheckMemory intervalCheckMemory : MoodModifiers.Memory.INTERVAL_CHECK_MEMORIES) {
         Optional<ActiveMemoryMoodModifier> activeModifier = intervalCheckMemory.tryStart(villager, currentDayTime);
         if (activeModifier.isPresent())
            addMemory(activeModifier.get());
      }
   }

   private int tickActiveMemories(long currentDayTime) {
      Set<String> expiredMemories = new HashSet<>();
      for (ActiveMemoryMoodModifier activeMemory : activeMemoryModifiers.values()) {

         long ticksToExpire = (long) (activeMemory.daysToExpire() * 24000L);
         // if start is in the future, it means the clock was set back, which we need to account for as usual
         boolean startsInFuture = activeMemory.startDayTime() > currentDayTime;

         if (startsInFuture || currentDayTime > activeMemory.startDayTime() + ticksToExpire)
            expiredMemories.add(activeMemory.key());
      }

      for (String expiredMemory : expiredMemories) {
         activeMemoryModifiers.remove(expiredMemory);
      }

      return activeMemoryModifiers.values().stream().mapToInt(ActiveMoodModifier::value).sum();
   }
}
