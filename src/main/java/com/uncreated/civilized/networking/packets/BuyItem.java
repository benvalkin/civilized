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
import net.minecraft.world.Container;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BuyItem(int sequence, int slot, int quantity) implements CustomPacketPayload {

   public static final Type<BuyItem> TYPE =
         new Type<>(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "buy_item"));

   public static final StreamCodec<RegistryFriendlyByteBuf, BuyItem> STREAM_CODEC =
         StreamCodec.composite(
               ByteBufCodecs.VAR_INT,
               BuyItem::sequence,
               ByteBufCodecs.VAR_INT,
               BuyItem::slot,
               ByteBufCodecs.VAR_INT,
               BuyItem::quantity,
               BuyItem::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveBuyItem(BuyItem packet, IPayloadContext context) {

      if (!(context.player().containerMenu instanceof TradingMenu tradingMenu))
         return;

      TradeItem tradeItem = tradingMenu.lookUpSlot(packet.slot);
      if (tradeItem == null)
         return;

      if (tradeItem.item().isEmpty())
         return;

      if (packet.quantity <= 0)
         return; // vibe check client

      // bought items go into the inventory, so only buy as many as there's space for
      int quantity = Math.min(packet.quantity, tradingMenu.countCustomerInventorySpaceForItem(tradeItem.item()));
      if (quantity <= 0)
         return;

      Container buyer = tradingMenu.getCustomer();

      TradeQuote tradeQuote = tradeItem.adjustIfOddOrNotAffordable(buyer, TradeDirection.BUY, quantity);
      CurrencyStock vendorCurrency = tradingMenu.getVendorCurrency();
      ItemTraded bought = tradeItem.buyFromVendor(tradeQuote.quanity(), buyer, vendorCurrency.availableCurrency());

      vendorCurrency.availableCurrency(bought.newVendorAvailableCurrency());
      // items that no longer fit, e.g. if change from the payment took up a slot, is dropped at the player's feet
      tradingMenu.getCustomer().placeItemBackInInventory(bought.itemStack());
      // todo: drop loose coins

      context.reply(
            new TradeSlotUpdated(packet.sequence, packet.slot, tradeItem.stock(), vendorCurrency.availableCurrency()));
   }
}
