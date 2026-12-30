package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.production.bills.ProductionBill;
import com.uncreated.civilized.core.building.production.bills.ProductionType;
import com.uncreated.civilized.core.building.production.bills.ProductionTypes;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RemoveProductionBill(UUID buildingId, ProductionType productionType,
      int billIndex) implements CustomPacketPayload {

   public static final Type<RemoveProductionBill> TYPE =
         new Type<>(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "remove_production_bill"));

   public static final StreamCodec<FriendlyByteBuf, RemoveProductionBill> STREAM_CODEC =
         StreamCodec.composite(
               UUIDUtil.STREAM_CODEC,
               RemoveProductionBill::buildingId,
               ProductionTypes.STREAM_CODEC,
               RemoveProductionBill::productionType,
               ByteBufCodecs.VAR_INT,
               RemoveProductionBill::billIndex,
               RemoveProductionBill::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveRemoveProductionBill(RemoveProductionBill packet, IPayloadContext context) {

      Optional<ProductionBillEditValidation.EditableArtisanHouse> artisanHouse =
            ProductionBillEditValidation.findArtisanHouse(packet.buildingId, packet.productionType, context);
      if (artisanHouse.isEmpty())
         return;

      if (!ProductionBillEditValidation
            .checkEditProductionBillPermissions(context.player(), artisanHouse.get().building()))
         return;

      List<ProductionBill> bills = artisanHouse.get().state().getProductionBills(packet.productionType);
      if (packet.billIndex < 0 || packet.billIndex >= bills.size())
         return;

      artisanHouse.get().state().removeBill(packet.productionType, packet.billIndex);

      ServerBuildingsStore.INSTANCE.replicateChange(artisanHouse.get().building(), StoreOperation.UPDATE);
      ServerBuildingsStore.INSTANCE.setDirty();
   }
}
