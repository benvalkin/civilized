package com.uncreated.civilized.core.villagerinfo.skills.factory;

import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import net.minecraft.util.RandomSource;

public class ProfessionalSoldierSkillFactory extends NewVillagerSkillFactory {
   public ProfessionalSoldierSkillFactory(RandomSource random) {
      super(random);
   }

   @Override
   public int[] rollSkills() {
      int[] skills = allIncapable();

      for (Integer randomSkill : pickNUniqueRandomSkills(0, 3)) {
         skills[randomSkill] = randomXpUnskilled();
      }

      for (Integer randomSkill : pickNUniqueRandomSkills(0, 1)) {
         skills[randomSkill] = randomXpAmateur();
      }

      skills[VillagerSkill.SHOOTING.ordinal()] = randomXpAmateur();
      skills[VillagerSkill.MELEE.ordinal()] = randomXpAmateur();

      if (randomChance(0.5f))
         skills[VillagerSkill.SHOOTING.ordinal()] = randomXpProfessional();
      else
         skills[VillagerSkill.MELEE.ordinal()] = randomXpProfessional();

      if (randomChance(0.33f)) {
         if (randomChance(0.5f))
            skills[VillagerSkill.SHOOTING.ordinal()] = randomXpHighlySkilled();
         else
            skills[VillagerSkill.MELEE.ordinal()] = randomXpHighlySkilled();
      }

      return skills;
   }
}
