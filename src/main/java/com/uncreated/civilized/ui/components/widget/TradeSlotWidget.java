package com.uncreated.civilized.ui.components.widget;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.uncreated.civilized.core.trading.TradeDirection;
import com.uncreated.civilized.core.trading.TradeItem;
import com.uncreated.civilized.item.CurrencyItem;
import com.uncreated.civilized.ui.components.SlotFrameRenderer;
import com.uncreated.civilized.ui.menu.trading.TradingMenuScreen;
import com.uncreated.civilized.ui.style.Colors;

import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

public class TradeSlotWidget extends AbstractWidget implements ITradeSlot {

   public static final int SIZE = 16;
   /** The same white overlay vanilla draws over a hovered slot. */
   private static final int SLOT_HIGHLIGHT_COLOR = 0x80FFFFFF;
   /** Greys out the slot when not even one trade can be made. */
   private static final int UNAVAILABLE_COLOR = 0x80404040;

   private final TradingMenuScreen parentScreen;
   @Getter
   private final int slot;
   @Getter
   private final TradeItem tradeItem;
   private final Consumer<TradeSlotWidget> onClicked;

   public TradeSlotWidget(
         TradingMenuScreen parentScreen,
         int x,
         int y,
         int slot,
         TradeItem tradeItem,
         Consumer<TradeSlotWidget> onClicked) {
      super(x, y, SIZE, SIZE, Component.empty());
      this.slot = slot;
      this.tradeItem = tradeItem;
      this.parentScreen = parentScreen;
      this.onClicked = onClicked;
   }

   public Optional<UnavailableReason> checkUnavailable() {
      if (parentScreen.getTradeDirection() == TradeDirection.BUY) {
         if (tradeItem.wholeTrades(tradeItem.stock()) <= 0)
            return Optional.of(UnavailableReason.VENDOR_OUT_OF_STOCK);
         if (!customerCanAfford())
            return Optional.of(UnavailableReason.CUSTOMER_CANNOT_AFFORD);
         if (parentScreen.getMenu().countCustomerInventorySpaceForItem(tradeItem.item()) < tradeItem.quantityPerTrade())
            return Optional.of(UnavailableReason.CUSTOMER_INVENTORY_FULL);
      } else {
         if (!customerHasEnoughToSell())
            return Optional.of(UnavailableReason.CUSTOMER_OUT_OF_STOCK);
         if (!vendorCanAfford())
            return Optional.of(UnavailableReason.VENDOR_CANNOT_AFFORD);
      }

      return Optional.empty();
   }

   public enum UnavailableReason {
      VENDOR_OUT_OF_STOCK, VENDOR_CANNOT_AFFORD, CUSTOMER_OUT_OF_STOCK, CUSTOMER_CANNOT_AFFORD, CUSTOMER_INVENTORY_FULL,
   }

   private boolean customerCanAfford() {
      return CurrencyItem.countCurrency(parentScreen.getMenu().getCustomer()) >= tradeItem.buyPrice();
   }

   private boolean customerHasEnoughToSell() {
      return tradeItem.wholeTrades(parentScreen.getMenu().countCustomerItems(tradeItem.item())) > 0;
   }

   private boolean vendorCanAfford() {
      return parentScreen.getMenu().getVendorCurrency().availableCurrency() >= tradeItem.sellPrice();
   }

   @Override
   public void onClick(double mouseX, double mouseY) {
      onClicked.accept(this);
   }

   /**
    * The unavailable grey overlay needs to be drawn at a custom Z coordinate which is above the item (z ≈ 150) so it
    * greys it out, but below the tooltip (z = 400) so it doesn't cover it.
    */
   private static final int UNAVAILABLE_OVERLAY_Z = 180;

   @Override
   protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

      SlotFrameRenderer.render(graphics, getX(), getY());

      Optional<UnavailableReason> unavailableReason = checkUnavailable();
      boolean isAvailable = unavailableReason.isEmpty();

