package com.uncreated.civilized.core.villagerinfo.skills.factory;

import net.minecraft.util.RandomSource;

public class ZeroSkillsFactory extends NewVillagerSkillFactory {
   public ZeroSkillsFactory(RandomSource random) {
      super(random);
   }

   @Override
   public int[] rollSkills() {
      return allZero();
   }
}
