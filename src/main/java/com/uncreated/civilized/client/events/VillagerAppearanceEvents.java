package com.uncreated.civilized.client.events;

import java.util.List;

import com.uncreated.civilized.CivilizedMod;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.events.model.VillagerInfoUpdatedEvent;
import com.uncreated.civilized.entity.CivilizedVillager;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Villager's clothing needs to be updated whenever their occupation, NPC role or social class changes (other fields are
 * not necessary, but we do it anyway as there is no good way to filter this event)
 */
@EventBusSubscriber(value = Dist.CLIENT, modid = CivilizedMod.CIVILIZED_MOD_ID)
public class VillagerAppearanceEvents {

   @SubscribeEvent
   public static void onVillagerInfoUpdated(VillagerInfoUpdatedEvent event) {
      if (!event.isClientside())
         return;

      for (CivilizedVillager villager : ClientVillagerStore.INSTANCE.findLoaded(List.of(event.getVillagerInfo())))
         villager.updateClothing();
   }
}
