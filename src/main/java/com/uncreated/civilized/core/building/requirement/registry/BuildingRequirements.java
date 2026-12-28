package com.uncreated.civilized.core.building.requirement.registry;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.uncreated.civilized.CivilizedMod;
import com.uncreated.civilized.core.building.BuildingType;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.bounds.detection.WaterDetector;
import com.uncreated.civilized.core.building.requirement.CurrencyRequirement;
import com.uncreated.civilized.core.building.requirement.EnclosedRoomRequirement;
import com.uncreated.civilized.core.building.requirement.FishingSiteWaterRequirement;
import com.uncreated.civilized.core.building.requirement.IBuildingRequirement;
import com.uncreated.civilized.core.building.requirement.PopulationRequirement;
import com.uncreated.civilized.core.building.requirement.SpaceRequirement;
import com.uncreated.civilized.core.building.requirement.SurfaceAreaRequirement;
import com.uncreated.civilized.core.building.requirement.TownHallLevelRequirement;
import com.uncreated.civilized.core.building.requirement.blockcount.specific.BedsPresentRequirement;
import com.uncreated.civilized.core.building.requirement.blockcount.specific.BeehivesPresentRequirement;
import com.uncreated.civilized.core.building.requirement.blockcount.specific.BlastFurnacesPresentRequirement;
import com.uncreated.civilized.core.building.requirement.blockcount.specific.ChestsPresentRequirement;
import com.uncreated.civilized.core.building.requirement.blockcount.specific.CraftingTablesPresentRequirement;
import com.uncreated.civilized.core.building.requirement.blockcount.specific.FurnacesPresentRequirement;
import com.uncreated.civilized.core.building.requirement.blockcount.specific.LecternRequirement;
import com.uncreated.civilized.core.building.requirement.blockcount.specific.SignsPresentRequirement;
import com.uncreated.civilized.core.building.requirement.blockcount.specific.SmokersPresentRequirement;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

@EventBusSubscriber(modid = CivilizedMod.CIVILIZED_MOD_ID)
public class BuildingRequirements {

