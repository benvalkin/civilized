package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import com.uncreated.civilized.core.villagerinfo.skills.SkillEffects;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.CreateMemoryParams;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;

import net.minecraft.network.chat.Component;

public class AttendedSermonMemoryFactory extends MemoryMoodModifierFactory {

   private static final int BASE_MOOD = 5;

   public AttendedSermonMemoryFactory() {
      super("attended_sermon");
   }

   public ActiveMemoryMoodModifier create(int priestSocialLevel, long currentDayTime) {
      return create(
            new CreateMemoryParams(
                  Math.round(BASE_MOOD * SkillEffects.getGeneralSocialSkillMultiplier(priestSocialLevel)),
                  2.5f,
                  Component.translatable("villager.mood.modifier.attended_sermon"),
                  Component.translatable("villager.mood.modifier.attended_sermon.description")),
            currentDayTime);
   }
}
