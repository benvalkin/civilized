package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.ServerBuildingsStore;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Sent when a player views the production bills of an artisan's house that does not have any yet. */
public record LoadDefaultProductionBills(UUID buildingId) implements CustomPacketPayload {

   public static final Type<LoadDefaultProductionBills> TYPE =
         new Type<>(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "load_default_production_bills"));

   public static final StreamCodec<FriendlyByteBuf, LoadDefaultProductionBills> STREAM_CODEC =
         StreamCodec.composite(
               UUIDUtil.STREAM_CODEC,
               LoadDefaultProductionBills::buildingId,
               LoadDefaultProductionBills::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveLoadDefaultProductionBills(
         LoadDefaultProductionBills packet,
         IPayloadContext context) {

      Optional<ProductionBillEditValidation.EditableArtisanHouse> artisanHouse =
            ProductionBillEditValidation.findArtisanHouse(packet.buildingId, context);
      if (artisanHouse.isEmpty())
         return;

      if (!ProductionBillEditValidation
            .checkEditProductionBillPermissions(context.player(), artisanHouse.get().building()))
         return;

      if (!artisanHouse.get().state().tryLoadDefaultProductionBills())
         return;

      ServerBuildingsStore.INSTANCE.replicateChange(artisanHouse.get().building(), StoreOperation.UPDATE);
      ServerBuildingsStore.INSTANCE.setDirty();
   }
}