      if (isHovered() && isAvailable)
         graphics.fill(getX(), getY(), getX() + SIZE, getY() + SIZE, SLOT_HIGHLIGHT_COLOR);

      if (tradeItem.item().isEmpty())
         return;

      graphics.renderItem(tradeItem.item(), getX(), getY());
      if (tradeItem.quantityPerTrade() > 1) {
         graphics.renderItemDecorations(
               parentScreen.getFont(),
               tradeItem.item(),
               getX(),
               getY(),
               String.valueOf(tradeItem.quantityPerTrade()));
      }

      if (!isAvailable)
         graphics.fill(
               RenderType.GUI,
               getX(),
               getY(),
               getX() + SIZE,
               getY() + SIZE,
               UNAVAILABLE_OVERLAY_Z,
               UNAVAILABLE_COLOR);

      if (isHovered())
         renderTradeTooltip(graphics, mouseX, mouseY, unavailableReason.orElse(null));
   }

   // The item's usual tooltip, followed by price/stock etc.

   private void renderTradeTooltip(
         GuiGraphics graphics,
         int mouseX,
         int mouseY,
         @Nullable UnavailableReason unavailableReason) {
      ItemStack item = tradeItem.item();
      List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), item));
      if (tradeItem.quantityPerTrade() > 1 && !lines.isEmpty()) {
         Component name = lines.getFirst();
         lines.set(
               0,
               Component.translatable("menu.trading.tooltip.quantity_and_name", tradeItem.quantityPerTrade(), name)
                     .withColor(Colors.TEXT_LIGHT_MUTED));
      }
      lines.add(createPriceLine());
      if (parentScreen.getTradeDirection() == TradeDirection.BUY)
         lines.add(createStockLine());

      if (unavailableReason != null) {
         lines.add(Component.empty());
         lines.add(createUnavailableReason(unavailableReason));
      }

      // drawn like vanilla draws an item's tooltip, so things like bundle contents and custom tooltip styles still show
      graphics.renderTooltip(
            parentScreen.getFont(),
            lines,
            item.getTooltipImage(),
            item,
            mouseX,
            mouseY,
            item.get(DataComponents.TOOLTIP_STYLE));
   }

   private Component createPriceLine() {
      if (parentScreen.getTradeDirection() == TradeDirection.BUY)
         return coinsTransaction(tradeItem.buyPrice());

      return coinsTransaction(tradeItem.sellPrice());
   }

   private @Nullable Component createUnavailableReason(UnavailableReason unavailableReason) {

      if (unavailableReason == UnavailableReason.VENDOR_CANNOT_AFFORD)
         return Component.translatable("menu.trading.tooltip.vendor_cannot_afford").withColor(Colors.VALIDATION_ERROR);

      if (unavailableReason == UnavailableReason.VENDOR_OUT_OF_STOCK)
         return Component.translatable("menu.trading.tooltip.out_of_stock").withColor(Colors.VALIDATION_ERROR);

      if (unavailableReason == UnavailableReason.CUSTOMER_CANNOT_AFFORD)
         return Component.translatable("menu.trading.tooltip.cannot_afford").withColor(Colors.VALIDATION_ERROR);

      if (unavailableReason == UnavailableReason.CUSTOMER_OUT_OF_STOCK)
         return Component.translatable("menu.trading.tooltip.nothing_to_sell").withColor(Colors.VALIDATION_ERROR);

      if (unavailableReason == UnavailableReason.CUSTOMER_INVENTORY_FULL)
         return Component.translatable("menu.trading.tooltip.inventory_full").withColor(Colors.VALIDATION_ERROR);
      return null;
   }

   private @NotNull MutableComponent coinsTransaction(int amount) {
      return CurrencyItem.amountTranslation(amount).withColor(Colors.COIN);
   }

   private Component createStockLine() {
      Component stock = Component.literal(String.valueOf(tradeItem.stock())).withColor(Colors.TRADE_STOCK);
      return Component.translatable("menu.trading.tooltip.stock", stock).withColor(Colors.TEXT_LIGHT_MUTED);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
