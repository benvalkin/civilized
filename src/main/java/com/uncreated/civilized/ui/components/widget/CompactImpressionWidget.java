package com.uncreated.civilized.ui.components.widget;

import com.uncreated.civilized.core.recruitment.Impression;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** A visitor's impression of the settlement, as a number over a bar that fills up to what they need to join. */
public class CompactImpressionWidget extends AbstractWidget {

   private static final int ROW_GAP = 1;
   private static final int BAR_HEIGHT = 2;
   private static final int IMPRESSION_BAR_COLOR = 0xff8a86b5;

   private final Font font;
   private final Impression impression;

   public CompactImpressionWidget(Font font, int x, int y, int width, VillagerInfo visitor, Impression impression) {
      super(x, y, width, heightFor(font), Component.literal(String.valueOf(impression.total())));
      this.font = font;
      this.impression = impression;
      setTooltip(Tooltip.create(tooltipFor(visitor)));
   }

   public static int heightFor(Font font) {
      return font.lineHeight + 1 + ROW_GAP;
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      renderBar(graphics);
      graphics.drawString(font, getMessage(), getX(), getY(), Colors.TEXT_DARK_MUTED, false);
   }

   private void renderBar(GuiGraphics graphics) {
      int barWidth = getRight() - getX();
      // digits only use the top 7 rows of a line, so the bar can sit just under them
      int barStartY = getY() + font.lineHeight - 1;
      float progress = Math.min(1, (float) impression.total() / Math.max(impression.required(), 1));
      int filledWidth = Math.round(barWidth * progress);

      graphics.fill(getX(), barStartY, getX() + filledWidth, barStartY + BAR_HEIGHT, IMPRESSION_BAR_COLOR);
   }

   private Component tooltipFor(VillagerInfo visitor) {
      MutableComponent tooltip = impression.breakdown().append("\n\n");
      if (impression.isWillingToJoin())
         return tooltip.append(impression.willingTooltip(visitor));

      return tooltip.append(impression.notWillingTooltip(visitor));
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
