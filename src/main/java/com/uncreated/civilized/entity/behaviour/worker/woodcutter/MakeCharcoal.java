package com.uncreated.civilized.entity.behaviour.worker.woodcutter;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.worker.artisan.furnace.SmeltItems;

public class MakeCharcoal extends SmeltItems {

   @Override
   protected void notifyMissingIngredients(CivilizedVillager villager) {
      // woodcutters cut their own logs, so having none left just means that they still need to cut some
   }
}
