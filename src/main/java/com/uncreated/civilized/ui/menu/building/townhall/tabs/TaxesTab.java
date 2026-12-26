package com.uncreated.civilized.ui.menu.building.townhall.tabs;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.uncreated.civilized.core.building.ClientBuildingStore;
import com.uncreated.civilized.core.settlement.ClientSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.settlement.SettlementState;
import com.uncreated.civilized.core.settlement.tax.TaxCollector;
import com.uncreated.civilized.core.settlement.tax.TaxRate;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.item.CurrencyItem;
import com.uncreated.civilized.networking.packets.SetSettlementTaxRate;
import com.uncreated.civilized.ui.components.widget.ArrowSelectorWidget;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.ABuildingScreenTab;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class TaxesTab extends ABuildingScreenTab {

   private static final int ROWS_TOP = 35;
   private static final int ROW_HEIGHT = 22;
   private static final int SELECTOR_X = 86;
   private static final int SELECTOR_WIDTH = 90;
   private static final int SELECTOR_HEIGHT = 16;
   private static final int AMOUNT_X = SELECTOR_X + SELECTOR_WIDTH + 10;
   private static final int TOOLTIP_MAX_WIDTH = 170;

   private final List<ArrowSelectorWidget<TaxRate>> selectors = new ArrayList<>();
   private boolean canManage;
   private int nextCollectionAmount;
   private long daysUntilCollection;

   private TaxPayerBreakdown[] breakdowns = new TaxPayerBreakdown[VillagerInfo.MAX_SOCIAL_CLASS_LEVEL];

   public TaxesTab(ITabHost tabHost, Font font, BuildingScreenContext context) {
      super(tabHost, font, Component.translatable("menu.building.town_hall.taxes.tab.heading"), context);
      refresh();
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);

      Component subHeading =
            Component.translatable(
                  canManage ? "menu.building.town_hall.taxes.heading"
                        : "menu.building.town_hall.taxes.heading.governors_only");
      graphics.textWithWordWrap(font, subHeading, getX(), getY() + 15, width, Colors.MENU_TEXT_DARK, false);

      TaxPayerBreakdown hoveredBreakdown = null;

      for (int socialClass = 1; socialClass <= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL; socialClass++) {
         int rowY = rowY(socialClass);
         int textY = rowY + (SELECTOR_HEIGHT - font.lineHeight) / 2 + 1;

         TaxPayerBreakdown breakdown = breakdowns[socialClass - 1];

         Component classLabel =
               Component.translatable("menu.building.town_hall.taxes.class." + socialClass, breakdown.workers());
         graphics.text(font, classLabel, getX(), textY, Colors.MENU_TEXT_DARK, false);
         if (isTextHovered(mouseX, mouseY, getX(), textY, classLabel))
            hoveredBreakdown = breakdown;

         selectors.get(socialClass - 1).extractRenderState(graphics, mouseX, mouseY, partialTicks);

         Component perWorker = CurrencyItem.amountTranslation(getTaxPerWorker(socialClass)).withColor(Colors.COIN_DARK);
         graphics.text(
               font,
               Component.translatable("menu.building.town_hall.taxes.per_worker", perWorker),
               getX() + AMOUNT_X,
               textY,
               Colors.MENU_TEXT_DARK,
               false);
      }

      Component amount = CurrencyItem.amountTranslation(nextCollectionAmount).withColor(Colors.COIN_DARK);
      graphics.text(
            font,
            Component.translatable("menu.building.town_hall.taxes.next_collection", amount, timeUntilCollection()),
            getX(),
            getBottom() - 13,
            Colors.MENU_TEXT_DARK,
            false);

      // drawn last so that it renders above the selectors
      if (hoveredBreakdown != null)
         graphics.setTooltipForNextFrame(font, taxPayerBreakDownTooltip(hoveredBreakdown), mouseX, mouseY);
   }

   private boolean isTextHovered(int mouseX, int mouseY, int textX, int textY, Component text) {
      return mouseX >= textX && mouseX < textX + font.width(text) && mouseY >= textY - 1
            && mouseY < textY + font.lineHeight;
   }

   private TaxPayerBreakdown getTaxPayerBreakDown(Set<VillagerInfo> citizens, int socialClass) {
      int workers = 0;
      int soldiers = 0;
      int homemakers = 0;
      int unemployed = 0;

      // categorised the same way as TaxBreakdownWidget
      for (VillagerInfo citizen : citizens) {
         if (citizen.isChild() || citizen.getSocialClass() != socialClass)
            continue;

         if (citizen.getOccupation().is(VillagerOccupations.SOLDIER))
            soldiers++;
         else if (citizen.isHomemaker())
            homemakers++;
         else if (citizen.getOccupation().is(VillagerOccupations.UNEMPLOYED))
            unemployed++;
         else if (TaxCollector.getBaseDailyTaxForResident(citizen) > 0)
            workers++;
      }

      return new TaxPayerBreakdown(workers, soldiers, homemakers, unemployed);
   }

   private List<FormattedCharSequence> taxPayerBreakDownTooltip(TaxPayerBreakdown counts) {
      List<FormattedCharSequence> lines = new ArrayList<>();

      Component workers = Component.literal(String.valueOf(counts.workers())).withColor(Colors.VALIDATION_SUCCESS);
      lines.add(Component.translatable("menu.tax_breakdown.workers", workers).getVisualOrderText());
      if (counts.soldiers() > 0)
         lines.add(exemptLine("menu.tax_breakdown.soldiers", counts.soldiers()));
      if (counts.homemakers() > 0)
         lines.add(exemptLine("menu.tax_breakdown.homemakers", counts.homemakers()));
      if (counts.unemployed() > 0)
         lines.add(exemptLine("menu.tax_breakdown.unemployed", counts.unemployed()));

      Component exemptions = Component.translatable("menu.building.town_hall.taxes.exemptions");
      lines.add(FormattedCharSequence.EMPTY);
      lines.addAll(font.split(exemptions, TOOLTIP_MAX_WIDTH));
      return lines;
   }

   private static FormattedCharSequence exemptLine(String key, int count) {
      return Component.translatable(key, count).withColor(Colors.TEXT_LIGHT_MUTED).getVisualOrderText();
   }

   private Component timeUntilCollection() {
      if (daysUntilCollection <= 0)
         return Component.translatable("menu.building.town_hall.taxes.next_collection.today");
      if (daysUntilCollection == 1)
         return Component.translatable("menu.building.town_hall.taxes.next_collection.tomorrow");
      return Component.translatable("menu.building.town_hall.taxes.next_collection.days", daysUntilCollection);
   }

   private int getTaxPerWorker(int socialClass) {
      TaxRate taxRate = selectors.get(socialClass - 1).getSelected();
      return Math.round(
            TaxCollector.getDailyTaxForResidentSocialClass(socialClass) * taxRate.rateMultiplier()
                  * TaxCollector.TAX_COLLECTION_INTERVAL_DAYS);
   }

   private record TaxPayerBreakdown(int workers, int soldiers, int homemakers, int unemployed) {
   }

   private int rowY(int socialClass) {
      return getY() + ROWS_TOP + (socialClass - 1) * ROW_HEIGHT;
   }

   private void requestTaxRate(int socialClass, TaxRate taxRate) {
      ClientPacketDistributor
            .sendToServer(new SetSettlementTaxRate(context.settlement().getSettlementId(), socialClass, taxRate));
   }

   @Override
   public List<? extends GuiEventListener> children() {
      return selectors;
   }

   @Override
   public void refresh() {
      Settlement settlement =
            ClientSettlementsStore.INSTANCE.find(context.settlement().getSettlementId()).orElse(context.settlement());
      SettlementState state = settlement.getState();

      canManage = context.permissions().hasManageTaxesPermission(Minecraft.getInstance().player.getUUID());
      nextCollectionAmount =
            TaxCollector
                  .getNextCollectionAmount(settlement, ClientBuildingStore.INSTANCE, ClientVillagerStore.INSTANCE);

      long today = Minecraft.getInstance().level.getOverworldClockTime() / 24000;
      daysUntilCollection = state.getNextTaxCollectionDay() - today;

      Set<VillagerInfo> citizens = ClientVillagerStore.INSTANCE.getCitizens(context.settlement().getSettlementId());

      List<TaxRate> taxRates = List.of(TaxRate.values());
      selectors.clear();
      for (int socialClass = 1; socialClass <= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL; socialClass++) {
         int socialClassFinal = socialClass;

         breakdowns[socialClassFinal - 1] = getTaxPayerBreakDown(citizens, socialClassFinal);

         ArrowSelectorWidget<TaxRate> selector =
               new ArrowSelectorWidget<>(
                     getX() + SELECTOR_X,
                     rowY(socialClass),
                     SELECTOR_WIDTH,
                     SELECTOR_HEIGHT,
                     font,
                     taxRates,
                     taxRates.indexOf(state.getTaxRate(socialClass)),
                     TaxRate::translation,
                     taxRate -> requestTaxRate(socialClassFinal, taxRate));
         selector.active = canManage;
         selectors.add(selector);
      }
   }
}
