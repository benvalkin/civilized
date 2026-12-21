package com.uncreated.civilized.core.tweaks.civilizedvillager.events;

import com.uncreated.civilized.entity.CivilizedVillager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;

@EventBusSubscriber
public class StopTreesGrowingAroundVillagers {
   /** How far out from the sapling the safety area extends, roughly covering the widest leaves span of most vanilla trees. */
   private static final int TREE_GROWTH_SAFETY_RADIUS = 4;
   private static final int TREE_GROWTH_SAFETY_HEIGHT = 8;

   @SubscribeEvent
   public static void stopTreesGrowingAroundVillagers(BlockGrowFeatureEvent event) {
      // a tree growing right next to a villager can trap them in its leaves. This is typically a problem for
      // woodcutters strolling around groves.
      // A simple fix for this is to cancel the sapling grow event if a villager is too close. The sapling simply tries
      // again on a later random tick, once the villager has moved away.
      BlockPos pos = event.getPos();
      AABB treeSafetyArea =
            new AABB(pos).inflate(TREE_GROWTH_SAFETY_RADIUS, 0, TREE_GROWTH_SAFETY_RADIUS).expandTowards(0, TREE_GROWTH_SAFETY_HEIGHT, 0);

      if (!event.getLevel().getEntitiesOfClass(CivilizedVillager.class, treeSafetyArea).isEmpty())
         event.setCanceled(true);
   }
}
