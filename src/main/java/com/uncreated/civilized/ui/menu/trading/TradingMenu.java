package com.uncreated.civilized.ui.menu.trading;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;
import com.uncreated.civilized.core.trading.CurrencyStock;
import com.uncreated.civilized.core.trading.TradeItem;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.neoforge.registration.gui.GuiRegistry;
import com.uncreated.civilized.networking.packets.VendorTradeAdded;
import lombok.Getter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class TradingMenu extends AbstractContainerMenu {

   private static final int INVENTORY_X = 87;
   private static final int INVENTORY_Y = 105;

   /** The trades sent to the client when the menu opens, which it has no other way of knowing. */
   public static final StreamCodec<RegistryFriendlyByteBuf, List<TradeItem>> TRADES_STREAM_CODEC =
         TradeItem.STREAM_CODEC.apply(ByteBufCodecs.list());

   @Nullable
   private CivilizedVillager vendor;
   @Getter
   private final CurrencyStock vendorCurrency;
   @Getter
   private final List<TradeItem> tradeItems;
   @Getter
   private final Inventory customer;

   // client constructor
   public TradingMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraDataFromServer) {
      this(
            containerId,
            playerInventory,
            null,
            readAvailableVendorCurrency(extraDataFromServer),
            readVendorTrades(extraDataFromServer),
            playerInventory);
   }

   private static CurrencyStock readAvailableVendorCurrency(RegistryFriendlyByteBuf extraDataFromServer) {
      return new CurrencyStock(extraDataFromServer.readInt());
   }

   private static List<TradeItem> readVendorTrades(RegistryFriendlyByteBuf extraDataFromServer) {
      return TRADES_STREAM_CODEC.decode(extraDataFromServer);
   }

   public TradingMenu(
         int containerId,
         Inventory playerInventory,
         CivilizedVillager vendor,
         CurrencyStock vendorCurrency,
         List<TradeItem> tradeItems,
         Inventory customer) {
      super(GuiRegistry.TRADING_MENU.get(), containerId);
      this.vendor = vendor;
      this.vendorCurrency = vendorCurrency;
      this.tradeItems = tradeItems;
      this.customer = customer;

      addStandardInventorySlots(playerInventory, INVENTORY_X, INVENTORY_Y);
   }

   @Override
   public ItemStack quickMoveStack(Player player, int i) {
      return ItemStack.EMPTY;
   }

   @Override
   public boolean stillValid(Player player) {
      return vendor == null || !vendor.isAlive() || player.distanceToSqr(vendor) <= 8 * 8;
   }

   public @Nullable TradeItem lookUpSlot(int slot) {
      if (slot >= 0 && slot < this.tradeItems.size())
         return tradeItems.get(slot);

      return null;
   }

   /** Prefers the trade for exactly this variant of the item, and otherwise finds one for any other variant of it. */
   public @Nullable TradeItem lookUpSlot(ItemStack matchingItem) {
      TradeItem otherVariant = null;
      for (TradeItem tradeItem : tradeItems) {
         if (ItemStack.isSameItemSameComponents(tradeItem.item(), matchingItem))
            return tradeItem;
         if (otherVariant == null && tradeItem.item().is(matchingItem.getItem()))
            otherVariant = tradeItem;
      }
      return otherVariant;
   }

   /** Only the main inventory is counted. Worn armour and the offhand item are never sold. */
   public int countCustomerItems(ItemStack item) {
      int count = 0;
      for (ItemStack stack : customer.getNonEquipmentItems()) {
         if (ItemStack.isSameItemSameComponents(stack, item))
            count += stack.getCount();
      }
      return count;
   }

   /** How many more of the item fit in the main inventory, which is where bought items go. */
   public int countCustomerInventorySpaceForItem(ItemStack item) {
      int space = 0;
      for (ItemStack stack : customer.getNonEquipmentItems()) {
         if (stack.isEmpty())
            space += item.getMaxStackSize();
         else if (ItemStack.isSameItemSameComponents(stack, item))
            space += Math.max(0, stack.getMaxStackSize() - stack.getCount());
      }
      return space;
   }

   public void takeCustomerItems(ItemStack item, int quantity) {
      int remaining = quantity;
      for (ItemStack stack : customer.getNonEquipmentItems()) {
         if (remaining <= 0)
            return;
         if (!ItemStack.isSameItemSameComponents(stack, item))
            continue;

         int taken = Math.min(remaining, stack.getCount());
         stack.shrink(taken);
         remaining -= taken;
      }
   }

   @Override
   public void removed(Player player) {
      super.removed(player);
      if (vendor != null && !player.level().isClientSide())
         vendor.stopSpeakingToPlayer();
   }

   public List<ItemStack> findCustomerVariants(ItemStack similarItem) {
      List<ItemStack> variants = new ArrayList<>();
      for (ItemStack stack : customer.getNonEquipmentItems()) {
         if (stack.is(similarItem.getItem())
               && variants.stream().noneMatch(v -> ItemStack.isSameItemSameComponents(v, stack)))
            variants.add(stack.copyWithCount(1));
      }
      return variants;
   }

   public Optional<ItemStack> createSellStack(ItemStack strictlySimilarItem, int quantity) {
      int customerStock = 0;
      for (ItemStack stack : customer.getNonEquipmentItems()) {
         if (ItemStack.isSameItemSameComponents(stack, strictlySimilarItem))
            customerStock += stack.getCount();
      }

      if (customerStock > quantity)
         customerStock = quantity;

      if (customerStock > strictlySimilarItem.getMaxStackSize())
         // max stack size should be being checked before this method call, but it's useful to do it here too
         customerStock = strictlySimilarItem.getMaxStackSize();

      if (customerStock == 0)
         return Optional.empty();

      return Optional.of(strictlySimilarItem.copyWithCount(customerStock));
   }

   public void addNewVendorTradeItem(TradeItem newTradeItem) {
      tradeItems.add(newTradeItem);
      if (customer.player instanceof ServerPlayer serverPlayer)
         PacketDistributor.sendToPlayer(serverPlayer, new VendorTradeAdded(newTradeItem));
   }
}
