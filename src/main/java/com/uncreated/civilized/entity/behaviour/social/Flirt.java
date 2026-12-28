package com.uncreated.civilized.entity.behaviour.social;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import org.jetbrains.annotations.NotNull;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.notifications.Notification;
import com.uncreated.civilized.core.notifications.NotificationChannel;
import com.uncreated.civilized.core.notifications.NotificationService;
import com.uncreated.civilized.core.notifications.Receiver;
import com.uncreated.civilized.core.notifications.Severity;
import com.uncreated.civilized.core.recruitment.WillingToJoinNotification;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.festival.Festival;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerNpcRoles;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.VisitorBehaviour;
import com.uncreated.civilized.entity.behaviour.BehaviourStates;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Flirt extends Socialize {

   private static final double INVITE_RANGE = 30;
   /** How often to show a particle effect hearts during flirting */
   private static final int TICKS_PER_FLIRTING_HEART = 60;
   private static final int HEARTS_WHEN_DATING = 7;
   public static final int PASSIVE_FLIRTING_DAILY_ODDS_MIN = 3;
   public static final int PASSIVE_FLIRTING_DAILY_ODDS_MAX = 5;
   private static final Duration PASSIVE_FLIRTING_COOLDOWN = Duration.of(150, ChronoUnit.SECONDS);
   private static final Duration ACTIVE_FLIRTING_COOLDOWN = Duration.of(30, ChronoUnit.SECONDS);
   public static final int BASE_RELATIONSHIP_SUCCESS_ODDS = 4;

   private final int relationshipSuccessOdds;
   private final boolean active;

   public Flirt(float speedModifier, int relationshipSuccessOdds, boolean active) {
      super(BehaviourStates.FLIRTING, speedModifier, 30 * 20, 120 * 20, 0);
      this.relationshipSuccessOdds = relationshipSuccessOdds;
      this.active = active;
   }

   @Override
   protected @NotNull List<CivilizedVillager> getCandidateConversationMembers(
         ServerLevel level,
         CivilizedVillager villager) {
      List<CivilizedVillager> candidates =
            level.getEntitiesOfClass(
                  CivilizedVillager.class,
                  villager.getBoundingBox().inflate(INVITE_RANGE),
                  // TODO: eventually need to filter out hostile villagers
                  other -> other != villager && other.isAlive() && other.getInfo().getSettlementId() != null
                        && !other.isDrafted()
                        && other.getInfo().getGender() == villager.getInfo().getGender().opposite()
                        && !other.getInfo().isTaken() && other.getInfo().getNpcRole().is(VillagerNpcRoles.CITIZEN)
                        && !other.getInfo().isChild() && other.getInfo().getSettlementId() != null
                        && rollFlirtStartChance(villager, other))
                  .stream()
                  .sorted(Comparator.comparingDouble(villager::distanceToSqr))
                  .toList();
      return candidates;
   }

   private static boolean rollFlirtStartChance(CivilizedVillager villager, CivilizedVillager other) {
      int socialClassDifference = Math.abs(villager.getInfo().getSocialClass() - other.getInfo().getSocialClass());
      float chanceStart = 1 - socialClassDifference * 0.33f;
      return villager.getRandom().nextFloat() < chanceStart;
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (villager.getInfo().isTaken() || villager.getInfo().isChild())
         return false;

      if (!active) {
         boolean isInstigator = conversationFromMemory(villager).isEmpty();
         if (isInstigator && !isPassiveFlirtingDay(level, villager))
            return false;
      }

      Festival.Phase festival =
            Festival
                  .currentPhaseFor(villager.getInfo(), ServerSettlementsStore.INSTANCE, level.getOverworldClockTime());
      // if there's currently a festival gathering, rather wait until it actually starts
      if (festival == Festival.Phase.GATHERING)
         return false;

      return super.checkExtraStartConditions(level, villager);
   }

   private static boolean isPassiveFlirtingDay(ServerLevel level, CivilizedVillager villager) {
      long day = level.getOverworldClockTime() / 24000;
      Random todaysRandom = new Random(day * 31 + villager.getUUID().hashCode());
      int todayOdds = todaysRandom.nextInt(PASSIVE_FLIRTING_DAILY_ODDS_MIN, PASSIVE_FLIRTING_DAILY_ODDS_MAX + 1);
      return todaysRandom.nextInt(todayOdds) == 0;
   }

   @Override
   protected Duration getRestartCooldown() {
      return active ? ACTIVE_FLIRTING_COOLDOWN : PASSIVE_FLIRTING_COOLDOWN;
   }

   @Override
   protected void tickDuringConversation(ServerLevel level, CivilizedVillager villager, long gameTime) {
      if (villager.getRandom().nextInt(TICKS_PER_FLIRTING_HEART) == 0)
         emitHearts(level, villager, 1);
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {

      Optional<Conversation> conversation = villager.getBrain().getMemory(AIRegistry.MM_CONVERSATION.get());
      if (conversation.isPresent()) {
         if (isMet())
            villager.getSkillTraining().gainFlirtXp();

         boolean isInstigator = villager.is(conversation.get().getHost());
         if (isInstigator && !villager.getInfo().isTaken() && isMet() && conversation.get().getPastMembers().size() == 2
               && rollSuccess(villager)) {
            CivilizedVillager instigator = conversation.get().getHost();
            CivilizedVillager settlementVillager = conversation.get().getPastMembers().getLast();
            startDating(instigator, settlementVillager, level);
         }
      }
      super.stop(level, villager, gameTime);
   }

   private boolean rollSuccess(CivilizedVillager instigator) {
      return instigator.getRandom().nextInt(relationshipSuccessOdds) == 0;
   }

   protected void startDating(CivilizedVillager instigator, CivilizedVillager villager, ServerLevel level) {
      withdrawWillingToJoinNotification(instigator);
      withdrawWillingToJoinNotification(villager);

      boolean instigatorIsJoining = instigator.getInfo().getSettlementId() == null;
      boolean villagerIsJoining = villager.getInfo().getSettlementId() == null;

      instigator.getInfo().startRelationship(villager.getVillagerId(), level.getOverworldClockTime());
      villager.getInfo().startRelationship(instigator.getVillagerId(), level.getOverworldClockTime());
      alignSettlementIds(instigator, villager);
      alignSettlementIds(villager, instigator);
      becomeCitizen(instigator);
      becomeCitizen(villager);

      if (instigatorIsJoining)
         inheritPartnersSocialClass(instigator, villager);
      else if (villagerIsJoining)
         inheritPartnersSocialClass(villager, instigator);
      else
         inheritHighestSocialClass(instigator, villager);

      // if either villager is a visitor, they must cancel their departure
      VisitorBehaviour.tryGet(instigator).ifPresent(visitor -> visitor.setDepartAt(VisitorBehaviour.NO_DEPARTURE));
      VisitorBehaviour.tryGet(villager).ifPresent(visitor -> visitor.setDepartAt(VisitorBehaviour.NO_DEPARTURE));

      instigator.refreshBrain(level);
      villager.refreshBrain(level);

      emitHearts(level, instigator, HEARTS_WHEN_DATING);
      emitHearts(level, villager, HEARTS_WHEN_DATING);

      ServerVillagerStore.INSTANCE.replicateChange(instigator.getInfo(), StoreOperation.UPDATE);
      ServerVillagerStore.INSTANCE.replicateChange(villager.getInfo(), StoreOperation.UPDATE);
      ServerVillagerStore.INSTANCE.setDirty();

      NotificationService.INSTANCE
            .sendNotification(startedDatingNotification(villager.getInfo(), instigator.getInfo()));
   }

   private static Notification startedDatingNotification(VillagerInfo villager, VillagerInfo partner) {
      return Notification.builder()
            .type("started_dating")
            .settlementId(villager.getSettlementId())
            .villagerId(villager.getVillagerId())
            .channel(NotificationChannel.MESSAGE_TOP_LEFT)
            .receiver(Receiver.ADMINISTRATION)
            .severity(Severity.POSITIVE)
            .headline(Component.translatable("notification.villager.started_dating"))
            .detail(
                  Component.translatable(
                        "notification.villager.started_dating.detail",
                        villager.getFirstName(),
                        partner.getFirstName()))
            .expireAfter(Duration.ofMinutes(20))
            .icon(new ItemStack(Items.POPPY))
            .build();
   }

   private static void withdrawWillingToJoinNotification(CivilizedVillager villager) {
      // make sure to call this method before changing the villager's settlementId, otherwise the notification may not
      // be resolved properly
      if (villager.getInfo().getSettlementId() == null)
         WillingToJoinNotification.withdrawNotification(villager.getInfo());
   }

   private static void emitHearts(ServerLevel level, CivilizedVillager villager, int count) {
      // spread out around the villager's head, like the hearts of vanilla villagers and animals
      level.sendParticles(
            ParticleTypes.HEART,
            villager.getX(),
            villager.getEyeY() + 0.5,
            villager.getZ(),
            count,
            villager.getBbWidth() * 0.5,
            0.25,
            villager.getBbWidth() * 0.5,
            0.02);
   }

   private static void alignSettlementIds(CivilizedVillager villager, CivilizedVillager other) {
      if (villager.getInfo().getSettlementId() == null)
         villager.getInfo().setSettlementId(other.getInfo().getSettlementId());
   }

   private static void becomeCitizen(CivilizedVillager villager) {
      if (!villager.getInfo().getNpcRole().is(VillagerNpcRoles.CITIZEN))
         villager.changeNpcRole(VillagerNpcRoles.CITIZEN);
   }

   /**
    * Villagers marrying into the settlement take their partner's (the existing citizen) social class. The main reason
    * for this is so that the settlement can't unexpectedly gain nobles before there is enough infrastructure to support
    * their mood requirements.
    */
   private static void inheritPartnersSocialClass(CivilizedVillager joining, CivilizedVillager partner) {
      joining.getInfo().setSocialClass(partner.getInfo().getSocialClass());
      joining.getInfo().setSocialDevelopmentPoints(partner.getInfo().getSocialDevelopmentPoints());
   }

   private static void inheritHighestSocialClass(CivilizedVillager first, CivilizedVillager second) {
      int firstClass = first.getInfo().getSocialClass();
      int secondClass = second.getInfo().getSocialClass();
      if (firstClass != secondClass) {
         CivilizedVillager lower = firstClass < secondClass ? first : second;
         lower.getInfo().setSocialClass(Math.max(firstClass, secondClass));
         lower.getInfo().setSocialDevelopmentPoints(0);
      }

      float averagePoints =
            (first.getInfo().getSocialDevelopmentPoints() + second.getInfo().getSocialDevelopmentPoints()) / 2;
      first.getInfo().setSocialDevelopmentPoints(averagePoints);
      second.getInfo().setSocialDevelopmentPoints(averagePoints);
   }

   public ConversationTopic getConversationTopic() {
      return ConversationTopic.FLIRTING;
   }
}
