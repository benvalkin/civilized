package com.uncreated.civilized.core.villagerinfo.skills.factory;

import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import net.minecraft.util.RandomSource;

public class LowSkillFactory extends NewVillagerSkillFactory {
   public LowSkillFactory(RandomSource random) {
      super(random);
   }

   @Override
   public int[] rollSkills() {
      int[] skills = allZero();

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(0, 3)) {
         skills[randomSkill.ordinal()] = -1;
      }

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(1, 5)) {
         skills[randomSkill.ordinal()] = randomXpUnskilled();
      }

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(0, 2)) {
         skills[randomSkill.ordinal()] = randomXpAmateur();
      }

      if (randomChance(0.25f))
         skills[pickRandomSkill().ordinal()] = randomXpProfessional();

      return skills;
   }
}
