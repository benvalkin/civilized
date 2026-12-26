package com.uncreated.civilized.ui.components.widget;

import com.uncreated.civilized.core.recruitment.Impression;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** A visitor's impression of the settlement, as a percentage of what they need to join. */
public class CompactImpressionWidget extends AbstractWidget {

   private static final String WIDEST_TEXT = "100%";

   private final Font font;
   private final Impression impression;
   private int color = 0xff8a86b5;
   private boolean shadow = true;

   public CompactImpressionWidget(Font font, int x, int y, int width, VillagerInfo visitor, Impression impression) {
      super(x, y, width, font.lineHeight, Component.literal(percentage(impression) + "%"));
      this.font = font;
      this.impression = impression;
      setTooltip(Tooltip.create(tooltipFor(visitor)));
   }

   public CompactImpressionWidget lightMode() {
      this.shadow = false;
      this.color = 0xff6c67ab;
      return this;
   }

   public static int widgetMaxWidth(Font font) {
      return font.width(WIDEST_TEXT);
   }

   private static int percentage(Impression impression) {
      float progress = Math.min(1, (float) impression.total() / Math.max(impression.required(), 1));
      return (int) (progress * 100);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      // right aligned so that the '%' symbol is always in the same place
      int textX = getRight() - font.width(getMessage());
      graphics.text(font, getMessage(), textX, getY(), color, shadow);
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
