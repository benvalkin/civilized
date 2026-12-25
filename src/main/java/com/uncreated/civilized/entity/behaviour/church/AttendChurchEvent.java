package com.uncreated.civilized.entity.behaviour.church;

import java.util.Optional;

import com.uncreated.civilized.core.building.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.church.ChurchEventType;
import com.uncreated.civilized.core.building.entity.behaviour.ChurchBehaviour;
import com.uncreated.civilized.entity.CitizenBehaviour;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.BehaviourState;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.StatefulBehaviour;
import com.uncreated.civilized.entity.equipment.VillagerEquipment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Villager goes to a specific spot in the church, and stays there facing someone until the event is over. */
public abstract class AttendChurchEvent extends StatefulBehaviour {

   private static final int CLOSE_ENOUGH_DISTANCE = 1;
   private static final double MAX_DISTANCE_FROM_SPOT = 0.35;
   /** How often villagers check to decide what they should be facing. **/
   public static final int FACING_UPDATE_INTERVAL_TICKS = 1000;

   private final ChurchEventType eventType;
   private final float speedModifier;

   private ChurchBehaviour church;
   private BlockPos spot;
   private MediumDistanceTravelTask travelHelper;
   private int randomTickSpread;

   protected AttendChurchEvent(BehaviourState state, ChurchEventType eventType, float speedModifier) {
      // longer than any event, which is what really ends this behaviour
      super(state, 5 * 60 * 20, 0);
      this.eventType = eventType;
      this.speedModifier = speedModifier;
   }

   protected abstract boolean hasRole(CivilizedVillager villager, ActiveChurchEvent event);

   /** Decides who this villager should face while standing at its spot inside the church. */
   protected abstract Optional<CivilizedVillager> chooseWhoToFace(
         CivilizedVillager villager,
         ChurchBehaviour church,
         ActiveChurchEvent event,
         long gameTime);

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      Optional<ChurchBehaviour> attended =
            CitizenBehaviour.tryGet(villager).flatMap(CitizenBehaviour::findAttendedChurch);
      if (attended.isEmpty())
         return false;

      ActiveChurchEvent event = attended.get().getActiveEvent();
      if (event.getType() != eventType || !hasRole(villager, event))
         return false;

      Optional<BlockPos> foundSpot = attended.get().findSpotFor(villager);
      if (foundSpot.isEmpty())
         return false;

      church = attended.get();
      spot = foundSpot.get();
      return true;
   }

   @Override
   protected boolean canStillUse(ServerLevel level, CivilizedVillager villager, long gameTime) {
      ActiveChurchEvent event = church.getActiveEvent();
      return event != null && event.getType() == eventType && hasRole(villager, event);
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      villager.getEquipment().unequip(VillagerEquipment.COMBAT_SLOTS);
      travelHelper =
            new MediumDistanceTravelTask(
                  villager,
                  spot,
                  AttendChurchEvent::isCloseEnough,
                  speedModifier,
                  CLOSE_ENOUGH_DISTANCE,
                  300,
                  1500);
      randomTickSpread = villager.getRandom().nextInt(1, FACING_UPDATE_INTERVAL_TICKS);
   }

   private static boolean isCloseEnough(CivilizedVillager villager, GlobalPos spot, int closeEnoughDistance) {
      BlockPos pos = villager.blockPosition();
      int horizontalDistance = Math.abs(pos.getX() - spot.pos().getX()) + Math.abs(pos.getZ() - spot.pos().getZ());
      // a villager standing on a slab counts as being one block lower than its spot
      return horizontalDistance <= closeEnoughDistance && Math.abs(pos.getY() - spot.pos().getY()) <= 1;
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {
      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(gameTime);
         return;
      }

      stayOnSpot(villager);

      if ((gameTime + randomTickSpread) % FACING_UPDATE_INTERVAL_TICKS == 0) {
         Optional<CivilizedVillager> facing = chooseWhoToFace(villager, church, church.getActiveEvent(), gameTime);
         // the look target memory is ignored when something blocks the view, e.g. for a child standing behind furniture
         facing.ifPresent(other -> villager.getLookControl().setLookAt(other));
      }
   }

   private void stayOnSpot(CivilizedVillager villager) {
      Vec3 center = Vec3.atBottomCenterOf(spot);
      if (villager.position().subtract(center).horizontalDistance() > MAX_DISTANCE_FROM_SPOT)
         villager.getMoveControl().setWantedPosition(center.x, villager.getY(), center.z, speedModifier);
   }
}
