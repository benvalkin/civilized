package com.uncreated.civilized.networking.packets;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.production.bills.ItemFilter;
import com.uncreated.civilized.core.building.production.bills.ItemFilters;
import com.uncreated.civilized.core.building.production.bills.ProductionType;
import com.uncreated.civilized.core.building.state.artisan.ArtisanHouseState;
import com.uncreated.civilized.core.settlement.permission.ServerSettlementPermissionStore;
import com.uncreated.civilized.ui.menu.building.BuildingMenu;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

// todo: probably doesn't need to be it's own class

/**
 * The checks shared by the packets that edit a production bill from the building screen. The client is never trusted,
 * so every packet is checked against what the server knows before anything is looked up or saved.
 */
final class ProductionBillEditValidation {

   private ProductionBillEditValidation() {
   }

   record EditableArtisanHouse(Building building, ArtisanHouseState state) {
   }

   static Optional<EditableArtisanHouse> findArtisanHouse(UUID buildingId, IPayloadContext context) {

      Optional<Building> building = ServerBuildingsStore.INSTANCE.find(buildingId);
      if (building.isEmpty())
         return Optional.empty();

      if (!(context.player().containerMenu instanceof BuildingMenu buildingMenu)
            || !buildingMenu.getBuilding().getBuildingId().equals(buildingId))
         return Optional.empty();

      if (!(building.get().getState() instanceof ArtisanHouseState artisanHouseState))
         return Optional.empty();

      return Optional.of(new EditableArtisanHouse(building.get(), artisanHouseState));
   }

   static Optional<EditableArtisanHouse> findArtisanHouse(
         UUID buildingId,
         ProductionType productionType,
         IPayloadContext context) {

      if (productionType == null)
         return Optional.empty();

      return findArtisanHouse(buildingId, context)
            .filter(house -> house.state().tryGetProductionBills(productionType).isPresent());
   }

   static Optional<EditableArtisanHouse> findArtisanHouseForRecipeValidation(
         UUID buildingId,
         ProductionType productionType,
         List<ItemStack> inputs,
         IPayloadContext context) {

      return findArtisanHouse(buildingId, productionType, context)
            .filter(house -> inputs.size() == productionType.inputSlotCount());
   }

   public static boolean checkEditProductionBillPermissions(Player player, Building building) {
      if (!ServerSettlementPermissionStore.INSTANCE.getOrCreate(building.getSettlementId())
            .hasEditBuildingPermission(player.getUUID())) {
         player.sendSystemMessage(
               Component.literal(
                     "Could not save production bill - you are not allowed to edit production bills in this settlement.")
                     .withColor(Colors.VALIDATION_ERROR));
         return false;
      }
      return true;
   }

   static ItemFilters sanitized(ItemFilters filters) {
      return new ItemFilters(filters.getFilters().stream().map(ItemFilter::sanitized).collect(Collectors.toList()));
   }

   /** One of each input, since a bill only records which item goes in each slot. */
   static List<ItemStack> singleItems(List<ItemStack> inputs) {
      return inputs.stream().map(stack -> stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1)).toList();
   }
}
