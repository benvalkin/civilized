package com.uncreated.civilized.core.building;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import com.uncreated.civilized.CivilizedMod;
import com.uncreated.civilized.core.building.bounds.detection.BuildingDetectionType;
import com.uncreated.civilized.core.building.entity.behaviour.ArtisanHouseBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.FamilyHomeBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.InnBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.production.bills.ProductionTypes;
import com.uncreated.civilized.core.building.state.ChurchState;
import com.uncreated.civilized.core.building.state.CropFarmState;
import com.uncreated.civilized.core.building.state.GroveState;
import com.uncreated.civilized.core.building.state.animalfarm.BeeFarmState;
import com.uncreated.civilized.core.building.state.animalfarm.ChickenFarmState;
import com.uncreated.civilized.core.building.state.animalfarm.CowFarmState;
import com.uncreated.civilized.core.building.state.animalfarm.PigFarmState;
import com.uncreated.civilized.core.building.state.animalfarm.SheepFarmState;
import com.uncreated.civilized.core.building.state.artisan.ArmorerHouseState;
import com.uncreated.civilized.core.building.state.artisan.ArtistHouseState;
import com.uncreated.civilized.core.building.state.artisan.BakeryState;
import com.uncreated.civilized.core.building.state.artisan.BlacksmithHouseState;
import com.uncreated.civilized.core.building.state.artisan.ButcheryState;
import com.uncreated.civilized.core.building.state.artisan.CarpenterHouseState;
import com.uncreated.civilized.core.building.state.artisan.CartographerHouseState;
import com.uncreated.civilized.core.building.state.artisan.FletcherHouseState;
import com.uncreated.civilized.core.building.state.artisan.LeatherworkerHouseState;
import com.uncreated.civilized.core.building.state.artisan.MasonHouseState;
import com.uncreated.civilized.core.building.state.artisan.ToolsmithHouseState;
import com.uncreated.civilized.core.building.state.artisan.WeaponsmithHouseState;
import com.uncreated.civilized.core.building.state.artisan.WeaverHouseState;
import com.uncreated.civilized.core.building.state.artisan.WoodcutterHouseState;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

@EventBusSubscriber(modid = CivilizedMod.CIVILIZED_MOD_ID)
public class BuildingTypes {

