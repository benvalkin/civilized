package com.uncreated.civilized.ui.components.buttons;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;

public class TransparentButton extends Button {

   public TransparentButton(Builder builder) {
      super(builder);
   }

   @Override
   protected void extractContents(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float a) {
      // omit blit sprites
      extractDefaultLabel(extractor.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
   }
}
