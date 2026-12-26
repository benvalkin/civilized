package com.uncreated.civilized.core.villagerinfo;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import com.mojang.datafixers.util.Pair;
import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.events.model.VillagerInfoUpdatedEvent;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkills;
import com.uncreated.civilized.core.villagerinfo.skills.factory.LowSkillFactory;
import com.uncreated.civilized.entity.CivilizedVillager;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class ServerVillagerStore extends VillagerStore {

   public static ServerVillagerStore INSTANCE;

   public static void loadServer(MinecraftServer server) {
      INSTANCE = loadOrCreate(server, STORAGE_FILE_NAME, ServerVillagerStore::createDefault, ServerVillagerStore::load);
   }

   public static final String STORAGE_FILE_NAME = "civilized_villagers";

   private static ServerVillagerStore createDefault() {
      return new ServerVillagerStore();
   }

   @Override
   public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {

      ListTag tags = new ListTag();
      for (VillagerInfo villagerInfo : villagers.all()) {
         CompoundTag item = villagerInfo.toNbt(registries);
         tags.add(item);
      }

      tag.put(STORAGE_FILE_NAME, tags);
      return tag;
   }

   // Load existing instance of saved data
   private static ServerVillagerStore load(CompoundTag tag, HolderLookup.Provider lookupProvider) {
      ServerVillagerStore store = new ServerVillagerStore();

      ListTag list = tag.getListOrEmpty(STORAGE_FILE_NAME);
      for (Tag i : list) {
         if (!(i instanceof CompoundTag itemTag)) {
            continue;
         }

         try {
            store.villagers.add(VillagerInfo.fromNbt(itemTag, lookupProvider));
         } catch (RuntimeException e) {
            // one unreadable villager should not prevent all the others from loading
            LOGGER.error(
                  "Skipped a villager that could not be loaded due to an exception. Its saved data was: {}",
                  itemTag,
                  e);
         }
      }

      return store;
   }

   @Override
   public List<CivilizedVillager> findLoaded(Collection<VillagerInfo> villagers) {
      return LoadedVillagers.matching(villagers);
   }

   public void replicateChange(VillagerInfo villagerInfo, StoreOperation operation) {
      villagers.reindex(villagerInfo.getVillagerId());

      assert operation == StoreOperation.DELETE || villagers.exists(villagerInfo.getVillagerId());
      PacketDistributor.sendToAllPlayers(villagerInfo.toPacket(operation));
      NeoForge.EVENT_BUS.post(new VillagerInfoUpdatedEvent(villagerInfo, false));
   }

   public void replicateFullToNewClient(ServerPlayer player) {
      for (VillagerInfo villagerInfo : villagers.all()) {
         PacketDistributor.sendToPlayer(player, villagerInfo.toPacket(StoreOperation.INIT_NEW_CLIENT));
      }
   }

   public static void receiveSyncFromClient(VillagerInfo.Packet packet, IPayloadContext context) {

      VillagerInfo fromPacket = packet.villager();

      UUID key = fromPacket.getVillagerId();
      Optional<VillagerInfo> existing = INSTANCE.find(key);

      if (packet.storeOperation() == StoreOperation.ADD_OR_OVERWRITE
            || packet.storeOperation() == StoreOperation.INIT_NEW_CLIENT) {

         if (existing.isEmpty()) {
            INSTANCE.villagers.add(fromPacket);
         } else
            existing.get().copyFrom(fromPacket);

         INSTANCE.setDirty();
         INSTANCE.replicateChange(fromPacket, packet.storeOperation());
         return;
      }

      if ((packet.storeOperation() == StoreOperation.UPDATE || packet.storeOperation() == StoreOperation.DELETE)
            && existing.isEmpty()) {
         LOGGER.error(
               "Client {} tried to sync {} store operation for villager {} that did not exist on the server. This sync will be ignored.",
               packet.storeOperation(),
               context.player().getScoreboardName(),
               packet.villager().toStringLite());
         return;
      }

      if (packet.storeOperation() == StoreOperation.DELETE) {
         Optional<VillagerInfo> removed = INSTANCE.villagers.remove(existing.get().getVillagerId());
         if (removed.isPresent()) {
            INSTANCE.replicateChange(removed.get(), StoreOperation.DELETE);
            INSTANCE.setDirty();
         }
      } else if (packet.storeOperation() == StoreOperation.UPDATE) {
         existing.get().copyFrom(packet.villager());
         INSTANCE.replicateChange(existing.get(), StoreOperation.UPDATE);
         INSTANCE.setDirty();
      }
   }

   public VillagerInfo createNewVillager(CivilizedVillager villager) {
      VillagerInfo.VillagerInfoBuilder newVillager = VillagerInfo.builder().villagerId(UUID.randomUUID());
      Gender gender = villager.getRandom().nextBoolean() ? Gender.MALE : Gender.FEMALE;
      newVillager.gender(gender);
      Pair<String, String> names = VillagerInfo.generateRandomName(gender);
      newVillager.firstName(names.getFirst()).lastName(names.getSecond());
      newVillager.skills(VillagerSkills.createForNewVillager(new LowSkillFactory(villager.getRandom())));

      VillagerInfo info = newVillager.build();
      villagers.add(info);
      return info;
   }

   /** Brings back a villager that was moved out of this store while they were away, e.g. a returning visitor. */
   public void restoreVillager(VillagerInfo info) {
      villagers.add(info);
      setDirty();
      replicateChange(info, StoreOperation.ADD_OR_OVERWRITE);
   }

   public void removeVillager(VillagerInfo info, boolean deceased) {
      villagers.remove(info.getVillagerId());
      info.setDeceased(deceased);
      setDirty();
      replicateChange(info, StoreOperation.DELETE);

      Stream.of(info.getHomeBuildingId(), info.getWorkBuildingId())
            .filter(Objects::nonNull)
            .distinct()
            .map(ServerBuildingsStore.INSTANCE::find)
            .flatMap(Optional::stream)
            .forEach(building -> {
               if (building.getOccupantIds().remove(info.getVillagerId()))
                  ServerBuildingsStore.INSTANCE.setDirty();
               ServerBuildingsStore.INSTANCE.replicateChange(building, StoreOperation.UPDATE);
            });

      find(info.getPartnerId()).ifPresent(partner -> {
         partner.endRelationship();
         replicateChange(partner, StoreOperation.UPDATE);
      });
   }
}
