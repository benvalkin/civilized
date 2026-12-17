package com.uncreated.civilized.ui.menu.villager;

import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;

public class MoodModifierRowWidget extends AbstractWidget {

   public static final int HEIGHT = 12;
   private static final int PADDING_X = 10;

   private final Font font;
   private final ActiveMoodModifier modifier;

   public MoodModifierRowWidget(int x, int y, int width, Font font, ActiveMoodModifier modifier) {
      super(x, y, width, HEIGHT, modifier.headline());
      this.font = font;
      this.modifier = modifier;
      setTooltip(Tooltip.create(modifier.description()));
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int textY = getY() + (HEIGHT - font.lineHeight) / 2 + 1;
      graphics.drawString(font, getMessage(), getX() + PADDING_X, textY, Colors.TEXT_LIGHT_MUTED);

      String value = String.format("%+d", modifier.value());

      int valueColour;
      if (modifier.value() == 0 || modifier.intrinsic()) {
         valueColour = Colors.TEXT_LIGHT_MUTED;
      } else if (modifier.value() > 0) {
         valueColour = Colors.VALIDATION_SUCCESS;
      } else {
         valueColour = Colors.VALIDATION_ERROR;
      }

      graphics.drawString(font, value, getRight() - PADDING_X - font.width(value), textY, valueColour);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
