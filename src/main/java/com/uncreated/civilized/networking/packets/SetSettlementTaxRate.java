package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.settlement.permission.ServerSettlementPermissionStore;
import com.uncreated.civilized.core.settlement.tax.TaxRate;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetSettlementTaxRate(UUID settlementId, int socialClass, TaxRate taxRate) implements CustomPacketPayload {

   public static final Type<SetSettlementTaxRate> TYPE =
         new Type<>(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "set_settlement_tax_rate"));

   public static final StreamCodec<FriendlyByteBuf, SetSettlementTaxRate> STREAM_CODEC =
         StreamCodec.composite(
               UUIDUtil.STREAM_CODEC,
               SetSettlementTaxRate::settlementId,
               ByteBufCodecs.VAR_INT,
               SetSettlementTaxRate::socialClass,
               NeoForgeStreamCodecs.enumCodec(TaxRate.class),
               SetSettlementTaxRate::taxRate,
               SetSettlementTaxRate::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveSetSettlementTaxRate(SetSettlementTaxRate packet, IPayloadContext context) {
      if (!(context.player() instanceof ServerPlayer sender))
         return;

      Optional<Settlement> settlement = ServerSettlementsStore.INSTANCE.find(packet.settlementId);
      if (settlement.isEmpty() || packet.socialClass < 1 || packet.socialClass > VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         return;

      if (!ServerSettlementPermissionStore.INSTANCE.getOrCreate(packet.settlementId)
            .hasManageTaxesPermission(sender.getUUID())) {
         sender.displayClientMessage(
               Component.translatable(
                     "message.settlement.permission.denied.manage_taxes",
                     settlement.get().displayNameTranslation()),
               true);
         return;
      }

      settlement.get().getState().setTaxRate(packet.socialClass, packet.taxRate);
      ServerSettlementsStore.INSTANCE.setDirty();
      ServerSettlementsStore.INSTANCE.replicateChange(settlement.get(), StoreOperation.UPDATE);
   }
}
