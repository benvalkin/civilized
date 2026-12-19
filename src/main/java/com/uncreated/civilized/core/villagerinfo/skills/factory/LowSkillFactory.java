package com.uncreated.civilized.core.villagerinfo.skills.factory;

import net.minecraft.util.RandomSource;

public class LowSkillFactory extends NewVillagerSkillFactory {
   public LowSkillFactory(RandomSource random) {
      super(random);
   }

   @Override
   public int[] rollSkills() {
      int[] skills = allIncapable();

      for (Integer randomSkill : pickNUniqueRandomSkills(1, 5)) {
         skills[randomSkill] = randomXpUnskilled();
      }

      for (Integer randomSkill : pickNUniqueRandomSkills(0, 2)) {
         skills[randomSkill] = randomXpAmateur();
      }

      if (randomChance(0.25f))
         skills[pickRandomSkill()] = randomXpProfessional();

      return skills;
   }
}
