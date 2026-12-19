package com.uncreated.civilized.core.villagerinfo.skills.factory;

import net.minecraft.util.RandomSource;

public class HighSkillFactory extends NewVillagerSkillFactory {
   public HighSkillFactory(RandomSource random) {
      super(random);
   }

   @Override
   public int[] rollSkills() {
      int[] skills = allIncapable();

      for (Integer randomSkill : pickNUniqueRandomSkills(1, 3)) {
         skills[randomSkill] = randomXpUnskilled();
      }

      for (Integer randomSkill : pickNUniqueRandomSkills(1, 4)) {
         if (randomChance(0.5f))
            skills[randomSkill] = randomXpAmateur();
         else
            skills[randomSkill] = randomXpProfessional();
      }

      skills[pickRandomSkill()] = randomXpHighlySkilled();

      if (randomChance(0.2f))
         skills[pickRandomSkill()] = randomXpHighlySkilled();

      return skills;
   }
}
