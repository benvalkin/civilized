package com.uncreated.civilized.core.villagerinfo.skills.factory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkills;
import net.minecraft.util.RandomSource;

public abstract class NewVillagerSkillFactory {

   private final RandomSource random;

   public abstract int[] rollSkills();

   public NewVillagerSkillFactory(RandomSource random) {
      this.random = random;
   }

   protected static int[] allZero() {
      return new int[VillagerSkill.values().length];
   }
   protected static int[] allIncapable() {
      int[] skills = new int[VillagerSkill.values().length];
      Arrays.fill(skills, -1);
      return skills;
   }

   protected int randomXpWithinLevel(int level) {
      int requiredXpForSpecifiedLevel = VillagerSkills.requiredTotalXpForLevel(level);
      int additionalXp = VillagerSkills.requiredTotalXpForLevel(level + 1) - requiredXpForSpecifiedLevel;
      return requiredXpForSpecifiedLevel + random.nextInt(additionalXp);
   }

   protected int randomXpBetweenTwoLevels(int minLevelInclusive, int maxLevelInclusive) {
      int level = random.nextInt(minLevelInclusive, maxLevelInclusive + 1);
      return randomXpWithinLevel(level);
   }

   protected int randomXpUnskilled() {
      return randomXpBetweenTwoLevels(0, 2);
   }

   protected int randomXpAmateur() {
      return randomXpBetweenTwoLevels(2, 4);
   }

   protected int randomXpProfessional() {
      return randomXpBetweenTwoLevels(4, 6);
   }

   protected int randomXpHighlySkilled() {
      return randomXpBetweenTwoLevels(5, 8);
   }

   protected List<Integer> pickNUniqueRandomSkills(int numberOfSkills) {

      if (numberOfSkills > VillagerSkill.values().length)
         throw new IllegalArgumentException(
               "Number of random skills (%s) was greater than the total number of registered skills (%s)"
                     .formatted(numberOfSkills, VillagerSkill.values().length));

      List<Integer> skillIndices = new ArrayList<>();
      for (int i = 1; i <= VillagerSkill.values().length; i++) {
         skillIndices.add(i);
      }

      Collections.shuffle(skillIndices);
      return skillIndices.subList(0, numberOfSkills);
   }

   protected List<Integer> pickNUniqueRandomSkills(int minNumberOfSkills, int maxNumberOfSkills) {
      int numberOfSkills = random.nextInt(minNumberOfSkills, maxNumberOfSkills + 1);
      if (numberOfSkills == 0)
         return List.of();

      return pickNUniqueRandomSkills(numberOfSkills);
   }

   protected Integer pickRandomSkill() {
      return pickNUniqueRandomSkills(1).getFirst();
   }

   protected boolean randomChance(float chance) {
      return random.nextFloat() < chance;
   }
}
