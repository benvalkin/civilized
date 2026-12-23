package com.uncreated.civilized.ui.menu.trading;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.uncreated.civilized.core.trading.TradeDirection;
import com.uncreated.civilized.core.trading.TradeItem;
import com.uncreated.civilized.item.CurrencyItem;
import com.uncreated.civilized.neoforge.registration.ItemRegistry;
import com.uncreated.civilized.networking.packets.BuyItem;
import com.uncreated.civilized.networking.packets.SellItem;
import com.uncreated.civilized.ui.components.IRefreshableUI;
import com.uncreated.civilized.ui.components.SlotFrameRenderer;
import com.uncreated.civilized.ui.components.widget.EmptyTradeSlotWidget;
import com.uncreated.civilized.ui.components.widget.ITradeSlot;
import com.uncreated.civilized.ui.components.widget.TradeSlotWidget;
import com.uncreated.civilized.ui.style.Colors;

import lombok.Getter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class TradingMenuScreen extends AbstractContainerScreen<TradingMenu> implements IRefreshableUI {

   private static final ResourceLocation MENU_TEXTURE =
         ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "textures/gui/building_menu.png");

   private static final int CONTENT_MARGIN_X = 25;
   private static final int CONTENT_MARGIN_Y = 20;
   private static final int TRADE_DIRECTION_BUTTON_WIDTH = 60;
   private static final int TRADE_DIRECTION_BUTTON_HEIGHT = 16;

   private static final int TRADE_SLOT_COLUMNS = 9;
   private static final int TRADE_SLOT_ROWS = 3;
   private static final int TRADE_SLOT_SPACING = 18;
   private static final int CURRENCY_ICON_SIZE = 16;
   private static final int CURRENCY_ICON_TEXT_GAP = 2;
   private static final int VENDOR_CURRENCY_RIGHT_MARGIN = 8;
   private int gridRight;

   private final ItemStack currencyIcon = new ItemStack(ItemRegistry.COIN_STACK.get());
   private List<ITradeSlot> tradeSlots;
   // kept across init(), which runs again whenever the window is resized
   @Getter
   private TradeDirection tradeDirection = TradeDirection.BUY;

   public TradingMenuScreen(TradingMenu menu, Inventory playerInventory, Component title) {
      super(menu, playerInventory, title);
      this.imageWidth = 340;
      this.imageHeight = 200;
      this.titleLabelX = 30;
      this.titleLabelY = 2;
      this.inventoryLabelX = 90;
      this.inventoryLabelY = this.imageHeight - 107;
   }

   private int sequence = 0;

   private void getOnClicked(TradeSlotWidget tradeSlotWidget) {

      // avoid using Minecraft.getInstance.getWindow bc it doesn't check right shift
      boolean isShiftKeyPressed = Screen.hasShiftDown();

      TradeItem tradeItem = tradeSlotWidget.getTradeItem();
      int slot = tradeSlotWidget.getSlot();

      if (tradeItem.item().isEmpty())
         return; // cannot click on empty trade slots

      boolean unavailable = tradeSlotWidget.checkUnavailable().isPresent();
      if (unavailable)
         return; // greyed out slots can't be traded with

      // trade quantity is 1x the slot's quantity, or up to a whole stack if shift is held down. The server rounds down
      // to whole trades.
      int quantity;
      if (!isShiftKeyPressed)
         quantity = tradeItem.quantityPerTrade();
      else
         quantity = tradeItem.item().getMaxStackSize();

      if (tradeDirection == TradeDirection.BUY) {
         sequence++;
         PacketDistributor.sendToServer(new BuyItem(sequence, slot, Math.min(quantity, tradeItem.stock())));
      } else if (tradeDirection == TradeDirection.SELL) {
         Optional<ItemStack> sellStack = menu.createSellStack(tradeItem.item(), quantity);
         if (sellStack.isPresent()) {
            sequence++;
            ItemStack itemStack = sellStack.get();
            PacketDistributor.sendToServer(new SellItem(sequence, itemStack.copy(), slot));
         }
      }
   }

   @Override
   protected void init() {
      super.init();

      tradeSlots = new ArrayList<>();

      rebuildTradeSlots();

      addRenderableWidget(
            CycleButton.builder(TradeDirection::translation)
                  .withValues(TradeDirection.values())
                  .withInitialValue(tradeDirection)
                  .withTooltip(direction -> Tooltip.create(direction.description()))
                  .displayOnlyValue()
                  .create(
                        leftPos + CONTENT_MARGIN_X,
                        topPos + CONTENT_MARGIN_Y,
                        TRADE_DIRECTION_BUTTON_WIDTH,
                        TRADE_DIRECTION_BUTTON_HEIGHT,
                        Component.empty(),
                        (button, direction) -> {
                           tradeDirection = direction;
                           rebuildTradeSlots();
                        }));
   }

   private void rebuildTradeSlots() {
      for (ITradeSlot tradeSlot : tradeSlots) {
         if (tradeSlot instanceof AbstractWidget widget) {
            removeWidget(widget);
         }
      }
      List<TradeItem> tradeItems = menu.getTradeItems();
      tradeSlots.clear();

      // a full grid is always shown, with empty slots after the trades, growing by a row if there are more trades
      int rows = Math.max(TRADE_SLOT_ROWS, Math.ceilDiv(tradeItems.size(), TRADE_SLOT_COLUMNS));

      int gridWidth = (TRADE_SLOT_COLUMNS - 1) * TRADE_SLOT_SPACING + TradeSlotWidget.SIZE;
      int gridLeft = (imageWidth - gridWidth) / 2; // relative to the menu
      gridRight = gridLeft + gridWidth;
      int gridX = leftPos + gridLeft;
      int gridY = topPos + CONTENT_MARGIN_Y;

      int maxSlots = rows * TRADE_SLOT_COLUMNS;
      int currentSlot = 0;
      Set<Item> itemsListedForSale = new HashSet<>();

      for (TradeItem tradeItem : tradeItems) {
         if (currentSlot >= maxSlots)
            break;

         if (tradeDirection == TradeDirection.SELL) {
            // the vendor may have duplicate listed items, so we should not list duplicates
            if (!itemsListedForSale.add(tradeItem.item().getItem()))
               continue;

            List<ItemStack> customerVariants = menu.findCustomerVariants(tradeItem.item());
            if (!customerVariants.isEmpty()) {
               // when selling items, we create a separate slot for every possible matching variant (e.g. pickaxe with
               // low durability or different quality) so that the player can sell matching items that are slightly
               // different to the actual trade item (most useful for selling high-quality items for extra)
               for (ItemStack customerVariant : customerVariants) {

                  if (currentSlot >= maxSlots)
                     break;

                  addTradeSlot(tradeItem.createCustomerSellVariant(customerVariant), currentSlot, gridX, gridY);
                  currentSlot++;
               }
            } else {
               // add a regular trade slot to show what the vendor is buying (customer probably doesn't have anything to
               // sell if they didn't have any item variants)
               addTradeSlot(tradeItem, currentSlot, gridX, gridY);
               currentSlot++;
            }
         } else {
            addTradeSlot(tradeItem, currentSlot, gridX, gridY);
            currentSlot++;
         }
      }

      while (currentSlot < maxSlots) {
         addEmptyTradeSlot(currentSlot, gridX, gridY);
         currentSlot++;
      }
   }

   private void addTradeSlot(TradeItem tradeItem, int slotIndex, int gridX, int gridY) {
      int x = gridX + (slotIndex % TRADE_SLOT_COLUMNS) * TRADE_SLOT_SPACING;
      int y = gridY + (slotIndex / TRADE_SLOT_COLUMNS) * TRADE_SLOT_SPACING;
      addTradeSlot(new TradeSlotWidget(this, x, y, slotIndex, tradeItem, this::getOnClicked));
   }

   private void addEmptyTradeSlot(int slotIndex, int gridX, int gridY) {
      int x = gridX + (slotIndex % TRADE_SLOT_COLUMNS) * TRADE_SLOT_SPACING;
      int y = gridY + (slotIndex / TRADE_SLOT_COLUMNS) * TRADE_SLOT_SPACING;
      addTradeSlot(new EmptyTradeSlotWidget(x, y, slotIndex));
   }

   private <T extends AbstractWidget & ITradeSlot> void addTradeSlot(T tradeSlot) {
      tradeSlots.add(tradeSlot);
      addRenderableWidget(tradeSlot);
   }

   @Override
   protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
      graphics.blit(
            RenderType::guiTextured,
            MENU_TEXTURE,
            leftPos,
            topPos,
            0.0F,
            0.0F,
            this.imageWidth,
            this.imageHeight,
            384,
            384);

      // the background texture has no slots painted on it, since the inventory only shows on some tabs
      for (Slot slot : menu.slots) {
         if (slot.isActive())
            SlotFrameRenderer.render(graphics, leftPos + slot.x, topPos + slot.y);
      }
   }

   @Override
   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
      // graphics.drawString(font, title, titleLabelX, titleLabelY, Colors.MENU_TEXT_DARK, false);

      // the inventory heading would otherwise sit on its own above nothing
      graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, Colors.MENU_TEXT_DARK, false);

      renderVendorCurrency(graphics);
   }

   private void renderVendorCurrency(GuiGraphics graphics) {
      String amount = String.valueOf(menu.getVendorCurrency().availableCurrency());

      graphics.renderItem(currencyIcon, vendorCurrencyIconX(), CONTENT_MARGIN_Y);
      // centred on the icon
      int textY = CONTENT_MARGIN_Y + (CURRENCY_ICON_SIZE - font.lineHeight) / 2 + 1;
      graphics.drawString(font, amount, vendorCurrencyAmountX(), textY, Colors.MENU_TEXT_DARK, false);
   }

   private int vendorCurrencyIconX() {
      return gridRight + VENDOR_CURRENCY_RIGHT_MARGIN;
   }

   private int vendorCurrencyAmountX() {
      return gridRight + VENDOR_CURRENCY_RIGHT_MARGIN + CURRENCY_ICON_SIZE + CURRENCY_ICON_TEXT_GAP;
   }

   private boolean isHoveringVendorCurrency(int mouseX, int mouseY) {
      int width =
            CURRENCY_ICON_SIZE + CURRENCY_ICON_TEXT_GAP
                  + this.font.width(String.valueOf(menu.getVendorCurrency().availableCurrency()));
      return isHovering(vendorCurrencyIconX(), CONTENT_MARGIN_Y, width, CURRENCY_ICON_SIZE, mouseX, mouseY);
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);

      renderTooltip(graphics, mouseX, mouseY);

      if (isHoveringVendorCurrency(mouseX, mouseY)) {
         Component amount =
               CurrencyItem.amountTranslation(menu.getVendorCurrency().availableCurrency()).withColor(Colors.COIN);
         Component tooltip = Component.translatable("menu.trading.tooltip.vendor_currency", amount);
         graphics.renderTooltip(font, tooltip, mouseX, mouseY);
      }
   }

   @Override
   public void refresh() {

   }

   public void receiveTradeSlotUpdated(int sequence, int slot, int newStock, int newAvailableVendorCurrency) {

      if (sequence != this.sequence)
         return;

      // not looked up from the slot widgets, since those are in a different order when selling
      TradeItem tradeItem = menu.lookUpSlot(slot);
      if (tradeItem != null)
         tradeItem.stock(newStock);
      menu.getVendorCurrency().availableCurrency(newAvailableVendorCurrency);
   }

   public void receiveVendorTradeAdded(TradeItem newTradeItem) {
      menu.getTradeItems().add(newTradeItem);

      // do not rebuild the slots if the player is still selling (it may mess up the slot order)
      if (tradeDirection == TradeDirection.BUY)
         rebuildTradeSlots();
   }
}
