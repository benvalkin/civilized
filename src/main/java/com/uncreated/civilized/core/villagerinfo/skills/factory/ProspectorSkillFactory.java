package com.uncreated.civilized.core.villagerinfo.skills.factory;

import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import net.minecraft.util.RandomSource;

public class ProspectorSkillFactory extends NewVillagerSkillFactory {
   public ProspectorSkillFactory(RandomSource random) {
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

      skills[VillagerSkill.MINING.ordinal()] = randomChance(0.25f) ? randomXpHighlySkilled() : randomXpProfessional();
      skills[VillagerSkill.SMITHING.ordinal()] = randomXpAmateur();

      return skills;
   }
}
