package com.uncreated.civilized.core.villagerinfo.skills.factory;

import net.minecraft.util.RandomSource;

public class MediumSkillFactory extends NewVillagerSkillFactory {
   public MediumSkillFactory(RandomSource random) {
      super(random);
   }

   @Override
   public int[] rollSkills() {
      int[] skills = allIncapable();

      for (Integer randomSkill : pickNUniqueRandomSkills(1, 4)) {
         skills[randomSkill] = randomXpUnskilled();
      }

      for (Integer randomSkill : pickNUniqueRandomSkills(1, 3)) {
         skills[randomSkill] = randomXpAmateur();
      }

      for (Integer randomSkill : pickNUniqueRandomSkills(1, 2)) {
         skills[randomSkill] = randomXpProfessional();
      }

      if (randomChance(0.15f))
         skills[pickRandomSkill()] = randomXpHighlySkilled();

      return skills;
   }
}