   private static final ResourceKey<Registry<BuildingType>> BUILDING_TYPES_KEY =
         ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "building_types"));
   private static final Registry<BuildingType> BUILDING_TYPES_INTERNAL =
         new RegistryBuilder<>(BUILDING_TYPES_KEY).create();

   public static final DeferredRegister<BuildingType> BUILDING_TYPES =
         DeferredRegister.create(BUILDING_TYPES_INTERNAL, CIVILIZED_MOD_ID);

   private static final List<BuildingType> ALL = new ArrayList<>();

   private static BuildingType declare(BuildingType buildingType) {
      ALL.add(buildingType);
      return buildingType;
   }

   public static List<BuildingType> all() {
      return Collections.unmodifiableList(ALL);
   }

   public static Identifier createResourceKey(String buildingTypeName) {
      return Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, buildingTypeName);
   }

   private static void registerBuildingType(
         RegisterEvent.RegisterHelper<BuildingType> registry,
         BuildingType buildingType) {
      registry.register(buildingType.resourceLocation(), buildingType);
   }

   public static BuildingType getFromResourceLocation(Identifier resourceLocation) {
      return BUILDING_TYPES.getRegistry().get().getValue(resourceLocation);
   }

   @SubscribeEvent
   private static void registerRegistry(NewRegistryEvent event) {
      event.register(BUILDING_TYPES_INTERNAL);
   }

   @SubscribeEvent
   private static void registerTypes(RegisterEvent event) {
      event.register(
            BUILDING_TYPES_KEY,
            registry -> ALL.forEach(buildingType -> registerBuildingType(registry, buildingType)));
   }

   public static BuildingType TOWN_HALL = declare(BuildingType.builder(createResourceKey("town_hall")).build());
   public static BuildingType INN =
         declare(
               BuildingType.builder(createResourceKey("inn"))
                     .isWorkerResidence(true)
                     .createBehaviour(InnBehaviour::new)
                     .build());
   public static BuildingType TOWN_SQUARE =
         declare(
               BuildingType.builder(createResourceKey("town_square"))
                     .detectionType(BuildingDetectionType.MANUAL_DRAG)
                     .maxRecreationVisitors(10)
                     .build());
   public static BuildingType STOREHOUSE = declare(BuildingType.builder(createResourceKey("storehouse")).build());
   public static BuildingType CHURCH =
         declare(
               BuildingType.builder(createResourceKey("church"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .createState(ChurchState::new)
                     .createBehaviour(ChurchBehaviour::new)
                     .occupation(() -> VillagerOccupations.PRIEST)
                     .defaultWorkshift(WorkShift.MORNING)
                     .build());
   public static BuildingType TOWN_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("town_house"))
                     .isFamilyResidence(true)
                     .createBehaviour(FamilyHomeBehaviour::new)
                     .build());
   public static BuildingType GUARD_POST =
         declare(
               BuildingType.builder(createResourceKey("guard_post"))
                     .isWorkerResidence(true)
                     .isMilitary(true)
                     .occupation(() -> VillagerOccupations.SOLDIER)
                     .defaultWorkshift(WorkShift.NIGHT)
                     .build());
   public static BuildingType BARRACKS =
         declare(
               BuildingType.builder(createResourceKey("barracks"))
                     .isWorkerResidence(true)
                     .isMilitary(true)
                     .getMaxWorkers(b -> {
                        if (b.getUpgradeLevel() <= 1)
                           return 5;
                        if (b.getUpgradeLevel() == 2)
                           return 8;
                        return 10;
                     })
                     .occupation(() -> VillagerOccupations.SOLDIER)
                     .defaultWorkshift(WorkShift.MORNING)
                     .build());
   public static BuildingType MILITARY_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("military_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .createBehaviour(FamilyHomeBehaviour::new)
                     .occupation(() -> VillagerOccupations.SOLDIER)
                     .build());
   public static BuildingType TAVERN =
         declare(
               BuildingType.builder(createResourceKey("tavern"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .createBehaviour(FamilyHomeBehaviour::new)
                     .isFoodVendor(true)
                     .maxRecreationVisitors(12)
                     .occupation(() -> VillagerOccupations.TAVERN_KEEPER)
                     .defaultWorkshift(WorkShift.AFTERNOON)
                     .build());
   public static BuildingType FARMER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("farmer_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .createBehaviour(FamilyHomeBehaviour::new)
                     .occupation(() -> VillagerOccupations.FARMER)
                     .build());
   public static BuildingType WOODCUTTER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("woodcutter_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.SMELTING))
                     .createState(WoodcutterHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.WOODCUTTER)
                     .fuelSupplier(true)
                     .build());
   public static BuildingType MINER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("miner_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .createBehaviour(FamilyHomeBehaviour::new)
                     .occupation(() -> VillagerOccupations.MINER)
                     .fuelSupplier(true)
                     .build());

   public static BuildingType STONECUTTER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("stonecutter_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .createBehaviour(FamilyHomeBehaviour::new)
                     .occupation(() -> VillagerOccupations.STONECUTTER)
                     .build());

   public static BuildingType RANCHER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("rancher_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .createBehaviour(FamilyHomeBehaviour::new)
                     .occupation(() -> VillagerOccupations.RANCHER)
                     .build());

   public static BuildingType FISHERMAN_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("fisherman_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .createBehaviour(FamilyHomeBehaviour::new)
                     .occupation(() -> VillagerOccupations.FISHERMAN)
                     .build());
   public static BuildingType BEEKEEPER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("beekeeper_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .createBehaviour(FamilyHomeBehaviour::new)
                     .occupation(() -> VillagerOccupations.BEEKEEPER)
                     .build());

   public static BuildingType BAKER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("baker_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING, ProductionTypes.SMELTING))
                     .createState(BakeryState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.BAKER)
                     .maySupplyFrom(() -> Set.of(FARMER_HOUSE, RANCHER_HOUSE))
                     .build());

   public static BuildingType BUTCHER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("butcher_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING, ProductionTypes.SMOKING))
                     .createState(ButcheryState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.BUTCHER)
                     .maySupplyFrom(() -> Set.of(FARMER_HOUSE, RANCHER_HOUSE))
                     .build());

   public static BuildingType BLACKSMITH_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("blacksmith_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING, ProductionTypes.BLASTING))
                     .createState(BlacksmithHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.BLACKSMITH)
                     .maySupplyFrom(() -> Set.of(MINER_HOUSE))
                     .build());

   public static BuildingType MASON_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("mason_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING, ProductionTypes.SMELTING))
                     .createState(MasonHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.MASON)
                     .maySupplyFrom(() -> Set.of(STONECUTTER_HOUSE, MINER_HOUSE))
                     .build());

   public static BuildingType CARPENTER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("carpenter_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING))
                     .createState(CarpenterHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.CARPENTER)
                     .maySupplyFrom(() -> Set.of(WOODCUTTER_HOUSE))
                     .build());

   public static BuildingType TOOLSMITH_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("toolsmith_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING))
                     .createState(ToolsmithHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.TOOLSMITH)
                     .maySupplyFrom(() -> Set.of(BLACKSMITH_HOUSE, STONECUTTER_HOUSE, CARPENTER_HOUSE))
                     .build());

   public static BuildingType WEAPONSMITH_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("weaponsmith_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING))
                     .createState(WeaponsmithHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.WEAPONSMITH)
                     .maySupplyFrom(() -> Set.of(BLACKSMITH_HOUSE, CARPENTER_HOUSE))
                     .build());

   public static BuildingType ARMORER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("armorer_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING))
                     .createState(ArmorerHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.ARMORER)
                     .maySupplyFrom(() -> Set.of(BLACKSMITH_HOUSE, CARPENTER_HOUSE))
                     .build());

   public static BuildingType LEATHERWORKER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("leatherworker_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING))
                     .createState(LeatherworkerHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.LEATHERWORKER)
                     .maySupplyFrom(() -> Set.of(RANCHER_HOUSE))
                     .build());

   public static BuildingType WEAVER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("weaver_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING))
                     .createState(WeaverHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.WEAVER)
                     .maySupplyFrom(() -> Set.of(RANCHER_HOUSE))
                     .build());

   public static BuildingType FLETCHER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("fletcher_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING))
                     .createState(FletcherHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.FLETCHER)
                     .maySupplyFrom(() -> Set.of(RANCHER_HOUSE, STONECUTTER_HOUSE, CARPENTER_HOUSE))
                     .build());

   public static BuildingType CARTOGRAPHER_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("cartographer_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING))
                     .createState(CartographerHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.CARTOGRAPHER)
                     .maySupplyFrom(() -> Set.of(FARMER_HOUSE))
                     .build());

   public static BuildingType ARTIST_HOUSE =
         declare(
               BuildingType.builder(createResourceKey("artist_house"))
                     .isWorkerResidence(true)
                     .isFamilyResidence(true)
                     .supportedProductionTypes(List.of(ProductionTypes.CRAFTING))
                     .createState(ArtistHouseState::new)
                     .createBehaviour(ArtisanHouseBehaviour::new)
                     .occupation(() -> VillagerOccupations.ARTIST)
                     .maySupplyFrom(() -> Set.of(RANCHER_HOUSE, CARPENTER_HOUSE))
                     .build());

   public static BuildingType CROP_FARM =
         declare(
               BuildingType.builder(createResourceKey("crop_farm"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.MANUAL_DRAG)
                     .createState(CropFarmState::new)
                     .occupation(() -> VillagerOccupations.FARMER)
                     .build());

   public static BuildingType COW_FARM =
         declare(
               BuildingType.builder(createResourceKey("cow_farm"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.PEN)
                     .animalFarmMobType(Cow.class)
                     .shouldSlaughterAnimals(true)
                     .createState(CowFarmState::new)
                     .occupation(() -> VillagerOccupations.RANCHER)
                     .build());

   public static BuildingType SHEEP_FARM =
         declare(
               BuildingType.builder(createResourceKey("sheep_farm"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.PEN)
                     .animalFarmMobType(Sheep.class)
                     .shouldSlaughterAnimals(true)
                     .createState(SheepFarmState::new)
                     .occupation(() -> VillagerOccupations.RANCHER)
                     .build());

   public static BuildingType PIG_FARM =
         declare(
               BuildingType.builder(createResourceKey("pig_farm"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.PEN)
                     .animalFarmMobType(Pig.class)
                     .shouldSlaughterAnimals(true)
                     .createState(PigFarmState::new)
                     .occupation(() -> VillagerOccupations.RANCHER)
                     .build());

   public static BuildingType CHICKEN_FARM =
         declare(
               BuildingType.builder(createResourceKey("chicken_farm"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.PEN)
                     .animalFarmMobType(Chicken.class)
                     .shouldSlaughterAnimals(true)
                     .createState(ChickenFarmState::new)
                     .occupation(() -> VillagerOccupations.RANCHER)
                     .build());

   public static BuildingType BEE_FARM =
         declare(
               BuildingType.builder(createResourceKey("bee_farm"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.MANUAL_DRAG)
                     .animalFarmMobType(Bee.class)
                     .createState(BeeFarmState::new)
                     .occupation(() -> VillagerOccupations.BEEKEEPER)
                     .build());
   public static BuildingType FISHING_SPOT =
         declare(
               BuildingType.builder(createResourceKey("fishing_spot"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.WATER)
                     .occupation(() -> VillagerOccupations.FISHERMAN)
                     .build());
   public static BuildingType MINE =
         declare(
               BuildingType.builder(createResourceKey("mine"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.MANUAL_DRAG)
                     .occupation(() -> VillagerOccupations.MINER)
                     .build());
   public static BuildingType QUARRY =
         declare(
               BuildingType.builder(createResourceKey("quarry"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.MANUAL_DRAG)
                     .occupation(() -> VillagerOccupations.STONECUTTER)
                     .build());
   public static BuildingType GROVE =
         declare(
               BuildingType.builder(createResourceKey("grove"))
                     .isWorksite(true)
                     .detectionType(BuildingDetectionType.MANUAL_DRAG)
                     .createState(GroveState::new)
                     .occupation(() -> VillagerOccupations.WOODCUTTER)
                     .build());
}
