package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class PartnerMoodBuff extends ConditionalMoodModifier {

   private static final int DATING_MOOD = 15;
   private static final int MARRIED_MOOD = 25;

   public PartnerMoodBuff() {
      super("partner");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      Optional<VillagerInfo> partner = ServerVillagerStore.INSTANCE.find(villager.getInfo().getPartnerId());
      if (partner.isEmpty())
         return ActiveMoodModifier.none();

      // all partners think equally highly of each other for now
      if (villager.getInfo().isMarried())
         return ActiveMoodModifier.of(
               key,
               MARRIED_MOOD,
               Component.translatable("villager.mood.modifier.partner.married", partner.get().getFirstName()),
               Component.translatable("villager.mood.modifier.partner.married.description"));

      return ActiveMoodModifier.of(
            key,
            DATING_MOOD,
            Component.translatable("villager.mood.modifier.partner"),
            Component.translatable("villager.mood.modifier.partner.description"));
   }
}
