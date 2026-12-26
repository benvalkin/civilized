package com.uncreated.civilized.core.settlement;

import net.minecraft.core.UUIDUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.settlement.events.SettlementUpdatedEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class ServerSettlementsStore extends SettlementsStore {

   public static ServerSettlementsStore INSTANCE;

   public static void loadServer(MinecraftServer server) {
      INSTANCE =
            server.overworld()
                  .getDataStorage()
                  .computeIfAbsent(
                        new SavedData.Factory<>(ServerSettlementsStore::createDefault, ServerSettlementsStore::load),
                        STORAGE_FILE_NAME);
   }

   public static final String STORAGE_FILE_NAME = "civilized_settlements";

   // Create new instance of saved data
   private static ServerSettlementsStore createDefault() {
      return new ServerSettlementsStore();
   }

   @Override
   public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {

      ListTag tags = new ListTag();
      for (Settlement settlement : settlements.all()) {
         CompoundTag item = new CompoundTag();
         item.store(Settlement.FIELD_SETTLEMENT_ID, UUIDUtil.CODEC, settlement.getSettlementId());
         item.putString(Settlement.FIELD_DIMENSION, settlement.getDimension().identifier().toString());
         item.store(Settlement.FIELD_OWNER_ID, UUIDUtil.CODEC, settlement.getOwnerId());
         item.putString(Settlement.FIELD_DISPLAY_NAME, settlement.getDisplayName());
         item.putInt(Settlement.FIELD_SETTLEMENT_LEVEL, settlement.settlementLevel.getLevel());
         item.putLong(Settlement.FIELD_ORIGIN_POS, settlement.getBounds().getOrigin().asLong());
         item.putLong(Settlement.FIELD_LOWER_CORNER_POS, settlement.getBounds().getLowerCorner().asLong());
         item.putLong(Settlement.FIELD_UPPER_CORNER_POS, settlement.getBounds().getUpperCorner().asLong());
         ListTag citizenIds = new ListTag();
         for (UUID citizenId : settlement.getCitizenIds()) {
            CompoundTag citizenTag = new CompoundTag();
            citizenTag.store(Settlement.FIELD_LIST_ITEM_CITIZEN_ID, UUIDUtil.CODEC, citizenId);
            citizenIds.add(citizenTag);
         }
         item.put(Settlement.FIELD_LIST_CITIZENS, citizenIds);
         item.put(Settlement.FIELD_ADDITIONAL_DATA, settlement.getState().toNbt());
         tags.add(item);
      }

      tag.put(STORAGE_FILE_NAME, tags);
      return tag;
   }

   // Load existing instance of saved data
   private static ServerSettlementsStore load(CompoundTag tag, HolderLookup.Provider lookupProvider) {
      ServerSettlementsStore store = new ServerSettlementsStore();

      ListTag list = tag.getListOrEmpty(STORAGE_FILE_NAME);
      for (Tag t : list) {
         if (!(t instanceof CompoundTag itemTag)) {
            continue;
         }
         Settlement.SettlementBuilder builder =
               new Settlement.SettlementBuilder().settlementId(itemTag.read(Settlement.FIELD_SETTLEMENT_ID, UUIDUtil.CODEC).orElseThrow())
                     .dimension(loadDimension(itemTag))
                     .ownerId(itemTag.read(Settlement.FIELD_OWNER_ID, UUIDUtil.CODEC).orElseThrow())
                     .displayName(itemTag.getStringOr(Settlement.FIELD_DISPLAY_NAME, ""))
                     .settlementLevel(SettlementLevel.valueOf(itemTag.getIntOr(Settlement.FIELD_SETTLEMENT_LEVEL, 0)))
                     .bounds(
                           new SettlementBounds(
                                 BlockPos.of(itemTag.getLongOr(Settlement.FIELD_ORIGIN_POS, 0L)),
                                 BlockPos.of(itemTag.getLongOr(Settlement.FIELD_LOWER_CORNER_POS, 0L)),
                                 BlockPos.of(itemTag.getLongOr(Settlement.FIELD_UPPER_CORNER_POS, 0L))));

         ListTag citizenIdsTag = itemTag.getListOrEmpty(Settlement.FIELD_LIST_CITIZENS);
         List<UUID> citizenIds = new ArrayList<>();
         for (Tag c : citizenIdsTag) {
            if (!(c instanceof CompoundTag cc))
               continue;

            citizenIds.add(cc.read(Settlement.FIELD_LIST_ITEM_CITIZEN_ID, UUIDUtil.CODEC).orElseThrow());
         }

         builder.citizenIds(citizenIds);
         builder.state(SettlementState.fromNbt(itemTag.getCompoundOrEmpty(Settlement.FIELD_ADDITIONAL_DATA)));
         Settlement settlement = builder.build();
         store.settlements.add(settlement);
      }

      return store;
   }

   /** TODO: temporary default for settlements saved without a dimension. can be removed in a few days after this commit */
   private static ResourceKey<Level> loadDimension(CompoundTag itemTag) {
      if (!itemTag.contains(Settlement.FIELD_DIMENSION))
         return Level.OVERWORLD;

      return ResourceKey.create(
            Registries.DIMENSION,
            Identifier.parse(itemTag.getStringOr(Settlement.FIELD_DIMENSION, "")));
   }

   public void replicateChange(Settlement settlement, StoreOperation operation) {
      assert settlements.exists(settlement.getSettlementId());
      // we have to reindex when replicating a change since its bounds may have changed
      settlements.reindex(settlement.getSettlementId());
      PacketDistributor.sendToAllPlayers(settlement.toPacket(operation));
      NeoForge.EVENT_BUS.post(new SettlementUpdatedEvent(settlement, false));
   }

   public void replicateFullToNewClient(ServerPlayer player) {
      for (Settlement settlement : settlements.all()) {
         PacketDistributor.sendToPlayer(player, settlement.toPacket(StoreOperation.INIT_NEW_CLIENT));
      }
   }

   public Optional<Settlement> delete(UUID settlementId) {
      Optional<Settlement> remove = settlements.remove(settlementId);
      setDirty();
      return remove;
   }

   public static void receiveSyncFromClient(Settlement.Packet packet, IPayloadContext context) {

      Settlement fromPacket = packet.settlement();

      UUID key = fromPacket.getSettlementId();
      Optional<Settlement> existing = INSTANCE.find(key);

      if (packet.storeOperation() == StoreOperation.ADD_OR_OVERWRITE
            || packet.storeOperation() == StoreOperation.INIT_NEW_CLIENT) {

         if (existing.isEmpty())
            INSTANCE.settlements.add(fromPacket);
         else
            existing.get().copyFrom(fromPacket);

         INSTANCE.setDirty();
         INSTANCE.replicateChange(fromPacket, packet.storeOperation());
         return;
      }

      if ((packet.storeOperation() == StoreOperation.UPDATE || packet.storeOperation() == StoreOperation.DELETE)
            && existing.isEmpty()) {
         LOGGER.error(
               "Client {} tried to sync {} storeOperation for settlement {} that did not exist on the server. This sync will be ignored.",
               packet.storeOperation(),
               context.player().getScoreboardName(),
               packet.settlement().toStringLite());
         return;
      }

      if (packet.storeOperation() == StoreOperation.DELETE) {
         Optional<Settlement> removed = INSTANCE.settlements.remove(existing.get().getSettlementId());
         if (removed.isPresent()) {
            INSTANCE.replicateChange(removed.get(), StoreOperation.DELETE);
            INSTANCE.setDirty();
         }
      } else if (packet.storeOperation() == StoreOperation.UPDATE) {
         existing.get().copyFrom(packet.settlement());
         INSTANCE.replicateChange(existing.get(), StoreOperation.UPDATE);
         INSTANCE.setDirty();
      }
   }
}