   private static final ResourceKey<Registry<BuildingRequirementList>> BUILDING_REQUIREMENTS_KEY =
         ResourceKey
               .createRegistryKey(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "building_requirements"));
   private static final Registry<BuildingRequirementList> BUILDING_REQUIREMENTS_INTERNAL =
         new RegistryBuilder<>(BUILDING_REQUIREMENTS_KEY).create();

   public static final DeferredRegister<BuildingRequirementList> BUILDING_REQUIREMENTS =
         DeferredRegister.create(BUILDING_REQUIREMENTS_INTERNAL, CIVILIZED_MOD_ID);

   @SubscribeEvent
   private static void registerRegistries(NewRegistryEvent event) {
      event.register(BUILDING_REQUIREMENTS_INTERNAL);
   }

   @SubscribeEvent
   private static void registerRequirements(RegisterEvent event) {
      event.register(BUILDING_REQUIREMENTS_KEY, registry -> {

         registerStoreHouseLevel(registry, 6, 1, b -> {
         });
         registerStoreHouseLevel(registry, 10, 2, b -> {
            b.add(new TownHallLevelRequirement(2));
         });
         registerStoreHouseLevel(registry, 16, 3, b -> {
            b.add(new CurrencyRequirement(3));
         });

         registerRequirements(
               registry,
               BuildingRequirementList.forBuilding(BuildingTypes.INN, 1)
                     .add(new SpaceRequirement(22))
                     .add(new EnclosedRoomRequirement())
                     .add(new ChestsPresentRequirement(1, false))
                     .add(new BedsPresentRequirement(4, 4, false))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList.forBuilding(BuildingTypes.GUARD_POST, 1)
                     .add(new EnclosedRoomRequirement())
                     .add(new SpaceRequirement(2))
                     .add(new ChestsPresentRequirement(1, false))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         // civic
         registerTownHall(registry);

         // an open space for visitors to arrive in, so there are no walls or space requirements
         registerRequirements(
               registry,
               BuildingRequirementList.forBuilding(BuildingTypes.TOWN_SQUARE, 1)
                     .add(new SurfaceAreaRequirement(16 * 16, 32 * 32))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         // special residences
         registerRequirements(
               registry,
               BuildingRequirementList
                     .forBuilding(BuildingTypes.CHURCH, 1, BuildingLevelPerksTooltips::descriptionL1ChurchPerks)
                     .add(new SpaceRequirement(50))
                     .add(new EnclosedRoomRequirement())
                     .add(new ChestsPresentRequirement(1, false))
                     .add(new BedsPresentRequirement(1, false))
                     .add(new LecternRequirement(1, false))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList
                     .forBuilding(BuildingTypes.CHURCH, 2, BuildingLevelPerksTooltips::descriptionL2ChurchPerks)
                     .add(new SpaceRequirement(80))
                     .add(new EnclosedRoomRequirement())
                     .add(new ChestsPresentRequirement(1, false))
                     .add(new BedsPresentRequirement(2, false))
                     .add(new LecternRequirement(1, false))
                     .add(new SignsPresentRequirement(1, false))
                     .add(new CurrencyRequirement(300))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList
                     .forBuilding(BuildingTypes.CHURCH, 3, BuildingLevelPerksTooltips::descriptionL3ChurchPerks)
                     .add(new SpaceRequirement(120))
                     .add(new EnclosedRoomRequirement())
                     .add(new ChestsPresentRequirement(1, false))
                     .add(new BedsPresentRequirement(2, false))
                     .add(new LecternRequirement(1, false))
                     .add(new SignsPresentRequirement(1, false))
                     .add(new CurrencyRequirement(600))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList
                     .forBuilding(BuildingTypes.TAVERN, 1, BuildingLevelPerksTooltips::descriptionL1TavernPerks)
                     .add(new SpaceRequirement(50))
                     .add(new EnclosedRoomRequirement())
                     .add(new ChestsPresentRequirement(1, false))
                     .add(new BedsPresentRequirement(1, false))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList
                     .forBuilding(BuildingTypes.TAVERN, 2, BuildingLevelPerksTooltips::descriptionL2TavernPerks)
                     .add(new SpaceRequirement(80))
                     .add(new EnclosedRoomRequirement())
                     .add(new ChestsPresentRequirement(1, false))
                     .add(new BedsPresentRequirement(2, false))
                     .add(new SignsPresentRequirement(1, false))
                     .add(new CurrencyRequirement(300))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList
                     .forBuilding(BuildingTypes.TAVERN, 3, BuildingLevelPerksTooltips::descriptionL3TavernPerks)
                     .add(new SpaceRequirement(120))
                     .add(new EnclosedRoomRequirement())
                     .add(new ChestsPresentRequirement(1, false))
                     .add(new BedsPresentRequirement(2, false))
                     .add(new SignsPresentRequirement(1, false))
                     .add(new CurrencyRequirement(600))
                     .create());

         registerBarracks(registry);

         registerStandardHouse(BuildingTypes.TOWN_HOUSE, registry, b -> {
         });

         registerStandardHouse(BuildingTypes.MILITARY_HOUSE, registry, b -> {
         });

         // resource gatherer houses. Their work mostly happens at their worksites, so most don't need workstations
         registerStandardHouse(BuildingTypes.FARMER_HOUSE, registry, b -> {
         });

         registerStandardHouse(BuildingTypes.WOODCUTTER_HOUSE, registry, b -> {
            b.add(new FurnacesPresentRequirement(1, false)); // for making charcoal
         });

         registerStandardHouse(BuildingTypes.MINER_HOUSE, registry, b -> {
         });

         registerStandardHouse(BuildingTypes.STONECUTTER_HOUSE, registry, b -> {
         });

         registerStandardHouse(BuildingTypes.RANCHER_HOUSE, registry, b -> {
         });

         // artisan houses, which need a workstation for each kind of production they support
         registerStandardHouse(BuildingTypes.BAKER_HOUSE, registry, b -> {
            b.add(new CraftingTablesPresentRequirement(1, 1, false));
            b.add(new FurnacesPresentRequirement(1, false));
         });

         registerStandardHouse(BuildingTypes.BUTCHER_HOUSE, registry, b -> {
            b.add(new CraftingTablesPresentRequirement(1, 1, false));
            b.add(new SmokersPresentRequirement(1, 1, false));
         });

         registerStandardHouse(BuildingTypes.BLACKSMITH_HOUSE, registry, b -> {
            b.add(new CraftingTablesPresentRequirement(1, 1, false));
            b.add(new BlastFurnacesPresentRequirement(1, 1, false));
         });

         registerStandardHouse(BuildingTypes.MASON_HOUSE, registry, b -> {
            b.add(new CraftingTablesPresentRequirement(1, false));
            b.add(new FurnacesPresentRequirement(1, false));
         });

         for (BuildingType craftingOnlyHouse : List.of(
               BuildingTypes.CARPENTER_HOUSE,
               BuildingTypes.TOOLSMITH_HOUSE,
               BuildingTypes.WEAPONSMITH_HOUSE,
               BuildingTypes.ARMORER_HOUSE,
               BuildingTypes.LEATHERWORKER_HOUSE,
               BuildingTypes.WEAVER_HOUSE,
               BuildingTypes.FLETCHER_HOUSE,
               BuildingTypes.CARTOGRAPHER_HOUSE,
               BuildingTypes.ARTIST_HOUSE)) {
            registerStandardHouse(craftingOnlyHouse, registry, b -> {
               b.add(new CraftingTablesPresentRequirement(1, false));
            });
         }

         registerRequirements(
               registry,
               BuildingRequirementList.forBuilding(BuildingTypes.CROP_FARM, 1)
                     .add(new SurfaceAreaRequirement(6 * 6, 10 * 10))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList.forBuilding(BuildingTypes.GROVE, 1)
                     .add(new SurfaceAreaRequirement(6 * 6, 10 * 10))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         for (BuildingType animalPen : List.of(
               BuildingTypes.COW_FARM,
               BuildingTypes.SHEEP_FARM,
               BuildingTypes.PIG_FARM,
               BuildingTypes.CHICKEN_FARM)) {
            // measured on the rectangle around the pen, fences included, so L-shaped pens need a bit of extra room
            registerRequirements(
                  registry,
                  BuildingRequirementList.forBuilding(animalPen, 1)
                        .add(new SurfaceAreaRequirement(6 * 6, 12 * 12))
                        .add(new SignsPresentRequirement(1, false))
                        .create());
         }

         registerStandardHouse(BuildingTypes.BEEKEEPER_HOUSE, registry, b -> {
         });

         registerStandardHouse(BuildingTypes.FISHERMAN_HOUSE, registry, b -> {
         });

         registerRequirements(
               registry,
               BuildingRequirementList.forBuilding(BuildingTypes.FISHING_SPOT, 1)
                     .add(new FishingSiteWaterRequirement(
                                 WaterDetector.WATER_PATCH_SIZE,
                                 WaterDetector.WATER_PATCH_SIZE,
                                 WaterDetector.WATER_PATCH_DEPTH))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList.forBuilding(BuildingTypes.BEE_FARM, 1)
                     .add(new SurfaceAreaRequirement(3 * 3, 7 * 7))
                     .add(new BeehivesPresentRequirement(1, 4, false))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList.forBuilding(BuildingTypes.MINE, 1)
                     .add(new SurfaceAreaRequirement(6 * 6, 8 * 8))
                     .add(new SignsPresentRequirement(1, false))
                     .create());

         registerRequirements(
               registry,
               BuildingRequirementList.forBuilding(BuildingTypes.QUARRY, 1)
                     .add(new SurfaceAreaRequirement(6 * 6, 8 * 8))
                     .add(new SignsPresentRequirement(1, false))
                     .create());
      });
   }

   private static void registerBarracks(RegisterEvent.RegisterHelper<BuildingRequirementList> registry) {
      registerRequirements(
            registry,
            BuildingRequirementList.forBuilding(BuildingTypes.BARRACKS, 1)
                  .add(new SpaceRequirement(40))
                  .add(new EnclosedRoomRequirement())
                  .add(new ChestsPresentRequirement(2, false))
                  .add(new BedsPresentRequirement(5, 5, false))
                  .add(new SignsPresentRequirement(1, false))
                  .add(new CurrencyRequirement(200))
                  .create());

      registerRequirements(
            registry,
            BuildingRequirementList.forBuilding(BuildingTypes.BARRACKS, 2)
                  .add(new SpaceRequirement(50))
                  .add(new EnclosedRoomRequirement())
                  .add(new ChestsPresentRequirement(2, false))
                  .add(new BedsPresentRequirement(8, 8, false))
                  .add(new SignsPresentRequirement(1, false))
                  .add(new CurrencyRequirement(400))
                  .create());

      registerRequirements(
            registry,
            BuildingRequirementList.forBuilding(BuildingTypes.BARRACKS, 3)
                  .add(new SpaceRequirement(60))
                  .add(new EnclosedRoomRequirement())
                  .add(new ChestsPresentRequirement(2, false))
                  .add(new BedsPresentRequirement(12, 12, false))
                  .add(new SignsPresentRequirement(1, false))
                  .add(new CurrencyRequirement(800))
                  .create());
   }

   private static void registerTownHall(RegisterEvent.RegisterHelper<BuildingRequirementList> registry) {
      registerRequirements(
            registry,
            BuildingRequirementList
                  .forBuilding(BuildingTypes.TOWN_HALL, 1, BuildingLevelPerksTooltips::descriptionL1TownHallPerks)
                  .add(new SpaceRequirement(50))
                  .add(new EnclosedRoomRequirement())
                  .add(new ChestsPresentRequirement(2, false))
                  .add(new SignsPresentRequirement(1, false))
                  .create());

      registerRequirements(
            registry,
            BuildingRequirementList
                  .forBuilding(BuildingTypes.TOWN_HALL, 2, BuildingLevelPerksTooltips::descriptionL2TownHallPerks)
                  .add(new SpaceRequirement(100))
                  .add(new EnclosedRoomRequirement())
                  .add(new ChestsPresentRequirement(2, false))
                  .add(new SignsPresentRequirement(1, false))
                  .add(new PopulationRequirement(16))
                  .add(new CurrencyRequirement(600))
                  .create());

      registerRequirements(
            registry,
            BuildingRequirementList
                  .forBuilding(BuildingTypes.TOWN_HALL, 3, BuildingLevelPerksTooltips::descriptionL3TownHallPerks)
                  .add(new SpaceRequirement(150))
                  .add(new EnclosedRoomRequirement())
                  .add(new ChestsPresentRequirement(2, false))
                  .add(new SignsPresentRequirement(1, false))
                  .add(new PopulationRequirement(28))
                  .add(new CurrencyRequirement(1000))
                  .create());
   }

   public static BuildingRequirementList.BuildingRequirementListBuilder standardHouseL1(BuildingType buildingType) {
      return BuildingRequirementList.forBuilding(buildingType, 1)
            .add(new EnclosedRoomRequirement())
            .add(new SpaceRequirement(15))
            .add(new ChestsPresentRequirement(1, false))
            .add(new BedsPresentRequirement(1, false))
            .add(new SignsPresentRequirement(1, false));
   }

   public static BuildingRequirementList.BuildingRequirementListBuilder standardHouseL2(BuildingType buildingType) {
      Supplier<Component> perksTooltip =
            buildingType.isWorkBuilding() ? BuildingLevelPerksTooltips::descriptionL2WorkerHousePerks
                  : BuildingLevelPerksTooltips::descriptionL2GenericHousePerks;
      return BuildingRequirementList.forBuilding(buildingType, 2, perksTooltip)
            .add(new SpaceRequirement(30))
            .add(new EnclosedRoomRequirement())
            .add(new ChestsPresentRequirement(1, false))
            .add(new BedsPresentRequirement(2, false))
            .add(new SignsPresentRequirement(1, false))
            .add(new CurrencyRequirement(300));
   }

   public static BuildingRequirementList.BuildingRequirementListBuilder standardHouseL3(BuildingType buildingType) {
      Supplier<Component> perksTooltip =
            buildingType.isWorkBuilding() ? BuildingLevelPerksTooltips::descriptionL3WorkerHousePerks
                  : BuildingLevelPerksTooltips::descriptionL3GenericHousePerks;
      return BuildingRequirementList.forBuilding(buildingType, 3, perksTooltip)
            .add(new SpaceRequirement(50))
            .add(new EnclosedRoomRequirement())
            .add(new ChestsPresentRequirement(1, false))
            .add(new BedsPresentRequirement(2, false))
            .add(new SignsPresentRequirement(1, false))
            .add(new CurrencyRequirement(600));
   }

   public static void registerStandardHouse(
         BuildingType buildingType,
         RegisterEvent.RegisterHelper<BuildingRequirementList> registry,
         Consumer<BuildingRequirementList.BuildingRequirementListBuilder> extras) {
      registerWithExtras(standardHouseL1(buildingType), registry, extras);
      registerWithExtras(standardHouseL2(buildingType), registry, extras);
      registerWithExtras(standardHouseL3(buildingType), registry, extras);
   }

   public static void registerStoreHouseLevel(
         RegisterEvent.RegisterHelper<BuildingRequirementList> registry,
         int numberOfChests,
         int upgradeLevel,
         Consumer<BuildingRequirementList.BuildingRequirementListBuilder> extras) {
      registerWithExtras(
            BuildingRequirementList.forBuilding(BuildingTypes.STOREHOUSE, upgradeLevel)
                  .add(new SpaceRequirement(30))
                  .add(new ChestsPresentRequirement(numberOfChests, numberOfChests, false))
                  .add(new SignsPresentRequirement(1, false)),
            registry,
            extras);
   }

   public static void registerWithExtras(
         BuildingRequirementList.BuildingRequirementListBuilder builder,
         RegisterEvent.RegisterHelper<BuildingRequirementList> registry,
         Consumer<BuildingRequirementList.BuildingRequirementListBuilder> extra) {
      extra.accept(builder);
      registerRequirements(registry, builder.create());
   }

   private static Identifier getResourceKey(BuildingType buildingType, int upgradeLevel) {
      return Identifier
            .fromNamespaceAndPath(CIVILIZED_MOD_ID, buildingType.name().toLowerCase() + "_" + upgradeLevel);
   }

   private static BuildingRequirementList registerRequirements(
         RegisterEvent.RegisterHelper<BuildingRequirementList> registerHelper,
         BuildingRequirementList requirementList) {
      Identifier resourceKey =
            getResourceKey(requirementList.getBuildingType(), requirementList.getUpgradeLevel());
      registerHelper.register(resourceKey, requirementList);
      return requirementList;
   }

   public static Optional<BuildingRequirementList> find(BuildingType buildingType, int upgradeLevel) {
      return BUILDING_REQUIREMENTS_INTERNAL.stream()
            .filter(f -> f.getBuildingType() == buildingType && f.getUpgradeLevel() == upgradeLevel)
            .findFirst();
   }

   public static BuildingRequirementList getBuildingRequirements(BuildingType buildingType, int upgradeLevel) {
      return find(buildingType, upgradeLevel)
            .orElseGet(() -> BuildingRequirementList.forBuilding(buildingType, upgradeLevel, null).create());
   }

   public static Optional<SurfaceAreaRequirement> checkSurfaceAreaRequirement(
         BuildingType buildingType,
         int buildingLevel) {

      Optional<BuildingRequirementList> requirements = BuildingRequirements.find(buildingType, buildingLevel);
      if (requirements.isEmpty())
         return Optional.empty();

      for (IBuildingRequirement requirement : requirements.get()) {
         if (requirement instanceof SurfaceAreaRequirement surfaceAreaRequirement) {
            return Optional.of(surfaceAreaRequirement);
         }
      }

      return Optional.empty();
   }
}
