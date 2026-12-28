package com.uncreated.civilized.ui.components.widget;

import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;

public class ItemQuantitySelectorWidget extends ItemDisplayWidget {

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
      this.slot.getItem().setCount(initialAmount); // need to explicitly set the count otherwise stack may be capped at
                                                   // item's max stack size
      this.allowZeroQuantity = false;
   }

   public ItemQuantitySelectorWidget allowZeroQuantity() {
      this.allowZeroQuantity = true;
      return this;
   }

   public void setItemAndQuantity(ItemStack itemStack, int quantity) {
      slot.set(itemStack.copy());
      this.slot.getItem().setCount(quantity);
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
      int newQuantity = slot.getItem().getCount() + changeSigned;

      int minQuantity = allowZeroQuantity ? 0 : 1;
      newQuantity = Math.clamp(newQuantity, minQuantity, 999);
      slot.getItem().setCount(newQuantity);

      onAmountChanged.accept(slot.getItem().getCount());

      return true;
   }
}
