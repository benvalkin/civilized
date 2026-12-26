package com.uncreated.civilized.ui.components.widget;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class CarriedSlotIconWidget extends AbstractWidget {

   public static final int SIZE = 16;

   private final Identifier sprite;

   public CarriedSlotIconWidget(int x, int y, Identifier sprite, Component tooltip) {
      super(x, y, SIZE, SIZE, tooltip);
      this.sprite = sprite;
      setTooltip(Tooltip.create(tooltip));
      active = false; // never takes clicks, but still shows its tooltip
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, getX(), getY(), SIZE, SIZE);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
