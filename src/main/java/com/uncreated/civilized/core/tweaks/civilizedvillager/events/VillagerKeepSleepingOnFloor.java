package com.uncreated.civilized.core.tweaks.civilizedvillager.events;

import com.uncreated.civilized.entity.CivilizedVillager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;

@EventBusSubscriber
public class VillagerKeepSleepingOnFloor {
   @SubscribeEvent
   public static void civilizedVillagerKeepSleepingOnFloor(CanContinueSleepingEvent event) {
      // villagers without a free bed sleep on the floor, which vanilla would otherwise wake them up from straight away
      if (event.getEntity() instanceof CivilizedVillager villager && villager.isSleepingOnFloor())
         event.setContinueSleeping(true);

      // removing this check will cause villagers to repeatedly wake and go back to sleep every 0.5-1 second
   }
}
