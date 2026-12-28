package com.uncreated.civilized.core.settlement.family;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.entity.LoadedBuildings;
import com.uncreated.civilized.core.notifications.Notification;
import com.uncreated.civilized.core.notifications.NotificationChannel;
import com.uncreated.civilized.core.notifications.NotificationService;
import com.uncreated.civilized.core.notifications.Receiver;
import com.uncreated.civilized.core.notifications.Severity;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.Gender;
import com.uncreated.civilized.core.villagerinfo.LifeStage;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerNpcRoles;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkills;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.InvalidateImportantLocations;
import com.uncreated.civilized.entity.data.mood.MoodLevel;
import com.uncreated.civilized.neoforge.registration.entity.EntityRegistry;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.util.random.DailyEventScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class BirthOrganiser {

   private static final Logger LOGGER = LogUtils.getLogger();

   public static final int BIRTH_ODDS_PERCENT = 6;
   public static final float BIRTH_ODDS_MULTIPLIER_HOMEMAKER = 2f;
   public static final float BIRTH_ODDS_MULTIPLIER_1_CHILD = 0.25f;
   public static final float BIRTH_ODDS_MULTIPLIER_2_CHILD = 0.1f;

   // this can't be during the night, since it would never happen if players always sleep
   private static final int BIRTH_WINDOW_START_TIME = WorkShift.CLOCK_6AM;
   private static final int BIRTH_WINDOW_END_TIME = WorkShift.CLOCK_7AM;

   private final LoadedSettlement loadedSettlement;
   /** Once every morning, at a random time, every couple gets a chance of having a child. */
   private final DailyEventScheduler birthScheduler;

   public BirthOrganiser(LoadedSettlement loadedSettlement) {
      this.loadedSettlement = loadedSettlement;
      birthScheduler =
            new DailyEventScheduler(
                  settlement().getSettlementId().getLeastSignificantBits(),
                  1,
                  BIRTH_WINDOW_START_TIME,
                  BIRTH_WINDOW_END_TIME);
   }

   private Settlement settlement() {
      return loadedSettlement.getSettlement();
   }

   public void serverTick(ServerLevel level, long gameTime, long dayTime) {
      birthScheduler.tick(level, gameTime, () -> {
         growUpChildren(level, dayTime);
         rollBirths(level, dayTime);
      });
   }

   private void growUpChildren(ServerLevel level, long dayTime) {
      List<VillagerInfo> grownUp = new ArrayList<>();
      for (VillagerInfo villager : ServerVillagerStore.INSTANCE.getCitizens(settlement().getSettlementId())) {
         if (villager.isOldEnoughToGrowUp(dayTime))
            grownUp.add(villager);
      }

      for (VillagerInfo villager : grownUp) {
         villager.setLifeStage(LifeStage.ADULT);
         ServerVillagerStore.INSTANCE.replicateChange(villager, StoreOperation.UPDATE);

         // their activities change as adults; clients refresh their appearance from the info update
         LoadedVillagers.find(villager.getVillagerId()).ifPresent(entity -> entity.refreshBrain(level));

         NotificationService.INSTANCE.sendNotification(grownUpNotification(villager));
      }

      if (!grownUp.isEmpty())
         ServerVillagerStore.INSTANCE.setDirty();
   }

   private static Notification grownUpNotification(VillagerInfo villager) {
      return Notification.builder()
            .type("grown_up")
            .settlementId(villager.getSettlementId())
            .villagerId(villager.getVillagerId())
            .channel(NotificationChannel.MESSAGE_TOP_LEFT)
            .receiver(Receiver.ADMINISTRATION)
            .severity(Severity.POSITIVE)
            .headline(Component.translatable("notification.villager.grown_up"))
            .detail(Component.translatable("notification.villager.grown_up.detail", villager.getFullName()))
            .expireAfter(Duration.ofMinutes(20))
            .icon(new ItemStack(Items.OAK_SAPLING))
            .build();
   }

   private void rollBirths(ServerLevel level, long dayTime) {
      long day = dayTime / 24000;
      for (Couple couple : findCouplesLivingTogether()) {
         if (!(isHappyEnoughToHaveChildren(couple.mother) && isHappyEnoughToHaveChildren(couple.father)))
            continue;

         int existingChildren = ServerVillagerStore.INSTANCE.findChildren(couple.mother.getVillagerId()).size();

         int odds = BIRTH_ODDS_PERCENT;
         if (couple.hasHomemaker())
            odds = Math.round(odds * BIRTH_ODDS_MULTIPLIER_HOMEMAKER);
         if (existingChildren == 1)
            odds = Math.round(odds * BIRTH_ODDS_MULTIPLIER_1_CHILD);
         if (existingChildren == 2)
            odds = Math.round(odds * BIRTH_ODDS_MULTIPLIER_2_CHILD);
         else if (existingChildren >= 3)
            continue;

         if (level.getRandom().nextInt(100) < odds)
            tryGiveBirth(level, couple, day);
      }
   }

   private record Couple(VillagerInfo mother, VillagerInfo father, Building home) {

      boolean hasHomemaker() {
         return mother.isHomemaker() || father.isHomemaker();
      }
   }

   private List<Couple> findCouplesLivingTogether() {

      List<Couple> couples = new ArrayList<>();
      for (VillagerInfo mother : ServerVillagerStore.INSTANCE.getCitizens(settlement().getSettlementId())) {
         if (mother.getGender() != Gender.FEMALE || !isAdultCitizen(mother))
            continue;

         Optional<VillagerInfo> father = ServerVillagerStore.INSTANCE.find(mother.getPartnerId());
         if (father.isEmpty() || !isAdultCitizen(father.get()))
            continue;

         boolean parentsLiveTogether =
               mother.getHomeBuildingId() == null
                     || !mother.getHomeBuildingId().equals(father.get().getHomeBuildingId());
         if (parentsLiveTogether)
            continue;

         Optional<Building> home = ServerBuildingsStore.INSTANCE.find(mother.getHomeBuildingId());
         if (home.isEmpty() || !home.get().getBuildingType().isFamilyResidence())
            continue;

         couples.add(new Couple(mother, father.get(), home.get()));
      }
      return couples;
   }

   private static boolean isAdultCitizen(VillagerInfo villager) {
      return villager.getNpcRole().is(VillagerNpcRoles.CITIZEN) && !villager.isChild();
   }

   private boolean isHappyEnoughToHaveChildren(VillagerInfo parent) {
      Optional<CivilizedVillager> entity = LoadedVillagers.find(parent.getVillagerId());
      if (entity.isEmpty())
         return false; // parent must be loaded in order to have children

      MoodLevel moodLevel = entity.get().getMood().currentMoodLevel();
      return moodLevel.ordinal() <= MoodLevel.CONTENT.ordinal();
   }

   private void tryGiveBirth(ServerLevel level, Couple couple, long day) {

      // the child is spawn at home, which has to be loaded.
      if (LoadedBuildings.checkLoaded(couple.home()).isEmpty())
         return;

      Optional<CivilizedVillager> child = spawnChild(level, couple.home(), couple.mother(), couple.father(), day);
      child.ifPresent(c -> announceBirth(level, couple, c.getInfo()));
   }

   public static Optional<CivilizedVillager> spawnChild(
         ServerLevel level,
         Building home,
         @Nullable VillagerInfo mother,
         @Nullable VillagerInfo father,
         long birthDay) {

      BlockPos birthPos = home.getBounds().findRandomInsideFloorBlock(level);
      CivilizedVillager child =
            EntityRegistry.CIVILIZED_VILLAGER.get().spawn(level, birthPos, EntitySpawnReason.BREEDING);
      if (child == null) {
         LOGGER.error("Tried to spawn new child at {} but something went wrong.", home.getBuildingId());
         return Optional.empty();
      }

      VillagerInfo info = child.getInfo();
      child.changeNpcRole(VillagerNpcRoles.CITIZEN);
      info.setSettlementId(home.getSettlementId());
      if (mother != null && father != null) {
         info.setParents(mother.getVillagerId(), father.getVillagerId());
         info.setLastName(father.getLastName());
         info.setSocialClass(Math.max(mother.getSocialClass(), father.getSocialClass()));
         info.setSocialDevelopmentPoints(
               Math.max(mother.getSocialDevelopmentPoints(), father.getSocialDevelopmentPoints()));
      }
      info.setBirthDay(birthDay);
      info.setLifeStage(LifeStage.CHILD);
      // newborns start with no skills, but are at least capable of everything
      info.setSkills(VillagerSkills.allZero());
      info.setHomeBuildingId(home.getBuildingId());
      ServerVillagerStore.INSTANCE.setDirty();
      ServerVillagerStore.INSTANCE.replicateChange(info, StoreOperation.ADD_OR_OVERWRITE);

      // invalidate to finalize home location and etc
      InvalidateImportantLocations.revalidate(level, child);
      child.refreshBrain(level);
      return Optional.of(child);
   }

   private void announceBirth(ServerLevel level, Couple couple, VillagerInfo child) {
      MutableComponent message;
      if (child.getGender() == Gender.MALE)
         message =
               Component.translatable(
                     "message.notification.villager.child_born.male",
                     couple.father().getLastName(),
                     child.getFirstName());
      else
         message =
               Component.translatable(
                     "message.notification.villager.child_born.female",
                     couple.father().getLastName(),
                     child.getFirstName());

      announce(level, message);
   }

   private void announce(ServerLevel level, MutableComponent message) {
      Player owner = level.getPlayerByUUID(settlement().getOwnerId());
      if (owner != null)
         owner.sendSystemMessage(message.withColor(Colors.FAMILY));
   }
}
