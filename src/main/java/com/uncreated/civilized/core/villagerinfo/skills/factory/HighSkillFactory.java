package com.uncreated.civilized.core.villagerinfo.skills.factory;

import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import net.minecraft.util.RandomSource;

public class HighSkillFactory extends NewVillagerSkillFactory {
   public HighSkillFactory(RandomSource random) {
      super(random);
   }

   @Override
   public int[] rollSkills() {
      int[] skills = allZero();

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(0, 3)) {
         skills[randomSkill.ordinal()] = -1;
      }

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(1, 3)) {
         skills[randomSkill.ordinal()] = randomXpUnskilled();
      }

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(1, 4)) {
         if (randomChance(0.5f))
            skills[randomSkill.ordinal()] = randomXpAmateur();
         else
            skills[randomSkill.ordinal()] = randomXpProfessional();
      }

      skills[pickRandomSkill().ordinal()] = randomXpHighlySkilled();

      if (randomChance(0.2f))
         skills[pickRandomSkill().ordinal()] = randomXpHighlySkilled();

      return skills;
   }
}
