package com.uncreated.civilized.ui.components.multiline;

import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;
import net.minecraft.util.FormattedCharSequence;

/** Text that wraps at a maximum width. Unlike vanilla's multi-line text, its shadow can be turned off. */
public class ImprovedMultiLineTextWidget extends AbstractWidget {

   private final Font font;
   private int maxWidth = Integer.MAX_VALUE;
   private int color = CommonColors.WHITE;
   private boolean centered = false;
   private boolean dropShadows = true;
   private List<FormattedCharSequence> lines;

   public ImprovedMultiLineTextWidget(int x, int y, Component message, Font font) {
      super(x, y, 0, 0, message);
      this.font = font;
      this.active = false;
      updateLines();
   }

   private void updateLines() {
      lines = font.split(getMessage(), maxWidth);
      width = 0;
      for (FormattedCharSequence line : lines)
         width = Math.max(width, font.width(line));
      height = lines.size() * font.lineHeight;
   }

   @Override
   public void setMessage(Component message) {
      super.setMessage(message);
      updateLines();
   }

   public ImprovedMultiLineTextWidget setMaxWidth(int maxWidth) {
      this.maxWidth = maxWidth;
      updateLines();
      return this;
   }

   public ImprovedMultiLineTextWidget setColor(int color) {
      this.color = color;
      return this;
   }

   /** Centers the lines relative to the longest one, which still starts at the widget's x position. */
   public ImprovedMultiLineTextWidget setCentered(boolean centered) {
      this.centered = centered;
      return this;
   }

   public ImprovedMultiLineTextWidget dropShadows(boolean enabled) {
      this.dropShadows = enabled;
      return this;
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      int lineY = getY();
      for (FormattedCharSequence line : lines) {
         int lineX = centered ? getX() + width / 2 - font.width(line) / 2 : getX();
         graphics.text(font, line, lineX, lineY, color, dropShadows);
         lineY += font.lineHeight;
      }
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
   }
}
