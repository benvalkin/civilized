package com.uncreated.civilized.core.villagerinfo.skills.factory;

import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import net.minecraft.util.RandomSource;

public class HunterSkillFactory extends NewVillagerSkillFactory {
   public HunterSkillFactory(RandomSource random) {
      super(random);
   }

   @Override
   public int[] rollSkills() {
      int[] skills = allZero();

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(0, 3)) {
         skills[randomSkill.ordinal()] = -1;
      }

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(0, 3)) {
         skills[randomSkill.ordinal()] = randomXpUnskilled();
      }

      for (VillagerSkill randomSkill : pickNUniqueRandomSkills(0, 1)) {
         skills[randomSkill.ordinal()] = randomXpAmateur();
      }

      skills[VillagerSkill.SHOOTING.ordinal()] = randomChance(0.25f) ? randomXpHighlySkilled() : randomXpProfessional();
      skills[VillagerSkill.ANIMALS.ordinal()] = randomXpAmateur();

      return skills;
   }
}
