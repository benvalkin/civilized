package com.uncreated.civilized.ui.menu.building.residence.artisan;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.production.bills.ProductionBill;
import com.uncreated.civilized.core.building.production.bills.ProductionType;
import com.uncreated.civilized.core.building.state.artisan.ArtisanHouseState;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.networking.packets.LoadDefaultProductionBills;
import com.uncreated.civilized.networking.packets.SaveProductionBill;
import com.uncreated.civilized.ui.components.IListViewBuilder;
import com.uncreated.civilized.ui.components.ScrollListView;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.ABuildingScreenTab;
import com.uncreated.civilized.ui.menu.building.widgets.ProductionBillListViewWidget;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class ManageProductionBillsTab extends ABuildingScreenTab {

   private final ITabHost tabHost;
   private final AbstractContainerScreen<?> screen;
   private final Button addProductionBill;
   private final ProductionType productionType;
   private final EditProductionBillLayout editBillLayout;
   @Nullable
   private ScrollListView<ProductionBill, ProductionBillListViewWidget> scrollView;

   public ManageProductionBillsTab(
         ITabHost tabHost,
         Font font,
         BuildingScreenContext context,
         ProductionType productionType,
         EditProductionBillLayout editBillLayout,
         AbstractContainerScreen<?> screen) {
      super(tabHost, font, productionType.heading(), context);
      this.tabHost = tabHost;
      this.screen = screen;
      this.productionType = productionType;
      this.editBillLayout = editBillLayout;

      addProductionBill =
            Button.builder(
                  Component.translatable("menu.building.residence.production_bills.add_bill.description"),
                  this::onAddBill)
                  .pos(getX() + width - 80, getBottom() - 20)
                  .size(80, 20)
                  .tooltip(
                        Tooltip.create(
                              Component.translatable("menu.building.residence.production_bills.add_bill.tooltip")))
                  .build();

      ArtisanHouseState state = (ArtisanHouseState) context.building().getState();
      if (state.getProductionBills(productionType).isEmpty())
         ClientPacketDistributor.sendToServer(new LoadDefaultProductionBills(context.building().getBuildingId()));

      refresh();
   }

   private void onAddBill(Button button) {
      openEditBillTab(SaveProductionBill.NEW_BILL);
   }

   private void openEditBillTab(int billIndex) {
      tabHost.changeTab(
            new EditProductionBillTab(
                  tabHost,
                  font,
                  context,
                  screen,
                  productionType,
                  editBillLayout,
                  billIndex,
                  () -> tabHost.changeTab(
                        new ManageProductionBillsTab(tabHost, font, context, productionType, editBillLayout, screen))));
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);

      if (scrollView != null)
         scrollView.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      else
         graphics.textWithWordWrap(
               font,
               Component.translatable("menu.building.residence.production_bills.heading.empty"),
               getX(),
               getY() + 15,
               width,
               Colors.MENU_TEXT_DARK,
               false);

      addProductionBill.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      List<GuiEventListener> children = new ArrayList<>();
      children.add(addProductionBill);
      children.add(scrollView);
      children.addAll(scrollView.children());
      return children;
   }

   private ScrollListView<ProductionBill, ProductionBillListViewWidget> createScrollView(
         List<ProductionBill> productionBills) {
      final int elementHeight = 22;

      ArtisanHouseState state = (ArtisanHouseState) context.building().getState();
      List<VillagerInfo> workers = BuildingUtil.getWorkers(context.building(), ClientVillagerStore.INSTANCE);
      int maxWorkedBills = state.getMaxWorkedBills(ClientVillagerStore.INSTANCE);
      List<ProductionBill> enabledBills = productionBills.stream().filter(ProductionBill::isEnabled).toList();
      int producibleBills = Math.min(maxWorkedBills, enabledBills.size());
      Set<ProductionBill> producibleBillsSet = new HashSet<>(enabledBills.subList(0, producibleBills));

      return new ScrollListView<>(getX(), getY() + 20, width, height - 45, elementHeight, new IListViewBuilder<>() {

         @Override
         public List<ProductionBill> provideModelData() {
            return productionBills;
         }

         @Override
         public ProductionBillListViewWidget buildElementWidgetFromModel(
               int elementIndex,
               ProductionBill productionBill,
               int elementX,
               int elementY,
               int elementWidth,
               int elementHeight,
               int elementSpacing) {
            @Nullable
            Component waitingReason = null;

            if (!productionBill.isEnabled()) {
               waitingReason = Component.translatable("menu.building.residence.production_bills.disabled");
            } else if (!workers.isEmpty() && !producibleBillsSet.contains(productionBill)) {
               waitingReason =
                     Component.translatable(
                           "menu.building.residence.production_bills.waiting",
                           workers.getFirst().getFirstName(),
                           maxWorkedBills);
            }

            return new ProductionBillListViewWidget(
                  elementX,
                  elementY,
                  elementWidth,
                  elementHeight,
                  font,
                  productionBill,
                  elementIndex,
                  context.building(),
                  waitingReason,
                  () -> openEditBillTab(elementIndex));
         }
      });
   }

   @Override
   public void refresh() {

      ArtisanHouseState state = (ArtisanHouseState) context.building().getState();
      scrollView = createScrollView(state.getProductionBills(productionType));
   }
}
