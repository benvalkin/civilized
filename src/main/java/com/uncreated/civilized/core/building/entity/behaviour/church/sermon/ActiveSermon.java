package com.uncreated.civilized.core.building.entity.behaviour.church.sermon;

import java.util.List;
import java.util.UUID;

import com.uncreated.civilized.core.building.entity.behaviour.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventType;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.VillagerXpValues;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;

public class ActiveSermon extends ActiveChurchEvent {

   public ActiveSermon(UUID priestId, List<UUID> attendeeIds, long gameTime) {
      super(ChurchEventType.SERMON, priestId, attendeeIds, gameTime);
   }

   /** Used when loading a saved sermon. */
   public ActiveSermon(UUID priestId, List<UUID> attendeeIds, long announcedTime, long beginTime) {
      super(ChurchEventType.SERMON, priestId, attendeeIds, announcedTime, beginTime);
   }

   @Override
   public void onEventEnded(ChurchBehaviour churchBehaviour, CivilizedVillager priest, long dayTime) {
      awardSermonBenefits(churchBehaviour, priest, dayTime);
   }

   private void awardSermonBenefits(ChurchBehaviour churchBehaviour, CivilizedVillager priest, long dayTime) {
      int socialLevel = priest.getInfo().getSkills().getLevel(VillagerSkill.SOCIAL);
      for (CivilizedVillager attendee : churchBehaviour.findPresentAttendees())
         attendee.getMood().addMemory(MoodModifiers.Memory.ATTENDED_SERMON.create(socialLevel, dayTime));

      priest.getSkillTraining().gainWorkXp(VillagerXpValues.XP_GIVE_SERMON, churchBehaviour.getBuilding());
   }
}
