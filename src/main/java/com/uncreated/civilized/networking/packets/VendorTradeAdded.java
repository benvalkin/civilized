package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import com.uncreated.civilized.core.trading.TradeItem;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record VendorTradeAdded(TradeItem tradeItem) implements CustomPacketPayload {

   public static final Type<VendorTradeAdded> TYPE =
         new Type<>(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "vendor_trade_added"));

   public static final StreamCodec<RegistryFriendlyByteBuf, VendorTradeAdded> STREAM_CODEC =
         StreamCodec.composite(TradeItem.STREAM_CODEC, VendorTradeAdded::tradeItem, VendorTradeAdded::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
