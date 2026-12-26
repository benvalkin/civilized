package com.uncreated.civilized.core.building.entity.behaviour.church.wedding;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.entity.behaviour.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventType;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.villagerinfo.Gender;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.VillagerXpValues;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public class ActiveWedding extends ActiveChurchEvent {

   private static final int COUPLE_SIZE = 2;

   public ActiveWedding(UUID priestId, UUID partnerId, UUID otherPartnerId, List<UUID> guestIds, long gameTime) {
      super(ChurchEventType.WEDDING, priestId, coupleThenGuests(partnerId, otherPartnerId, guestIds), gameTime);
   }

   /** Used when loading a saved wedding. */
   public ActiveWedding(UUID priestId, List<UUID> attendeeIds, long announcedTime, long beginTime) {
      super(ChurchEventType.WEDDING, priestId, attendeeIds, announcedTime, beginTime);
   }

   private static List<UUID> coupleThenGuests(UUID partnerId, UUID otherPartnerId, List<UUID> guestIds) {
      List<UUID> attendeeIds = new ArrayList<>(List.of(partnerId, otherPartnerId));
      attendeeIds.addAll(guestIds);
      return attendeeIds;
   }

   public List<UUID> getCoupleIds() {
      // the couple are always the first 2 attendees
      return getAttendeeIds().subList(0, COUPLE_SIZE);
   }

   public boolean isGettingMarried(UUID villagerId) {
      return getCoupleIds().contains(villagerId);
   }

   @Override
   public boolean canBeginWith(List<CivilizedVillager> presentAttendees) {
      return findCouple(presentAttendees).size() == COUPLE_SIZE;
   }

   private List<CivilizedVillager> findCouple(List<CivilizedVillager> presentAttendees) {
      return presentAttendees.stream().filter(attendee -> isGettingMarried(attendee.getVillagerId())).toList();
   }

   @Override
   public void onEventEnded(ChurchBehaviour churchBehaviour, CivilizedVillager priest, long dayTime) {
      List<CivilizedVillager> presentAttendees = churchBehaviour.findPresentAttendees();
      List<CivilizedVillager> couple = findCouple(presentAttendees);
      if (couple.size() < COUPLE_SIZE)
         return; // one of them left before the end, so they aren't married

      marry(couple.getFirst(), couple.getLast());

      for (CivilizedVillager attendee : presentAttendees) {
         if (couple.contains(attendee))
            attendee.getMood().addMemory(MoodModifiers.Memory.GOT_MARRIED);
         else
            attendee.getMood().addMemory(MoodModifiers.Memory.ATTENDED_WEDDING);
      }
      priest.getSkillTraining().gainWorkXp(VillagerXpValues.XP_PERFORM_WEDDING, churchBehaviour.getBuilding());
   }

   private void marry(CivilizedVillager partner, CivilizedVillager otherPartner) {
      boolean partnerIsHusband = partner.getInfo().getGender() == Gender.MALE;
      VillagerInfo husband = partnerIsHusband ? partner.getInfo() : otherPartner.getInfo();
      VillagerInfo wife = partnerIsHusband ? otherPartner.getInfo() : partner.getInfo();

      husband.setMarried(true);
      wife.setMarried(true);
      wife.setLastName(husband.getLastName());

      ServerVillagerStore.INSTANCE.setDirty();
      ServerVillagerStore.INSTANCE.replicateChange(husband, StoreOperation.UPDATE);
      ServerVillagerStore.INSTANCE.replicateChange(wife, StoreOperation.UPDATE);

      announceMarriage(partner, husband, wife);
   }

   private void announceMarriage(CivilizedVillager partner, VillagerInfo husband, VillagerInfo wife) {
      Optional<Settlement> settlement = ServerSettlementsStore.INSTANCE.find(husband.getSettlementId());
      if (settlement.isEmpty())
         return;

      Player owner = partner.level().getPlayerByUUID(settlement.get().getOwnerId());
      if (owner == null)
         return;

      owner.displayClientMessage(
            Component
                  .translatable(
                        "message.notification.villager.got_married",
                        husband.getFirstName(),
                        wife.getFirstName(),
                        husband.getLastName())
                  .withColor(Colors.LOVE),
            false);
   }
}
