package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.settlement.permission.ServerSettlementPermissionStore;
import com.uncreated.civilized.ui.menu.building.BuildingMenu;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DeleteBuilding(UUID buildingId) implements CustomPacketPayload {

   public static final Type<DeleteBuilding> TYPE =
         new Type<>(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "delete_building"));

   public static final StreamCodec<FriendlyByteBuf, DeleteBuilding> STREAM_CODEC =
         StreamCodec.composite(UUIDUtil.STREAM_CODEC, DeleteBuilding::buildingId, DeleteBuilding::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveDeleteBuilding(DeleteBuilding packet, IPayloadContext context) {

      Optional<Building> building = ServerBuildingsStore.INSTANCE.find(packet.buildingId);
      if (building.isEmpty())
         return;

      // only accepted from a player who actually has this building's screen open
      if (!(context.player().containerMenu instanceof BuildingMenu buildingMenu)
            || !buildingMenu.getBuilding().getBuildingId().equals(packet.buildingId))
         return;

      if (!ServerSettlementPermissionStore.INSTANCE.getOrCreate(building.get().getSettlementId())
            .hasCreateBuildingsPermission(context.player().getUUID())) {
         // the player also needs permission
         context.player()
               .sendOverlayMessage(
                     Component.translatable(
                           "message.settlement.permission.denied.delete_building",
                           building.get().getBuildingType().translation()));
         return;
      }

      ServerBuildingsStore.INSTANCE.delete(building.get());
   }
}
