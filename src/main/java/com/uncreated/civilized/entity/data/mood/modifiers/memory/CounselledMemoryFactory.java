package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import com.uncreated.civilized.core.villagerinfo.skills.SkillEffects;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.CreateMemoryParams;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;

import net.minecraft.network.chat.Component;

public class CounselledMemoryFactory extends MemoryMoodModifierFactory {

   private static final int BASE_MOOD = 8;

   public CounselledMemoryFactory() {
      super("counselled");
   }

   public ActiveMemoryMoodModifier create(int priestSocialLevel, long currentDayTime) {
      return create(
            new CreateMemoryParams(
                  Math.round(BASE_MOOD * SkillEffects.getGeneralSocialSkillMultiplier(priestSocialLevel)),
                  3,
                  Component.translatable("villager.mood.modifier.counselled"),
                  Component.translatable("villager.mood.modifier.counselled.description")),
            currentDayTime);
   }
}
