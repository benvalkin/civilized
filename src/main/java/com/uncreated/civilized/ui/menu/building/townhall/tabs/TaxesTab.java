package com.uncreated.civilized.ui.menu.building.townhall.tabs;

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
import com.uncreated.civilized.item.CurrencyItem;
import com.uncreated.civilized.networking.packets.SetSettlementTaxRate;
import com.uncreated.civilized.ui.components.widget.ArrowSelectorWidget;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.ABuildingScreenTab;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class TaxesTab extends ABuildingScreenTab {

   private static final int ROWS_TOP = 35;
   private static final int ROW_HEIGHT = 22;
   private static final int SELECTOR_X = 86;
   private static final int SELECTOR_WIDTH = 90;
   private static final int SELECTOR_HEIGHT = 16;
   private static final int AMOUNT_X = SELECTOR_X + SELECTOR_WIDTH + 10;

   private final List<ArrowSelectorWidget<TaxRate>> selectors = new ArrayList<>();
   private boolean canManage;
   private int nextCollectionAmount;
   private long daysUntilCollection;

   public TaxesTab(ITabHost tabHost, Font font, BuildingScreenContext context) {
      super(tabHost, font, Component.translatable("menu.building.town_hall.taxes.tab.heading"), context);
      refresh();
   }

   @Override
   public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
      super.renderWidget(graphics, mouseX, mouseY, partialTicks);

      Component subHeading =
            Component.translatable(
                  canManage ? "menu.building.town_hall.taxes.heading"
                        : "menu.building.town_hall.taxes.heading.governors_only");
      graphics.drawWordWrap(font, subHeading, getX(), getY() + 15, width, Colors.MENU_TEXT_DARK, false);

      Set<VillagerInfo> citizens = ClientVillagerStore.INSTANCE.getCitizens(context.settlement().getSettlementId());

      for (int socialClass = 1; socialClass <= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL; socialClass++) {
         int rowY = rowY(socialClass);
         int textY = rowY + (SELECTOR_HEIGHT - font.lineHeight) / 2 + 1;

         int socialClassFinal = socialClass;
         int numberOfTaxPayers =
               (int) citizens.stream()
                     .filter(
                           v -> v.getSocialClass() == socialClassFinal
                                 && TaxCollector.getBaseDailyTaxForResident(v) > 0)
                     .count();

         graphics.drawString(
               font,
               Component.translatable("menu.building.town_hall.taxes.class." + socialClass, numberOfTaxPayers),
               getX(),
               textY,
               Colors.MENU_TEXT_DARK,
               false);

         selectors.get(socialClass - 1).render(graphics, mouseX, mouseY, partialTicks);

         Component perWorker = CurrencyItem.amountTranslation(getTaxPerWorker(socialClass)).withColor(Colors.COIN_DARK);
         graphics.drawString(
               font,
               Component.translatable("menu.building.town_hall.taxes.per_worker", perWorker),
               getX() + AMOUNT_X,
               textY,
               Colors.MENU_TEXT_DARK,
               false);
      }

      Component amount = CurrencyItem.amountTranslation(nextCollectionAmount).withColor(Colors.COIN_DARK);
      graphics.drawString(
            font,
            Component.translatable("menu.building.town_hall.taxes.next_collection", amount, timeUntilCollection()),
            getX(),
            getBottom() - 13,
            Colors.MENU_TEXT_DARK,
            false);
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

   private int rowY(int socialClass) {
      return getY() + ROWS_TOP + (socialClass - 1) * ROW_HEIGHT;
   }

   private void requestTaxRate(int socialClass, TaxRate taxRate) {
      PacketDistributor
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

      long today = Minecraft.getInstance().level.getDayTime() / 24000;
      daysUntilCollection = state.getNextTaxCollectionDay() - today;

      List<TaxRate> taxRates = List.of(TaxRate.values());
      selectors.clear();
      for (int socialClass = 1; socialClass <= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL; socialClass++) {
         int rowSocialClass = socialClass;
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
                     taxRate -> requestTaxRate(rowSocialClass, taxRate));
         selector.active = canManage;
         selectors.add(selector);
      }
   }
}
