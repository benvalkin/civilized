package com.uncreated.civilized.core.building.entity.behaviour.church.counselling;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.entity.behaviour.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventType;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchSeating;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.VillagerXpValues;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;

import net.minecraft.server.level.ServerLevel;

public class ActiveCounselling extends ActiveChurchEvent {

   public ActiveCounselling(UUID priestId, UUID villagerId, long gameTime) {
      super(ChurchEventType.COUNSELLING, priestId, List.of(villagerId), gameTime);
   }

   /** Used when loading a saved counselling session. */
   public ActiveCounselling(UUID priestId, List<UUID> attendeeIds, long announcedTime, long beginTime) {
      super(ChurchEventType.COUNSELLING, priestId, attendeeIds, announcedTime, beginTime);
   }

   @Override
   public Optional<ChurchSeating> findSeating(Building building, ServerLevel level) {
      return ChurchSeating.findConversationSpots(building.getBounds(), level);
   }

   @Override
   public void onEventEnded(ChurchBehaviour churchBehaviour, CivilizedVillager priest, long dayTime) {
      int socialLevel = priest.getInfo().getSkills().getLevel(VillagerSkill.SOCIAL);

      for (CivilizedVillager counselled : churchBehaviour.findPresentAttendees()) {
         counselled.getMood().addMemory(MoodModifiers.Memory.COUNSELLED.create(socialLevel, dayTime));
         priest.getSkillTraining().gainWorkXp(VillagerXpValues.XP_COUNSEL_VILLAGER, churchBehaviour.getBuilding());
      }
   }
}
