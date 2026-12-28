package com.uncreated.civilized.core.building;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.bounds.detection.BuildingDetectionType;
import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.building.entity.behaviour.BuildingBehaviour;
import com.uncreated.civilized.core.building.production.bills.ProductionType;
import com.uncreated.civilized.core.building.state.BuildingState;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupation;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import com.uncreated.civilized.ui.style.Colors;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.Animal;

@Getter
@Accessors(fluent = true)
@Builder(builderMethodName = "internalBuilder")
public class BuildingType {
   private final Identifier resourceLocation;
   private final boolean isWorkerResidence;
   private final boolean isFamilyResidence;
   private final boolean isWorksite;
   private final boolean isMilitary;
   private final boolean isFoodVendor;
   @Nullable
   private final Integer maxRecreationVisitors;
   @Nullable
   private final Class<? extends Animal> animalFarmMobType;
   private final boolean shouldSlaughterAnimals;
   @Builder.Default
   private final Function<Building, BuildingState> createState = BuildingState::new;
   @Builder.Default
   private final Function<LoadedBuilding, BuildingBehaviour> createBehaviour = BuildingBehaviour::new;
   @Builder.Default
   private final List<ProductionType> supportedProductionTypes = List.of();
   @Builder.Default
   private final Supplier<Set<BuildingType>> maySupplyFrom = Set::of;
   @Builder.Default
   private final boolean fuelSupplier = false;
   @Builder.Default
   private final BuildingDetectionType detectionType = BuildingDetectionType.ROOMS;
   @Builder.Default
   private final Function<Building, Integer> getMaxWorkers = b -> 1;
   @Getter(AccessLevel.NONE)
   @Builder.Default
   private final Supplier<VillagerOccupation> occupation = () -> VillagerOccupations.UNEMPLOYED;
   @Builder.Default
   private final WorkShift defaultWorkshift = WorkShift.MORNING;

   public static BuildingTypeBuilder builder(Identifier key) {
      return internalBuilder().resourceLocation(key);
   }

   public VillagerOccupation occupation() {
      return occupation.get();
   }

   public boolean isWorkBuilding() {
      return occupation().isValidWorksite(this);
   }

   public String name() {
      return resourceLocation.getPath();
   }

   public boolean is(BuildingType other) {
      return this.equals(other);
   }

   public boolean isArtisanHouse() {
      return !supportedProductionTypes.isEmpty();
   }

   public boolean isAnimalFarm() {
      return animalFarmMobType != null;
   }

   public String translationKey() {
      return resourceLocation.getNamespace() + ".building." + resourceLocation.getPath();
   }

   public MutableComponent translation() {
      return Component.translatableWithFallback(translationKey(), resourceLocation.getPath().replace("_", " "))
            .withColor(Colors.BUILDING_LIGHT);
   }

   public MutableComponent translationDark() {
      return Component.translatableWithFallback(translationKey(), resourceLocation.getPath().replace("_", " "))
            .withColor(Colors.BUILDING_DARK);
   }

   public MutableComponent shortName() {
      return Component
            .translatableWithFallback(
                  resourceLocation.getNamespace() + ".building.short_name." + resourceLocation.getPath(),
                  resourceLocation.getPath().replace("_", " "))
            .withColor(Colors.BUILDING_LIGHT);
   }

   @Override
   public boolean equals(Object o) {
      if (o == null || getClass() != o.getClass())
         return false;
      BuildingType that = (BuildingType) o;
      return Objects.equals(resourceLocation, that.resourceLocation);
   }

   @Override
   public int hashCode() {
      return Objects.hashCode(resourceLocation);
   }

   @Override
   public String toString() {
      return resourceLocation.toString();
   }
}
