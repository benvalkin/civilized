package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.settlement.permission.ServerSettlementPermissionStore;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RenameSettlement(UUID settlementId, String displayName) implements CustomPacketPayload {

   public static final Type<RenameSettlement> TYPE =
         new Type<>(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "rename_settlement"));

   public static final StreamCodec<FriendlyByteBuf, RenameSettlement> STREAM_CODEC =
         StreamCodec.composite(
               UUIDUtil.STREAM_CODEC,
               RenameSettlement::settlementId,
               ByteBufCodecs.stringUtf8(Settlement.DISPLAY_NAME_MAX_LENGTH),
               RenameSettlement::displayName,
               RenameSettlement::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveRenameSettlement(RenameSettlement packet, IPayloadContext context) {
      if (!(context.player() instanceof ServerPlayer sender))
         return;

      Optional<Settlement> settlement = ServerSettlementsStore.INSTANCE.find(packet.settlementId);
      if (settlement.isEmpty())
         return;

      if (!ServerSettlementPermissionStore.INSTANCE.getOrCreate(packet.settlementId)
            .hasRenameSettlementPermission(sender.getUUID())) {
         sender.displayClientMessage(
               Component.translatable(
                     "message.settlement.permission.denied.rename",
                     settlement.get().displayNameTranslation()),
               true);
         return;
      }

      // strips formatting codes and other characters that can't be typed into chat
      String displayName = StringUtil.filterText(packet.displayName).trim();
      if (displayName.isEmpty() || displayName.length() > Settlement.DISPLAY_NAME_MAX_LENGTH)
         return;

      settlement.get().setDisplayName(displayName);
      ServerSettlementsStore.INSTANCE.setDirty();
      ServerSettlementsStore.INSTANCE.replicateChange(settlement.get(), StoreOperation.UPDATE);
   }
}
