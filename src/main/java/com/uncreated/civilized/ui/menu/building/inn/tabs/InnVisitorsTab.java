package com.uncreated.civilized.ui.menu.building.inn.tabs;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.uncreated.civilized.core.building.ClientBuildingStore;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.recruitment.Impression;
import com.uncreated.civilized.core.recruitment.StatefulImpressionValues;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.networking.packets.RequestVisitorImpressionStates;
import com.uncreated.civilized.ui.components.widget.CompactImpressionWidget;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.ABuildingScreenTab;
import com.uncreated.civilized.ui.menu.building.inn.IVisitorImpressionStatesListener;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;

public class InnVisitorsTab extends ABuildingScreenTab implements IVisitorImpressionStatesListener {

   private static final int LIST_TOP = 35;
   private static final int ROW_HEIGHT = 12;
   private static final int IMPRESSION_WIDTH = 40;

   private List<VillagerInfo> visitors;
   private List<CompactImpressionWidget> impressions = List.of();
   private int hospitalityRequestId;

   public InnVisitorsTab(ITabHost tabHost, Font font, BuildingScreenContext context) {
      super(tabHost, font, Component.literal("Visitors"), context);
      refresh();
   }

   @Override
   public void receiveVisitorImpressionStates(int requestId, Map<UUID, StatefulImpressionValues> results) {
      if (requestId != hospitalityRequestId)
         return;

      impressions = new ArrayList<>();
      for (int i = 0; i < visitors.size(); i++) {
         VillagerInfo visitor = visitors.get(i);
         StatefulImpressionValues values = results.get(visitor.getVillagerId());
         if (values == null)
            continue;

         Impression impression =
               Impression.compute(
                     visitor,
                     values.hospitality(),
                     values.moodLevel(),
                     context.settlement().getSettlementId(),
                     ClientBuildingStore.INSTANCE,
                     ClientVillagerStore.INSTANCE);
         impressions.add(
               new CompactImpressionWidget(
                     font,
                     getRight() - IMPRESSION_WIDTH - 10,
                     rowY(i),
                     IMPRESSION_WIDTH,
                     visitor,
                     impression).lightMode());
      }
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);
      if (visitors.isEmpty()) {
         graphics.textWithWordWrap(
               font,
               Component.translatable("menu.building.inn.visitors.count.heading.empty"),
               getX(),
               getY() + 20,
               width,
               Colors.MENU_TEXT_DARK,
               false);
         return;
      }

      graphics.text(
            font,
            Component.translatable("menu.building.inn.visitors.count.heading"),
            getX(),
            getY() + 20,
            Colors.MENU_TEXT_DARK,
            false);

      for (int i = 0; i < visitors.size(); i++) {

         VillagerInfo visitor = visitors.get(i);
         graphics.text(
               font,
               Component.literal(visitor.getFullName()),
               getX() + 8,
               rowY(i),
               Colors.MENU_TEXT_DARK,
               false);
      }

      for (CompactImpressionWidget impression : impressions)
         impression.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   private int rowY(int index) {
      return getY() + LIST_TOP + index * ROW_HEIGHT;
   }

   @Override
   public List<? extends GuiEventListener> children() {
      return List.of();
   }

   private List<VillagerInfo> createVisitorsList() {
      return BuildingUtil.getVisitors(context.building(), ClientVillagerStore.INSTANCE);
   }

   @Override
   public void refresh() {
      visitors = createVisitorsList();
      // hospitality is only kept on the server, and the settlement's attractiveness may have changed too
      hospitalityRequestId = RequestVisitorImpressionStates.nextRequestId();
      ClientPacketDistributor
            .sendToServer(new RequestVisitorImpressionStates(hospitalityRequestId, context.building().getBuildingId()));
   }
}
