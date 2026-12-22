package com.uncreated.civilized.client.events;

import com.uncreated.civilized.CivilizedMod;
import com.uncreated.civilized.item.BuildingDeedItem;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = CivilizedMod.CIVILIZED_MOD_ID)
public class BuildingDeedTooltipEvents {

   private static final int MAX_TOOLTIP_WIDTH = 200;

   @SubscribeEvent
   public static void onGatherTooltip(RenderTooltipEvent.GatherComponents event) {

      // Item tooltips normally only wrap at the edge of the screen, which would be too wide for long building
      // descriptions.
      if (event.getItemStack().getItem() instanceof BuildingDeedItem)
         event.setMaxWidth(MAX_TOOLTIP_WIDTH);
   }
}
