package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.network.chat.Component;

public class ExpectationsMoodBuff extends ConditionalMoodModifier {
   public ExpectationsMoodBuff() {
      super("expectations");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      return switch (villager.getInfo().getSocialClass()) {
      case 1 -> ActiveMoodModifier.of(
            key,
            30,
            Component.translatable("villager.mood.modifier.expectations.modest"),
            Component.translatable("villager.mood.modifier.expectations.modest.description"),
            Colors.TEXT_DARK_MUTED);
      case 2 -> ActiveMoodModifier.of(
            key,
            15,
            Component.translatable("villager.mood.modifier.expectations.refined"),
            Component.translatable("villager.mood.modifier.expectations.refined.description"),
            Colors.TEXT_DARK_MUTED);
      default -> ActiveMoodModifier.of(
            key,
            0,
            Component.translatable("villager.mood.modifier.expectations.high"),
            Component.translatable("villager.mood.modifier.expectations.high.description"),
            Colors.TEXT_DARK_MUTED);
      };
   }
}
