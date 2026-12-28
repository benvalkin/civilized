package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.state.animalfarm.CowFarmState;
import com.uncreated.civilized.ui.menu.building.BuildingMenu;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetMilkBucketLimit(UUID buildingId, int limit) implements CustomPacketPayload {

   public static final Type<SetMilkBucketLimit> TYPE =
         new Type<>(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "set_milk_bucket_limit"));

   public static final StreamCodec<FriendlyByteBuf, SetMilkBucketLimit> STREAM_CODEC =
         StreamCodec.composite(
               UUIDUtil.STREAM_CODEC,
               SetMilkBucketLimit::buildingId,
               ByteBufCodecs.VAR_INT,
               SetMilkBucketLimit::limit,
               SetMilkBucketLimit::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveSetMilkBucketLimit(SetMilkBucketLimit packet, IPayloadContext context) {

      Optional<Building> building = ServerBuildingsStore.INSTANCE.find(packet.buildingId);
      if (building.isEmpty())
         return;

      // only accepted from a player who actually has this building's screen open
      if (!(context.player().containerMenu instanceof BuildingMenu buildingMenu)
            || !buildingMenu.getBuilding().getBuildingId().equals(packet.buildingId))
         return;

      if (!(building.get().getState() instanceof CowFarmState cowFarmState))
         return;

      cowFarmState.setMilkBucketLimit(packet.limit);

      ServerBuildingsStore.INSTANCE.replicateChange(building.get(), StoreOperation.UPDATE);
      ServerBuildingsStore.INSTANCE.setDirty();
   }
}
