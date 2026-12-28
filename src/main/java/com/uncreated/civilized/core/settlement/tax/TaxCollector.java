package com.uncreated.civilized.core.settlement.tax;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingStore;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.building.entity.LoadedBuildings;
import com.uncreated.civilized.core.notifications.Notification;
import com.uncreated.civilized.core.notifications.NotificationChannel;
import com.uncreated.civilized.core.notifications.NotificationService;
import com.uncreated.civilized.core.notifications.Receiver;
import com.uncreated.civilized.core.notifications.Severity;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.settlement.SettlementState;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.core.villagerinfo.VillagerStore;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.CreateMemoryParams;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;
import com.uncreated.civilized.item.CurrencyItem;
import com.uncreated.civilized.neoforge.registration.ItemRegistry;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public class TaxCollector {
   public static final int TAX_COLLECTION_INTERVAL_DAYS = 7;

   private final LoadedSettlement loadedSettlement;

   public TaxCollector(LoadedSettlement loadedSettlement) {
      this.loadedSettlement = loadedSettlement;
   }

   public void serverTick(ServerLevel level, long gameTime, long dayTime) {

      // (explaining this so that i don't forget again) dayTime keeps counting up across days, even when time is
      // advanced, that's why it works and gameTime doesn't
      long day = dayTime / 24000;
      SettlementState state = loadedSettlement.getSettlement().getState();

      long nextTaxAccrualDay = state.getNextTaxAccrualDay();
      // second check catches the clock being set back /time set which would otherwise leave us waiting until the old
      // date came around again (it may be very far in the future)
      if (nextTaxAccrualDay == SettlementState.NOT_SCHEDULED || nextTaxAccrualDay - day > 1) {
         scheduleNextAccrual(state, day);
         return;
      }

      long nextTaxCollectionDay = state.getNextTaxCollectionDay();
      if (nextTaxCollectionDay == SettlementState.NOT_SCHEDULED
            || nextTaxCollectionDay - day > TAX_COLLECTION_INTERVAL_DAYS) {
         scheduleNextCollection(state, day);
         return;
      }

      if (day >= nextTaxAccrualDay) {
         scheduleNextAccrual(state, day);

         float dailyTax =
               getTotalDailyTaxForSettlement(
                     loadedSettlement.getSettlement(),
                     ServerBuildingsStore.INSTANCE,
                     ServerVillagerStore.INSTANCE);
         // accruedDays is usually 1, but also account for missed days when the settlement wasn't loaded
         long accruedDays = Math.min(day - nextTaxAccrualDay + 1, TAX_COLLECTION_INTERVAL_DAYS);
         int newlyAccruedTax = Math.round(dailyTax * accruedDays);
         state.setTotalAccruedTax(state.getTotalAccruedTax() + newlyAccruedTax);
         ServerSettlementsStore.INSTANCE.setDirty();
         ServerSettlementsStore.INSTANCE.replicateChange(loadedSettlement.getSettlement(), StoreOperation.UPDATE);
      }

      if (day >= nextTaxCollectionDay) {
         long timeOfDay = dayTime % 24000;
         boolean onTheHour = dayTime % 1000 == 0;
         // avoid trying to collect taxes every tick or at night
         boolean collectionTime = timeOfDay >= 6000 && timeOfDay <= 12000 && onTheHour;
         if (!collectionTime)
            return;

         Optional<Building> townHall =
               ServerBuildingsStore.INSTANCE.findTownHall(loadedSettlement.getSettlement().getSettlementId());
         if (townHall.isEmpty())
            return; // must have a town hall to collect taxes

         // TODO: should eventually force the townhall to load
         Optional<LoadedBuilding> loadedTownHall = LoadedBuildings.checkLoaded(townHall.get());
         if (loadedTownHall.isEmpty())
            return; // tried again next tick, so the collection happens as soon as the town hall is loaded

         scheduleNextCollection(state, day);

         // tax rates were already applied as the tax accrued
         int taxCollected = state.getTotalAccruedTax();
         if (taxCollected == 0)
            return;

         CurrencyItem.credit(loadedTownHall.get().chests(), taxCollected);
         addPaidTaxesMemories(dayTime, state);

         state.setTotalAccruedTax(0);
         ServerSettlementsStore.INSTANCE.setDirty();
         ServerSettlementsStore.INSTANCE.replicateChange(loadedSettlement.getSettlement(), StoreOperation.UPDATE);

         NotificationService.INSTANCE.sendNotification(taxCollected(loadedSettlement.getSettlement(), taxCollected));
      }
   }

   private void addPaidTaxesMemories(long dayTime, SettlementState state) {
      UUID settlementId = loadedSettlement.getSettlement().getSettlementId();
      for (Building building : ServerBuildingsStore.INSTANCE.findForSettlement(settlementId)) {

         if (getDailyTaxForBuilding(building, state, ServerVillagerStore.INSTANCE) == 0)
            continue;

         Set<VillagerInfo> residents = ServerVillagerStore.INSTANCE.getOccupants(building.getBuildingId());

         boolean homeMakerPresent = residents.stream().anyMatch(VillagerInfo::isHomemaker);
         // households share a social class, so they share its tax rate
         int householdSocialClass = 1;
         for (VillagerInfo resident : residents)
            householdSocialClass = Math.max(householdSocialClass, resident.getSocialClass());
         TaxRate taxRate = state.getTaxRate(householdSocialClass);

         Optional<ActiveMemoryMoodModifier> paidTaxMemory = getPaidTaxMemory(taxRate, homeMakerPresent, dayTime);
         if (paidTaxMemory.isEmpty())
            continue;

         for (VillagerInfo resident : residents) {
            if (resident.isChild())
               continue; // children do not feel mood effects of paying tax

            // all adults share the mood debuff of a household member paying tax
            LoadedVillagers.find(resident.getVillagerId())
                  .ifPresent(villager -> villager.getMood().addMemory(paidTaxMemory.get()));
         }
      }
   }

   private static Optional<ActiveMemoryMoodModifier> getPaidTaxMemory(
         TaxRate taxRate,
         boolean homemakerPresent,
         long dayTime) {

      int moodDebuff = switch (taxRate) {
      case NONE -> 0;
      case LIGHT -> -3;
      case MODERATE -> -6;
      case HIGH -> -12;
      case EGREGIOUS -> -18;
      };

      if (moodDebuff == 0)
         return Optional.empty();

      if (homemakerPresent)
         moodDebuff = moodDebuff / 2;

      String memoryTranslationKey = "villager.mood.modifier.paid_taxes." + taxRate.name().toLowerCase();
      ActiveMemoryMoodModifier memory =
            MoodModifiers.Memory.PAID_TAXES.create(
                  new CreateMemoryParams(
                        moodDebuff,
                        5,
                        Component.translatable(memoryTranslationKey),
                        Component.translatable(memoryTranslationKey + ".description")),
                  dayTime);
      return Optional.of(memory);
   }

   private static void scheduleNextAccrual(SettlementState data, long today) {
      data.setNextTaxAccrualDay(today + 1);
      ServerSettlementsStore.INSTANCE.setDirty();
   }

   private static void scheduleNextCollection(SettlementState data, long today) {
      data.setNextTaxCollectionDay(today + TAX_COLLECTION_INTERVAL_DAYS);
      ServerSettlementsStore.INSTANCE.setDirty();
   }

   public static float getTotalDailyTaxForSettlement(
         Settlement settlement,
         BuildingStore buildingStore,
         VillagerStore villagerStore) {

      Optional<Building> townHall = buildingStore.findTownHall(settlement.getSettlementId());
      if (townHall.isEmpty())
         return 0; // no town hall means the settlement does not pay any tax at all

      float dailyTax = 0;
      for (Building building : buildingStore.findForSettlement(settlement.getSettlementId()))
         dailyTax += getDailyTaxForBuilding(building, settlement.getState(), villagerStore);

      return dailyTax * getTownHallTaxMultiplier(townHall.get());
   }

   /** The tax that will have accrued by the next collection, including what has accrued so far */
   public static int getNextCollectionAmount(
         Settlement settlement,
         BuildingStore buildingStore,
         VillagerStore villagerStore) {

      SettlementState state = settlement.getState();
      long remainingAccrualDays = 0;
      if (state.getNextTaxAccrualDay() != SettlementState.NOT_SCHEDULED
            && state.getNextTaxCollectionDay() != SettlementState.NOT_SCHEDULED)
         remainingAccrualDays = Math.max(state.getNextTaxCollectionDay() - state.getNextTaxAccrualDay() + 1, 0);

      float dailyTax = getTotalDailyTaxForSettlement(settlement, buildingStore, villagerStore);
      return state.getTotalAccruedTax() + Math.round(dailyTax * remainingAccrualDays);
   }

   public static float getDailyTaxForBuilding(Building building, SettlementState state, VillagerStore villagerStore) {
      // currently, only family residences will pay tax
      if (!building.getBuildingType().isFamilyResidence())
         return 0;

      float dailyTax = 0;
      for (VillagerInfo resident : villagerStore.getOccupants(building.getBuildingId()))
         dailyTax +=
               getBaseDailyTaxForResident(resident) * state.getTaxRate(resident.getSocialClass()).rateMultiplier();

      return dailyTax;
   }

   public static int getBaseDailyTaxForResident(VillagerInfo resident) {
      if (resident.isChild())
         return 0;

      if (resident.getOccupation().is(VillagerOccupations.UNEMPLOYED)
            || resident.getOccupation().is(VillagerOccupations.SOLDIER))
         return 0;

      return getDailyTaxForResidentSocialClass(resident.getSocialClass());
   }

   public static int getDailyTaxForResidentSocialClass(int socialClass) {

      return switch (socialClass) {
      case 1 -> 2;
      case 2 -> 4;
      case 3 -> 6;
      default -> 0;
      };
   }

   public static float getTownHallTaxMultiplier(Building townHall) {
      // potentially add a town hall option to control tax rate later
      return 1;
   }

   public static Notification taxCollected(Settlement settlement, int amount) {

      Component headline = Component.translatable("notification.tax.taxes_collected");

      Component detail =
            Component.translatable(
                  "notification.tax.taxes_collected.detail",
                  settlement.getDisplayName(),
                  CurrencyItem.amountTranslation(amount).withColor(Colors.COIN));

      return Notification.builder()
            .type("taxes_collected")
            .settlementId(settlement.getSettlementId())
            .channel(NotificationChannel.MESSAGE_TOP_LEFT)
            .receiver(Receiver.ADMINISTRATION)
            .severity(Severity.POSITIVE)
            .headline(headline)
            .expireAfter(Duration.of(10, ChronoUnit.MINUTES))
            .detail(detail)
            .icon(new ItemStack(ItemRegistry.COIN_STACK.get()))
            .build();
   }
}
