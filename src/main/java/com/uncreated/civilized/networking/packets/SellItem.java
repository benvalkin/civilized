package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import com.uncreated.civilized.core.trading.CurrencyStock;
import com.uncreated.civilized.core.trading.ItemTraded;
import com.uncreated.civilized.core.trading.TradeDirection;
import com.uncreated.civilized.core.trading.TradeItem;
import com.uncreated.civilized.core.trading.TradeQuote;
import com.uncreated.civilized.ui.menu.trading.TradingMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SellItem(int sequence, ItemStack item) implements CustomPacketPayload {

   public static final Type<SellItem> TYPE =
         new Type<>(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "sell_item"));

   public static final StreamCodec<RegistryFriendlyByteBuf, SellItem> STREAM_CODEC =
         StreamCodec.composite(
               ByteBufCodecs.VAR_INT,
               SellItem::sequence,
               ItemStack.STREAM_CODEC,
               SellItem::item,
               SellItem::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveSellItem(SellItem packet, IPayloadContext context) {

      if (!(context.player().containerMenu instanceof TradingMenu tradingMenu))
         return;

      if (packet.item.isEmpty())
         return;

      TradeItem tradeItem = tradingMenu.lookUpSlot(packet.item);
      if (tradeItem == null)
         return;

      if (tradeItem.item().isEmpty())
         return;

      // how much of the requested sell item the customer actually has in their inventory, rounded down to
      // whole trades the vendor can afford
      int quantity = Math.min(packet.item.getCount(), tradingMenu.countCustomerItems(packet.item));

      CurrencyStock vendorCurrency = tradingMenu.getVendorCurrency();
      TradeQuote quote =
            tradeItem.getQuote(packet.item, vendorCurrency.availableCurrency(), TradeDirection.SELL, quantity);

      if (quote.quanity() <= 0)
         return;

      // taken before the coins are paid, so that the freed up space can hold them
      tradingMenu.takeCustomerItems(packet.item, quote.quanity());
      ItemStack toSell = packet.item.copyWithCount(quote.quanity());
      ItemTraded sold = tradeItem.sellToVendor(toSell, tradingMenu.getCustomer(), vendorCurrency.availableCurrency());

      vendorCurrency.availableCurrency(sold.newVendorAvailableCurrency());

      int slot;
      int newQuantity;
      if (sold.newVariantSlotRequired()) {
         TradeItem newTradeItem = tradeItem.createCustomerSellVariant(toSell);
         tradingMenu.addNewVendorTradeItem(newTradeItem);
         slot = tradingMenu.getTradeItems().indexOf(newTradeItem);
         newQuantity = newTradeItem.stock();
      } else {
         slot = tradingMenu.getTradeItems().indexOf(tradeItem);
         newQuantity = tradeItem.stock();
      }

      context.reply(new TradeSlotUpdated(packet.sequence, slot, newQuantity, vendorCurrency.availableCurrency()));

      // todo: drop loose coins
   }
}
