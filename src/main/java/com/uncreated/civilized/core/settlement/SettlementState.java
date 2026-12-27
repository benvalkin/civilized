package com.uncreated.civilized.core.settlement;

import com.uncreated.civilized.core.settlement.gameevents.ScheduledGameEventsStore;
import com.uncreated.civilized.core.settlement.tax.TaxRate;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.nbt.CompoundTag;

@Getter
@Setter
public class SettlementState {

   public static final long NOT_SCHEDULED = -1;

   private static final String FIELD_NEXT_TAX_ACCRUAL_DAY = "next_tax_accrual_day";
   private static final String FIELD_NEXT_TAX_COLLECTION_DAY = "next_tax_collection_day";
   private static final String FIELD_TOTAL_ACCRUED_TAX = "total_accrued_tax";
   private static final String FIELD_LAST_FESTIVAL_TIME = "last_festival_time";
   private static final String FIELD_FESTIVALS_HELD_COUNT = "festivals_held_count";
   private static final String FIELD_FESTIVAL_START_TIME = "festival_start_time";
   private static final String FIELD_TAX_RATES = "tax_rates";
   private static final String FIELD_SCHEDULED_GAME_EVENTS = "scheduled_events";

   private long nextTaxAccrualDay = NOT_SCHEDULED;
   private long nextTaxCollectionDay = NOT_SCHEDULED;
   private int totalAccruedTax = 0;
   private long lastFestivalDay = NOT_SCHEDULED;
   private int festivalsHeldCount = 0;
   private long festivalStartTime = NOT_SCHEDULED;
   @Getter(AccessLevel.NONE)
   @Setter(AccessLevel.NONE)
   private TaxRate[] taxRates = {TaxRate.NONE, TaxRate.MODERATE, TaxRate.MODERATE};
   private ScheduledGameEventsStore eventsStore = new ScheduledGameEventsStore();

   public TaxRate getTaxRate(int socialClass) {
      return taxRates[Math.clamp(socialClass, 1, VillagerInfo.MAX_SOCIAL_CLASS_LEVEL) - 1];
   }

   public void setTaxRate(int socialClass, TaxRate taxRate) {
      taxRates[Math.clamp(socialClass, 1, VillagerInfo.MAX_SOCIAL_CLASS_LEVEL) - 1] = taxRate;
   }

   public CompoundTag toNbt() {
      CompoundTag tag = new CompoundTag();
      tag.putLong(FIELD_NEXT_TAX_ACCRUAL_DAY, nextTaxAccrualDay);
      tag.putLong(FIELD_NEXT_TAX_COLLECTION_DAY, nextTaxCollectionDay);
      tag.putInt(FIELD_TOTAL_ACCRUED_TAX, totalAccruedTax);
      tag.putLong(FIELD_LAST_FESTIVAL_TIME, lastFestivalDay);
      tag.putInt(FIELD_FESTIVALS_HELD_COUNT, festivalsHeldCount);
      tag.putLong(FIELD_FESTIVAL_START_TIME, festivalStartTime);
      CompoundTag taxRatesTag = new CompoundTag();
      for (int socialClass = 1; socialClass <= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL; socialClass++)
         taxRatesTag.putString(String.valueOf(socialClass), getTaxRate(socialClass).name());
      tag.put(FIELD_TAX_RATES, taxRatesTag);
      tag.put(FIELD_SCHEDULED_GAME_EVENTS, eventsStore.toNbt());
      return tag;
   }

   public static SettlementState fromNbt(CompoundTag tag) {
      SettlementState data = new SettlementState();
      if (tag.contains(FIELD_NEXT_TAX_ACCRUAL_DAY))
         data.nextTaxAccrualDay = tag.getLongOr(FIELD_NEXT_TAX_ACCRUAL_DAY, 0L);
      if (tag.contains(FIELD_NEXT_TAX_COLLECTION_DAY))
         data.nextTaxCollectionDay = tag.getLongOr(FIELD_NEXT_TAX_COLLECTION_DAY, 0L);
      if (tag.contains(FIELD_TOTAL_ACCRUED_TAX))
         data.totalAccruedTax = tag.getIntOr(FIELD_TOTAL_ACCRUED_TAX, 0);
      if (tag.contains(FIELD_LAST_FESTIVAL_TIME))
         data.lastFestivalDay = tag.getLongOr(FIELD_LAST_FESTIVAL_TIME, 0L);
      if (tag.contains(FIELD_FESTIVALS_HELD_COUNT))
         data.festivalsHeldCount = tag.getIntOr(FIELD_FESTIVALS_HELD_COUNT, 0);
      if (tag.contains(FIELD_FESTIVAL_START_TIME))
         data.festivalStartTime = tag.getLongOr(FIELD_FESTIVAL_START_TIME, 0L);
      CompoundTag taxRatesTag = tag.getCompoundOrEmpty(FIELD_TAX_RATES);
      for (int socialClass = 1; socialClass <= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL; socialClass++) {
         String key = String.valueOf(socialClass);
         if (taxRatesTag.contains(key))
            data.setTaxRate(socialClass, TaxRate.valueOf(taxRatesTag.getStringOr(key, "")));
      }
      data.eventsStore = ScheduledGameEventsStore.fromNbt(tag.getCompoundOrEmpty(FIELD_SCHEDULED_GAME_EVENTS));
      return data;
   }
}
