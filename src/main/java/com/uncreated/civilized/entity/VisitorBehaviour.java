package com.uncreated.civilized.entity;

import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.building.entity.behaviour.InnBehaviour;
import com.uncreated.civilized.core.recruitment.ImpressionRequirement;
import com.uncreated.civilized.core.recruitment.VisitorHospitality;
import com.uncreated.civilized.core.recruitment.WillingToJoinNotification;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.inactive.visitor.ServerRecurringVisitorStore;
import com.uncreated.civilized.core.villagerinfo.skills.SkillEffects;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.entity.data.VillagerHunger;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;
import com.uncreated.civilized.networking.packets.VisitorHospitalityUpdated;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

public class VisitorBehaviour extends VillagerRoleBehaviour {

   public static final String FIELD_DEPART_AT = "depart_at";
   private static final String FIELD_JOIN_NOTIFICATION_SENT = "join_notification_sent";
   private static final String FIELD_HOSPITALITY = "hospitality";
   private static final String FIELD_NUMBER_OF_VISITS = "number_of_visits";
   private static final String FIELD_VISIT_START_TIME = "visit_start_time";
   public static final long NO_DEPARTURE = -1;
   public static final long MAX_STAY_TICKS = 4 * 24000;
   private static final float HOSPITALITY_PER_CHAT = 0.5f;
   private static final float HOSPITALITY_PER_HOSTED_CHAT = 1;
   private static final float HOSPITALITY_PER_ENTERTAINMENT = 2;
   private static final int NOTIFICATION_CHECK_INTERVAL = 10 * 20;
   private static final float AVG_DAILY_HOSPITALITY_TO_RETURN = 0.8f * VisitorHospitality.DAILY_CAP;
   public static final float DAY_VISITOR_BASE_RETURN_CHANCE = 0.5f;
   public static final float HOSPITALITY_RETAINED_AFTER_RETURNING = 0.6f;

   @Getter
   private long visitStartTime;
   @Setter
   private long departAt = NO_DEPARTURE;
   @Setter
   private boolean departurePaused;
   /** Only sent once for each place they stay at, even if they change their mind and become willing again. */
   private boolean joinNotificationSent;
   @Getter
   private final VisitorHospitality hospitality;
   @Getter
   private int numberOfVisits = 1;

   public VisitorBehaviour(CivilizedVillager villager) {
      super(villager);
      this.hospitality = new VisitorHospitality();
   }

   public static Optional<VisitorBehaviour> tryGet(CivilizedVillager villager) {
      if (villager.getRoleBehaviour() instanceof VisitorBehaviour visitor)
         return Optional.of(visitor);

      return Optional.empty();
   }

   @Override
   public void addAdditionalSaveData(CompoundTag compound) {
      compound.putLong(FIELD_VISIT_START_TIME, visitStartTime);
      compound.putLong(FIELD_DEPART_AT, departAt);
      compound.putBoolean(FIELD_JOIN_NOTIFICATION_SENT, joinNotificationSent);
      compound.put(FIELD_HOSPITALITY, hospitality.toNbt());
      compound.putInt(FIELD_NUMBER_OF_VISITS, numberOfVisits);
   }

   @Override
   public void readAdditionalSaveData(CompoundTag compound) {
      if (compound.contains(FIELD_VISIT_START_TIME))
         visitStartTime = compound.getLongOr(FIELD_VISIT_START_TIME, 0L);
      if (compound.contains(FIELD_DEPART_AT))
         departAt = compound.getLongOr(FIELD_DEPART_AT, 0L);
      joinNotificationSent = compound.getBooleanOr(FIELD_JOIN_NOTIFICATION_SENT, false);
      if (compound.contains(FIELD_HOSPITALITY))
         hospitality.copyFrom(VisitorHospitality.fromNbt(compound.getCompoundOrEmpty(FIELD_HOSPITALITY)));
      if (compound.contains(FIELD_NUMBER_OF_VISITS))
         numberOfVisits = compound.getIntOr(FIELD_NUMBER_OF_VISITS, 0);
   }

   @Override
   public void serverTick(ServerLevel level, long gameTime) {
      boolean isTooHungryToStay = canDepart() && villager.getHunger().hunger() < VillagerHunger.VERY_HUNGRY_THRESHOLD;
      if (isTooHungryToStay || isTimeToDepart(level.getOverworldClockTime())) {
         // also withdrawn when they check into an inn, so that it can be sent again saying where to find them
         WillingToJoinNotification.withdrawNotification(villager.getInfo());
         joinNotificationSent = false;

         if (isTooHungryToStay || !tryCheckIntoInn(level))
            departSettlement(level);
         return;
      }

      // +getId() is just so that visitors arriving together don't all check on the same tick (staggers the
      // notification)
      if (!joinNotificationSent && (gameTime + villager.getId()) % NOTIFICATION_CHECK_INTERVAL == 0)
         joinNotificationSent =
               WillingToJoinNotification
                     .trySendNotification(villager.getInfo(), hospitality, villager.getMood().currentMoodLevel());
   }

