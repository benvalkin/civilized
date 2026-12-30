package com.uncreated.civilized.core.building;

import net.minecraft.core.UUIDUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.bounds.BuildingBounds;
import com.uncreated.civilized.core.building.events.model.BuildingDeletedEvent;
import com.uncreated.civilized.core.building.events.model.BuildingUpdatedEvent;
import com.uncreated.civilized.core.settlement.permission.ServerSettlementPermissionStore;
import com.uncreated.civilized.core.settlement.permission.SettlementPermissions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

public class ServerBuildingsStore extends BuildingStore {

   protected static final Logger LOGGER = LogUtils.getLogger();
   public static ServerBuildingsStore INSTANCE;

   protected ServerBuildingsStore() {
      super();
   }

   public static void loadServer(MinecraftServer server) {
      INSTANCE =
            loadOrCreate(
                  server,
                  STORAGE_FILE_NAME,
                  ServerBuildingsStore::createDefault,
                  ServerBuildingsStore::load);
   }

   public static final String STORAGE_FILE_NAME = "civilized_buildings";

   // Create a new instance of saved data
   private static ServerBuildingsStore createDefault() {
      return new ServerBuildingsStore();
   }

   @Override
   public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {

      ListTag tags = new ListTag();
      for (Building building : buildings.all()) {
         CompoundTag item = new CompoundTag();
         item.putString(Building.FIELD_DIMENSION, building.getDimension().identifier().toString());
         item.store(Building.FIELD_BUILDING_ID, UUIDUtil.CODEC, building.getBuildingId());
         item.store(Building.FIELD_SETTLEMENT_ID, UUIDUtil.CODEC, building.getSettlementId());
         item.store(Building.FIELD_PLACER_ID, UUIDUtil.CODEC, building.getPlacerId());
         item.putString(Building.FIELD_BUILDING_TYPE, building.getBuildingType().resourceLocation().toString());
         item.putLong(Building.FIELD_CENTER_POS, building.getBounds().getCenter().asLong());
         item.putLong(Building.FIELD_LOWER_CORNER_POS, building.getBounds().getLowerCorner().asLong());
         item.putLong(Building.FIELD_UPPER_CORNER_POS, building.getBounds().getUpperCorner().asLong());
         item.putInt(Building.FIELD_UPGRADE_LEVEL, building.getUpgradeLevel());
         item.putFloat(Building.FIELD_LAST_KNOWN_BEAUTY, building.getLastKnownBeauty());

         ListTag occupantIds = new ListTag();
         for (UUID occupantId : building.getOccupantIds()) {
            CompoundTag occupantTag = new CompoundTag();
            occupantTag.store(Building.FIELD_LIST_ITEM_OCCUPANT_ID, UUIDUtil.CODEC, occupantId);
            occupantIds.add(occupantTag);
         }
         item.put(Building.FIELD_LIST_OCCUPANTS, occupantIds);
         item.put(Building.FIELD_BEHAVIOUR_DATA, building.getState().toNbt(registries));
         tags.add(item);
      }

      tag.put(STORAGE_FILE_NAME, tags);
      return tag;
   }

   // Load existing instance of saved data
   private static ServerBuildingsStore load(CompoundTag parentListTag, HolderLookup.Provider lookupProvider) {
      ServerBuildingsStore store = new ServerBuildingsStore();

      ListTag list = parentListTag.getListOrEmpty(STORAGE_FILE_NAME);
      for (Tag t : list) {
         if (!(t instanceof CompoundTag itemTag))
            continue;

         Building.BuildingBuilder builder =
               Building.builder()
                     .registryAccess(lookupProvider)
                     .dimension(
                           ResourceKey.create(
                                 Registries.DIMENSION,
                                 Identifier.parse(itemTag.getStringOr(Building.FIELD_DIMENSION, ""))))
                     .buildingId(itemTag.read(Building.FIELD_BUILDING_ID, UUIDUtil.CODEC).orElseThrow())
                     .settlementId(itemTag.read(Building.FIELD_SETTLEMENT_ID, UUIDUtil.CODEC).orElseThrow())
                     .placerId(itemTag.read(Building.FIELD_PLACER_ID, UUIDUtil.CODEC).orElseThrow())
                     .buildingType(
                           BuildingTypes.getFromResourceLocation(
                                 Identifier.parse(itemTag.getStringOr(Building.FIELD_BUILDING_TYPE, ""))))
                     .bounds(
                           new BuildingBounds(
                                 BlockPos.of(itemTag.getLongOr(Building.FIELD_CENTER_POS, 0L)),
                                 BlockPos.of(itemTag.getLongOr(Building.FIELD_LOWER_CORNER_POS, 0L)),
                                 BlockPos.of(itemTag.getLongOr(Building.FIELD_UPPER_CORNER_POS, 0L))));

         ListTag occupantIdsTag = itemTag.getListOrEmpty(Building.FIELD_LIST_OCCUPANTS);
         List<UUID> occupantIds = new ArrayList<>();
         for (Tag o : occupantIdsTag) {
            if (!(o instanceof CompoundTag co))
               continue;

            occupantIds.add(co.read(Building.FIELD_LIST_ITEM_OCCUPANT_ID, UUIDUtil.CODEC).orElseThrow());
         }

         builder.occupantIds(occupantIds);
         // buildings saved before upgrade levels existed are at the first level
         if (itemTag.contains(Building.FIELD_UPGRADE_LEVEL))
            builder.upgradeLevel(itemTag.getIntOr(Building.FIELD_UPGRADE_LEVEL, 0));
         builder.lastKnownBeauty(itemTag.getFloatOr(Building.FIELD_LAST_KNOWN_BEAUTY, 0));
         Building building = builder.build();
         building.getState().applyNbt(itemTag.getCompoundOrEmpty(Building.FIELD_BEHAVIOUR_DATA), lookupProvider);
         store.buildings.add(building);
      }

      return store;
   }

   public void replicateChange(Building building, StoreOperation operation) {
      assert buildings.exists(building.getBuildingId());
      PacketDistributor.sendToAllPlayers(building.toPacket(operation));

      NeoForge.EVENT_BUS.post(new BuildingUpdatedEvent(building, false));
      if (operation == StoreOperation.DELETE)
         NeoForge.EVENT_BUS.post(new BuildingDeletedEvent(building, false));
   }

   public void replicateFullToNewClient(ServerPlayer player) {
      for (Building building : buildings.all()) {
         PacketDistributor.sendToPlayer(player, building.toPacket(StoreOperation.INIT_NEW_CLIENT));
      }
   }

   public void delete(Building building) {
      buildings.remove(building.getBuildingId());
      replicateChange(building, StoreOperation.DELETE);
      setDirty();
   }
}
