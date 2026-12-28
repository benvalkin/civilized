package com.uncreated.civilized.ui.components.widget;

import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;

public class ItemQuantitySelectorWidget extends ItemDisplayWidget {

   private int quantity;
   private boolean allowZeroQuantity;
   private final Consumer<Integer> onAmountChanged;

   public ItemQuantitySelectorWidget(
         int x,
         int y,
         ItemStack initialItem,
         int initialAmount,
         Consumer<Integer> onAmountChanged) {
      super(x, y, initialItem);
      this.onAmountChanged = onAmountChanged;
      this.allowZeroQuantity = false;
      setQuantity(initialAmount);
   }

   public ItemQuantitySelectorWidget allowZeroQuantity() {
      this.allowZeroQuantity = true;
      return this;
   }

   public void setItemAndQuantity(ItemStack itemStack, int quantity) {
      slot.set(itemStack.copy());
      setQuantity(quantity);
   }

   private void setQuantity(int quantity) {
      this.quantity = quantity;
      // need to explicitly set the count otherwise stack may be capped at item's max stack size. The count never goes
      // below 1, because an empty stack would not be rendered
      slot.getItem().setCount(Math.max(quantity, 1));
   }

   @Override
   protected String getCountText(ItemStack itemStack) {
      return String.valueOf(quantity);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {

      boolean isShiftKeyPressed = event.hasShiftDown();
      // In MC 26.3, this check refers to the Ctrl key on both Windows and Mac. It does not include Cmd.
      // If we need to backport this behaviour to 1.21.4, additional code is required for Mac, because Ctrl + Left Click
      // was always turned into a Right Click in that version, and hasControlDown checked for Cmd instead of Ctrl.
      boolean isCtrlPressed = event.hasControlDown();

      int change = 1;
      if (isShiftKeyPressed)
         change = 10;
      if (isCtrlPressed)
         change = 100;

      int direction = event.button() == InputConstants.MOUSE_BUTTON_LEFT ? 1 : -1;

      int changeSigned = change * direction;
      int newQuantity = quantity + changeSigned;

      int minQuantity = allowZeroQuantity ? 0 : 1;
      setQuantity(Math.clamp(newQuantity, minQuantity, 999));

      onAmountChanged.accept(quantity);

      return true;
   }
}