   private void departSettlement(ServerLevel level) {
      VillagerInfo info = villager.getInfo();
      villager.depart();
      if (shouldReturn(info, level.getGameTime())) {
         info.setHomeBuildingId(null);
         info.endRelationship(); // how sad :(
         ServerRecurringVisitorStore.INSTANCE
               .remember(info, hospitality, numberOfVisits, level.getOverworldClockTime() / 24000);
      }
   }

   public boolean shouldReturn(VillagerInfo visitor, long gameTime) {
      ImpressionRequirement tier = visitor.getNpcRole().recruitTier();
      if (!(tier == ImpressionRequirement.MID || tier == ImpressionRequirement.HIGH))
         return false;

      UUID settlementId = visitor.getVisitingSettlementId();
      if (settlementId == null || ServerSettlementsStore.INSTANCE.find(settlementId).isEmpty())
         return false;

      if (villager.getInfo().getHomeBuildingId() == null
            && villager.getRandom().nextFloat() >= DAY_VISITOR_BASE_RETURN_CHANCE)
         return false; // day visitors do not usually return

      float stayedForDays = getVisitDuration(gameTime) / 24000f;
      float avgHospitalityPerDay = hospitality.getGainedDuringVisit() / Math.max(stayedForDays, 1);
      return avgHospitalityPerDay >= AVG_DAILY_HOSPITALITY_TO_RETURN;
   }

   public long getVisitDuration(long gameTime) {
      return gameTime - visitStartTime;
   }

   public void resetPerVisitStats(long gameTime) {
      hospitality.resetPerVisitPoints();
      visitStartTime = gameTime;
   }

   public void restoreFromPreviousVisit(VisitorHospitality previousHospitality, int previousVisits) {
      numberOfVisits = previousVisits + 1;
      hospitality.copyFrom(previousHospitality);
      hospitality.restorePoints(previousHospitality.getPoints() * HOSPITALITY_RETAINED_AFTER_RETURNING);
      hospitalityChanged();
   }

   public boolean canBuyFood() {
      // low tier visitors (e.g. beggars) and non-recruitable visitors (e.g. merchants) cannot buy food
      ImpressionRequirement tier = villager.getInfo().getNpcRole().recruitTier();
      return tier == ImpressionRequirement.MID || tier == ImpressionRequirement.HIGH;
   }

   private boolean tryCheckIntoInn(ServerLevel level) {
      boolean alreadyStaying = villager.getInfo().getHomeBuildingId() != null;
      UUID visitingSettlementId = villager.getInfo().getVisitingSettlementId();
      if (alreadyStaying || visitingSettlementId == null)
         return false;

      Optional<InnBehaviour> inn = InnBehaviour.findAvailableInn(visitingSettlementId);
      return inn.isPresent() && inn.get().tryCheckIn(level, villager);
   }

   private boolean canDepart() {
      return departAt != NO_DEPARTURE && !departurePaused;
   }

   private boolean isTimeToDepart(long dayTime) {
      if (!canDepart())
         return false;

      // the second check catches the clock being set back (e.g. with /time set), which would otherwise leave the
      // visitor waiting for days
      return dayTime >= departAt || departAt - dayTime > MAX_STAY_TICKS;
   }

   public void gainHospitalityFromChatting(CivilizedVillager citizen) {
      gainHospitality(HOSPITALITY_PER_CHAT, citizen.getInfo());
   }

   public void gainHospitalityFromHosting(CivilizedVillager citizen) {
      gainHospitality(HOSPITALITY_PER_HOSTED_CHAT, citizen.getInfo());
   }

   public void gainHospitalityFromEntertainment(CivilizedVillager tavernKeeper) {
      gainHospitality(HOSPITALITY_PER_ENTERTAINMENT, tavernKeeper.getInfo());
   }

   public void gainHospitalityFromFestival() {
      hospitality.awardUncapped(VisitorHospitality.FESTIVAL_BONUS);
      hospitalityChanged();
   }

   /** @return false if the visitor has already been welcomed this visit */
   public boolean welcome() {
      if (!hospitality.welcome(VisitorHospitality.WELCOME_BONUS))
         return false;

      hospitalityChanged();
      return true;
   }

   /** @return false if the visitor already received a gift this visit */
   public boolean receiveGift() {
      if (!hospitality.receiveGift(VisitorHospitality.GIFT_BONUS))
         return false;

      villager.getMood().addMemory(MoodModifiers.Memory.RECEIVED_CHARITY);
      hospitalityChanged();
      return true;
   }

   private void gainHospitality(float baseAmount, VillagerInfo host) {
      int socialLevel = host.getSkills().getLevel(VillagerSkill.SOCIAL);
      float amount = baseAmount * SkillEffects.getGeneralSocialSkillMultiplier(socialLevel);
      hospitality.award(amount, villager.level().getOverworldClockTime() / 24000);
      hospitalityChanged();
   }

   private void hospitalityChanged() {
      villager.sendPacketToInteractingPlayers(new VisitorHospitalityUpdated(villager.getId(), hospitality));
   }
}
