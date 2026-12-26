package com.uncreated.civilized.ui.components.widget;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.uncreated.civilized.core.settlement.tax.TaxCollector;
import com.uncreated.civilized.core.settlement.tax.TaxRate;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.item.CurrencyItem;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class TaxBreakdownWidget extends AbstractWidget {

   private final Font font;
   private final TaxRate taxRate;
   private final int socialClass;
   private final int totalTaxPerCycle;
   private final int taxPerResident;
   private int workers;
   private int soldiers;
   private int homemakers;
   private int unemployed;

   private int textColor = Colors.TEXT_LIGHT;
   private int coinColor = Colors.COIN;
   private boolean shadow = true;

   public TaxBreakdownWidget(Font font, int x, int y, Collection<VillagerInfo> residents, TaxRate taxRate) {
      super(x, y, 0, font.lineHeight, Component.empty());
      this.font = font;
      this.taxRate = taxRate;
      this.socialClass = residents.stream().mapToInt(VillagerInfo::getSocialClass).findFirst().orElse(0);
      this.taxPerResident =
            Math.round(
                  TaxCollector.getDailyTaxForResidentSocialClass(socialClass) * taxRate.rateMultiplier()
                        * TaxCollector.TAX_COLLECTION_INTERVAL_DAYS);

      for (VillagerInfo resident : residents) {
         if (resident.isChild())
            continue;

         if (resident.getOccupation().is(VillagerOccupations.SOLDIER))
            soldiers++;
         else if (resident.isHomemaker())
            homemakers++;
         else if (resident.getOccupation().is(VillagerOccupations.UNEMPLOYED))
            unemployed++;
         else if (TaxCollector.getBaseDailyTaxForResident(resident) > 0)
            workers++;
      }

      totalTaxPerCycle = workers * taxPerResident;

      setWidth(font.width(label()));
   }

   public TaxBreakdownWidget lightMode() {
      this.shadow = false;
      this.textColor = Colors.MENU_TEXT_DARK;
      this.coinColor = Colors.COIN_DARK;
      return this;
   }

   private Component label() {
      Component amount = CurrencyItem.amountTranslation(totalTaxPerCycle).withColor(coinColor);
      return Component.translatable("menu.tax_breakdown.taxes", amount);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      graphics.text(font, label(), getX(), getY(), textColor, shadow);

      if (isHovered())
         graphics.setComponentTooltipForNextFrame(font, buildTooltip(), mouseX, mouseY);
   }

   private List<Component> buildTooltip() {
      List<Component> lines = new ArrayList<>();

      Component perResident = tooltipAmount(taxPerResident);
      lines.add(Component.translatable("menu.tax_breakdown.per_resident", perResident, taxRate.translation()));

      if (socialClass > 0 && socialClass < VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         lines.add(
               Component
                     .translatable(
                           "menu.tax_breakdown.tax_level",
                           VillagerInfo.getSocialClassTranslation(socialClass).copy().withColor(Colors.SOCIAL_CLASS))
                     .withColor(Colors.TEXT_LIGHT_MUTED));

      lines.add(
            Component
                  .translatable(
                        "menu.tax_breakdown.workers",
                        Component.literal(String.valueOf(workers)).withColor(Colors.VALIDATION_SUCCESS))
                  .withColor(Colors.TEXT_LIGHT_MUTED));
      if (soldiers > 0)
         lines.add(exemptLine("menu.tax_breakdown.soldiers", soldiers));
      if (homemakers > 0)
         lines.add(exemptLine("menu.tax_breakdown.homemakers", homemakers));
      if (unemployed > 0)
         lines.add(exemptLine("menu.tax_breakdown.unemployed", unemployed));

      lines.add(
            Component.translatable(
                  "menu.tax_breakdown.total",
                  workers,
                  tooltipAmount(taxPerResident),
                  tooltipAmount(totalTaxPerCycle)));
      return lines;
   }

   private static Component exemptLine(String key, int count) {
      return Component.translatable(key, count).withColor(Colors.TEXT_LIGHT_MUTED);
   }

   private static MutableComponent tooltipAmount(int amount) {
      // tooltips have a dark background, so the lighter coin colour is always used here
      return Component.literal(String.valueOf(amount)).withColor(Colors.COIN);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
