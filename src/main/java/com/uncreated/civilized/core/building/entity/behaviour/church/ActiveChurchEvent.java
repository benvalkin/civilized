package com.uncreated.civilized.core.building.entity.behaviour.church;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.entity.CivilizedVillager;
import lombok.Getter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;

@Getter
public abstract class ActiveChurchEvent {

   private static final long NOT_BEGUN = -1;

   public static final Codec<ActiveChurchEvent> CODEC =
         RecordCodecBuilder.create(
               instance -> instance
                     .group(
                           ChurchEventType.CODEC.fieldOf("type").forGetter(ActiveChurchEvent::getType),
                           UUIDUtil.CODEC.fieldOf("priest_id").forGetter(ActiveChurchEvent::getPriestId),
                           UUIDUtil.CODEC.listOf().fieldOf("attendee_ids").forGetter(ActiveChurchEvent::getAttendeeIds),
                           Codec.LONG.fieldOf("announced_time").forGetter(ActiveChurchEvent::getAnnouncedTime),
                           Codec.LONG.fieldOf("begin_time").forGetter(ActiveChurchEvent::getBeginTime))
                     .apply(instance, ActiveChurchEvent::load));

   private final ChurchEventType type;
   /** Villager ID of the priest */
   private final UUID priestId;
   /** Villager IDs of all villagers who were invited to the event, not including the priest. */
   private final List<UUID> attendeeIds;
   // these are game times rather than day times, so that the event still ends if the daylight cycle is turned off
   private final long announcedTime;
   private long beginTime;

   protected ActiveChurchEvent(
         ChurchEventType type,
         UUID priestId,
         List<UUID> attendeeIds,
         long announcedTime,
         long beginTime) {
      this.type = type;
      this.priestId = priestId;
      this.attendeeIds = List.copyOf(attendeeIds);
      this.announcedTime = announcedTime;
      this.beginTime = beginTime;
   }

   protected ActiveChurchEvent(ChurchEventType type, UUID priestId, List<UUID> attendeeIds, long gameTime) {
      this(type, priestId, attendeeIds, gameTime, NOT_BEGUN);
   }

   private static ActiveChurchEvent load(
         ChurchEventType type,
         UUID priestId,
         List<UUID> attendeeIds,
         long announcedTime,
         long beginTime) {
      return type.loader().load(priestId, attendeeIds, announcedTime, beginTime);
   }

   public void begin(long gameTime) {
      beginTime = gameTime;
   }

   public boolean hasBegun() {
      return beginTime != NOT_BEGUN;
   }

   public boolean isGatheringOverdue(long gameTime) {
      return !hasBegun() && gameTime - announcedTime >= type.gatheringTicks();
   }

   public boolean isFinished(long gameTime) {
      return hasBegun() && gameTime - beginTime >= type.durationTicks();
   }

   public boolean isPriest(UUID villagerId) {
      return priestId.equals(villagerId);
   }

   public boolean isParticipant(UUID villagerId) {
      return isPriest(villagerId) || attendeeIds.contains(villagerId);
   }

   public Optional<ChurchSeating> findSeating(Building building, ServerLevel level) {
      return ChurchSeating.findCongregationSeating(building.getBounds(), level);
   }

   /** Whether the event can go ahead with only these attendees, if some of them still haven't arrived in time. */
   public boolean canBeginWith(List<CivilizedVillager> presentAttendees) {
      return true;
   }

   /** Called once the event has run its full length with the priest present. Not called if it was cancelled. */
   public abstract void onEventEnded(ChurchBehaviour churchBehaviour, CivilizedVillager priest, long dayTime);
}
