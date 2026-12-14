package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerNpcRoles;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class HomelessMoodDebuff extends ConditionalMoodModifier {
   public HomelessMoodDebuff() {
      super("homeless");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      if (villager.getInfo().getNpcRole().is(VillagerNpcRoles.CITIZEN) && !hasReasonableHome(villager.getInfo()))
         return ActiveMoodModifier.of(
               key,
               -10,
               Component.translatable("villager.mood.modifier.homeless"),
               Component.translatable("villager.mood.modifier.homeless.description"));

      return ActiveMoodModifier.none();
   }

   private boolean hasReasonableHome(VillagerInfo villager) {
      Optional<Building> home = ServerBuildingsStore.INSTANCE.find(villager.getHomeBuildingId());
      return home.isPresent()
            && (home.get().getBuildingType().isWorkerResidence() || home.get().getBuildingType().isFamilyResidence());
   }
}
