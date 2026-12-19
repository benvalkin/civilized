package com.uncreated.civilized.core.villagerinfo.skills.factory;

import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import net.minecraft.util.RandomSource;

public class MediumSkillFactory extends NewVillagerSkillFactory {
   public MediumSkillFactory(RandomSource random) {
      super(random);
   }

   @Override
   public int[] rollSkills() {
      int[] skills = allZero();

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(0, 3)) {
         skills[randomSkill.ordinal()] = -1;
      }

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(1, 4)) {
         skills[randomSkill.ordinal()] = randomXpUnskilled();
      }

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(1, 3)) {
         skills[randomSkill.ordinal()] = randomXpAmateur();
      }

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(1, 2)) {
         skills[randomSkill.ordinal()] = randomXpProfessional();
      }

      if (randomChance(0.15f))
         skills[pickRandomSkill().ordinal()] = randomXpHighlySkilled();

      return skills;
   }
}
