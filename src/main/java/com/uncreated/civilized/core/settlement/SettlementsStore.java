package com.uncreated.civilized.core.settlement;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;

import com.google.common.collect.ImmutableList;
import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.CivilizedSavedData;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public abstract class SettlementsStore extends CivilizedSavedData {

   protected static final Logger LOGGER = LogUtils.getLogger();

   protected SettlementDB settlements;

   protected SettlementsStore() {
      settlements = new SettlementDB();
   }

   public ImmutableList<Settlement> all() {
      return ImmutableList.copyOf(settlements.all());
   }

   public Settlement createNew(UUID ownerUUID, BlockPos origin, ResourceKey<Level> dimension) {
      Settlement settlement =
            new Settlement.SettlementBuilder().settlementId(UUID.randomUUID())
                  .dimension(dimension)
                  .ownerId(ownerUUID)
                  .displayName(Settlement.generateRandomName())
                  .bounds(new SettlementBounds(origin))
                  .build();

      settlements.add(settlement);
      setDirty();
      return settlement;
   }

   public Optional<Settlement> find(UUID settlementId) {
      return settlements.find(settlementId);
   }

   public Optional<Settlement> findEnclosing(BlockPos pos, Level level) {
      return settlements.findEnclosing(pos, level.dimension());
   }

   public Settlement get(UUID settlementId) {
      return find(settlementId).orElseThrow();
   }

   public Optional<Settlement> findFromOwner(UUID ownerId) {
      return settlements.all().stream().filter(s -> s.getOwnerId().equals(ownerId)).findFirst();
   }

   public Settlement getFromOwner(UUID ownerId) {
      return findFromOwner(ownerId).orElseThrow();
   }

   public List<Settlement> findInDimension(ResourceKey<Level> dimension) {
      return settlements.all().stream().filter(settlement -> settlement.getDimension() == dimension).toList();
   }
}
