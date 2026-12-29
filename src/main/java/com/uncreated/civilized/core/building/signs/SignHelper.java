package com.uncreated.civilized.core.building.signs;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingStore;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.settlement.SettlementsStore;
import com.uncreated.civilized.core.villagerinfo.Gender;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerStore;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;

public class SignHelper {

   public static final String MARKER_TAG = "#building";

   public static SignText createSpecialSignText() {
      return createSignText(Component.literal(MARKER_TAG), Component.empty(), Component.empty(), Component.empty());
   }

   private static SignText createSignText(Component... lines) {
      return new SignText(List.of(lines), List.of(lines), DyeColor.BLACK, false);
   }

   public static SignText getFrontText(SignBlockEntity sign) {
      return sign.getText(SignTextSlot.FRONT);
   }

   public static void clearFrontText(SignBlockEntity sign) {
      sign.setText(SignText.EMPTY, SignTextSlot.FRONT);
   }

   public static void serverTriggerBuildingSignUpdate(SignBlockEntity entity) {
      entity.setText(createSpecialSignText(), SignTextSlot.FRONT);
   }

   public static boolean signTextHasSpecialTag(SignText signText) {

      int blankCount = 0;
      boolean specialTagFound = false;
      for (Component component : signText.getMessages(false)) {
         if (component.getString().isBlank())
            blankCount++;
         if (component.getString().equals(MARKER_TAG))
            specialTagFound = true;
      }

      return specialTagFound && blankCount == 3;
   }

   public static boolean signIsBlank(SignText signText) {
      for (Component component : signText.getMessages(false)) {
         if (!component.getString().isBlank())
            return false;
      }
      return true;
   }

   public static SignText getBuildingSignText(
         Building building,
         BuildingStore buildingStore,
         VillagerStore villagerStore,
         SettlementsStore settlementsStore) {
      return createSignText(getSignTextComponents(building, buildingStore, villagerStore, settlementsStore));
   }

   private static Component[] getSignTextComponents(
         Building building,
         BuildingStore buildingStore,
         VillagerStore villagerStore,
         SettlementsStore settlementsStore) {
      if (building.getBuildingType().is(BuildingTypes.TOWN_HALL)) {
         Settlement settlement = settlementsStore.get(building.getSettlementId());
         Set<VillagerInfo> citizens = villagerStore.getCitizens(settlement.getSettlementId());
         return new Component[] { building.getBuildingType().shortName(),
               settlement.displayNameTranslation().withStyle(ChatFormatting.ITALIC),
               Component.translatable("menu.building.info.town_hall.population.count", citizens.size()),
               Component.empty() };
      } else if (building.getBuildingType().is(BuildingTypes.INN)) {
         List<VillagerInfo> visitors = BuildingUtil.getVisitors(building, villagerStore);
         return new Component[] { building.getBuildingType().shortName(),
               Component.translatable("menu.building.inn.visitors.count", visitors.size()), Component.empty(),
               Component.empty() };
      } else if (building.getBuildingType().isWorkerResidence()) {
         List<VillagerInfo> residents = BuildingUtil.getOccupants(building, villagerStore);
         List<VillagerInfo> workers = BuildingUtil.getWorkers(building, villagerStore);

         if (building.getBuildingType().isMilitary()) {
            return new Component[] { building.getBuildingType().shortName(), Component.empty(),
                  Component.translatable(
                        "menu.building.occupants.assigned_soldiers.heading",
                        workers.size(),
                        building.getMaxWorkers()),
                  Component.empty() };
         } else {
            return new Component[] { building.getBuildingType().shortName(), getFamilyName(residents),
                  Component
                        .translatable("menu.building.worksite.workers.count", workers.size(), building.getMaxWorkers()),
                  Component.translatable("menu.building.residence.residents.count", residents.size()) };
         }
      } else if (building.getBuildingType().isFamilyResidence()) {
         List<VillagerInfo> residents = BuildingUtil.getOccupants(building, villagerStore);
         return new Component[] { building.getBuildingType().shortName(), getFamilyName(residents),
               Component.translatable("menu.building.residence.residents.count", residents.size()),
               Component.empty() };
      } else if (building.getBuildingType().isWorksite()) {
         List<VillagerInfo> workers = BuildingUtil.getWorkers(building, villagerStore);
         return new Component[] { building.getBuildingType().shortName(),
               Component.translatable("menu.building.worksite.workers.count", workers.size(), building.getMaxWorkers()),
               Component.empty(), Component.empty() };
      }
      return new Component[] { building.getBuildingType().translation(), Component.empty(), Component.empty(),
            Component.empty() };
   }

   private static Component getFamilyName(List<VillagerInfo> residents) {
      Optional<VillagerInfo> owner = residents.stream().filter(v -> v.getGender() == Gender.MALE).findFirst();
      if (owner.isEmpty())
         owner = residents.stream().findFirst();

      String lastName = owner.map(VillagerInfo::getLastName).orElse("");
      return Component.literal(lastName).withStyle(ChatFormatting.ITALIC);
   }
}
