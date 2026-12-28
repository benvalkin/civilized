package com.uncreated.civilized.client;

import com.uncreated.civilized.client.notifications.MessageTopLeftFeed;
import com.uncreated.civilized.client.renderer.BuildingBoundsDragTool;
import com.uncreated.civilized.client.renderer.BuildingBoundsVisualizer;
import com.uncreated.civilized.client.renderer.BuildingDetectionTool;
import com.uncreated.civilized.client.toast.SettlementNotificationToast;
import com.uncreated.civilized.core.notifications.NotificationChannel;
import com.uncreated.civilized.networking.packets.BuildingDetected;
import com.uncreated.civilized.networking.packets.BuildingPlacementRejected;
import com.uncreated.civilized.networking.packets.ListSettlementLoadouts;
import com.uncreated.civilized.networking.packets.ListSoldierEquipment;
import com.uncreated.civilized.networking.packets.LoadoutSavedResult;
import com.uncreated.civilized.networking.packets.OpenEstablishBuildingScreen;
import com.uncreated.civilized.networking.packets.ProductionBillPreview;
import com.uncreated.civilized.networking.packets.RequirementsChecked;
import com.uncreated.civilized.networking.packets.SettlementAccessLevelDenied;
import com.uncreated.civilized.networking.packets.ShowNotification;
import com.uncreated.civilized.networking.packets.TradeSlotUpdated;
import com.uncreated.civilized.networking.packets.VendorTradeAdded;
import com.uncreated.civilized.networking.packets.VillagerMoodModifiersUpdated;
import com.uncreated.civilized.networking.packets.VisitorHospitalityUpdated;
import com.uncreated.civilized.networking.packets.VisitorImpressionStatesResponse;
import com.uncreated.civilized.networking.packets.VisualizeBoundsInstruction;
import com.uncreated.civilized.ui.menu.building.ABuildingMenuScreen;
import com.uncreated.civilized.ui.menu.building.EstablishBuildingScreen;
import com.uncreated.civilized.ui.menu.building.IRequirementsCheckListener;
import com.uncreated.civilized.ui.menu.building.inn.IVisitorImpressionStatesListener;
import com.uncreated.civilized.ui.menu.building.military.ILoadoutListener;
import com.uncreated.civilized.ui.menu.building.military.tabs.ManageSoldierTab;
import com.uncreated.civilized.ui.menu.building.residence.artisan.EditProductionBillTab;
import com.uncreated.civilized.ui.menu.building.townhall.tabs.ManagePermissionsTab;
import com.uncreated.civilized.ui.menu.trading.TradingMenuScreen;
import com.uncreated.civilized.ui.menu.villager.VillagerMenu;
import com.uncreated.civilized.ui.menu.villager.VillagerScreen;
import com.uncreated.civilized.ui.menu.villager.tabs.MoodTab;
import com.uncreated.civilized.ui.tabs.ITabHost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Handlers for packets that reach into the client's screens. We have to have a client-only class to avoid crashing
 * dedicated servers since these handlers commonly reference client-only types.
 */
public final class ClientPacketHandlers {

   private ClientPacketHandlers() {
   }

   public static void receiveSettlementAccessLevelDenied(SettlementAccessLevelDenied packet, IPayloadContext context) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.gui.screen() instanceof ABuildingMenuScreen screen
            && screen.getCurrentTab() instanceof ManagePermissionsTab permissionsTab)
         permissionsTab.showError(packet.reason());
      // the player closed the screen or left the tab while the server was answering
      else if (minecraft.player != null)
         minecraft.player.sendOverlayMessage(packet.reason());
   }

   public static void receiveShowNotification(ShowNotification packet, IPayloadContext context) {

      if (packet.channel() == NotificationChannel.TOAST) {
         Minecraft.getInstance().gui.toastManager()
               .addToast(
                     new SettlementNotificationToast(
                           packet.headline(),
                           packet.detail(),
                           packet.severity(),
                           packet.icon()));
      } else if (packet.channel() == NotificationChannel.MESSAGE_TOP_LEFT) {
         MessageTopLeftFeed.INSTANCE.addMessage(packet.detail(), packet.severity(), packet.icon());
      }
   }

   public static void receiveProductionBillPreview(ProductionBillPreview packet, IPayloadContext context) {
      // the player may have left the edit tab or closed the screen while the server was answering
      if (Minecraft.getInstance().gui.screen() instanceof ABuildingMenuScreen screen
            && screen.getCurrentTab() instanceof EditProductionBillTab editTab)
         editTab.receivePreview(packet.sequence(), packet.resultItem(), packet.recipeAllowed());
   }

   public static void receiveBuildingPlacementRejected(BuildingPlacementRejected packet, IPayloadContext context) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null)
         player.sendOverlayMessage(packet.reason());

      BuildingBoundsDragTool.resetDragging();
      BuildingDetectionTool.receiveRejected(packet.highlight().orElse(null));
   }

   public static void receiveBuildingDetected(BuildingDetected packet, IPayloadContext context) {
      BuildingDetectionTool.receiveDetected(packet);
   }

   public static void receiveShowBoundsDetection(VisualizeBoundsInstruction packet, IPayloadContext context) {
      BuildingBoundsVisualizer.showFromPacket(packet);
   }

   public static void openEstablishBuildingScreen(OpenEstablishBuildingScreen packet, IPayloadContext context) {
      Minecraft.getInstance().gui
            .setScreen(new EstablishBuildingScreen(packet.buildingType(), packet.placement(), packet.requirements()));
   }

   public static void receiveRequirementsChecked(RequirementsChecked packet, IPayloadContext context) {
      // this response is intended for both standalone screens and also specialized building menu tabs
      Screen screen = Minecraft.getInstance().gui.screen();
      if (screen instanceof IRequirementsCheckListener listener) {
         listener.receiveRequirementsChecked(packet.requestId(), packet.results());
      } else if (screen instanceof ABuildingMenuScreen buildingScreen
            && buildingScreen.getCurrentTab() instanceof IRequirementsCheckListener listener) {
         listener.receiveRequirementsChecked(packet.requestId(), packet.results());
      }
   }

   public static void receiveTradeSlotUpdated(TradeSlotUpdated packet, IPayloadContext context) {
      if (Minecraft.getInstance().gui.screen() instanceof TradingMenuScreen screen)
         screen.receiveTradeSlotUpdated(packet.slot(), packet.newStock(), packet.newAvailableVendorCurrency());
   }

   public static void receiveVendorTradeAdded(VendorTradeAdded packet, IPayloadContext context) {
      if (Minecraft.getInstance().gui.screen() instanceof TradingMenuScreen screen)
         screen.receiveVendorTradeAdded(packet.tradeItem());
   }

   public static void receiveListSettlementLoadouts(ListSettlementLoadouts packet, IPayloadContext context) {
      // this response is intended for both standalone screens and also specialized building menu tabs
      Screen screen = Minecraft.getInstance().gui.screen();
      if (screen instanceof ILoadoutListener listener) {
         listener.receiveListLoadouts(packet.requestId(), packet.results());
      } else if (screen instanceof ITabHost tabHost && tabHost.getCurrentTab() instanceof ILoadoutListener listener) {
         listener.receiveListLoadouts(packet.requestId(), packet.results());
      }
   }

   public static void receiveListSoldierEquipment(ListSoldierEquipment packet, IPayloadContext context) {
      // the player may have left the soldier's tab or closed the screen while the server was answering
      if (Minecraft.getInstance().gui.screen() instanceof ABuildingMenuScreen screen
            && screen.getCurrentTab() instanceof ManageSoldierTab soldierTab)
         soldierTab.receiveEquipment(packet.requestId(), packet.items().orElse(null));
   }

   public static void receiveVisitorHospitalityUpdated(VisitorHospitalityUpdated packet, IPayloadContext context) {
      if (!(context.player().containerMenu instanceof VillagerMenu menu)
            || menu.getVillager().getId() != packet.villagerEntityId() || menu.getContext().hospitality() == null)
         return;

      menu.getContext().hospitality().copyFrom(packet.hospitality());

      // the impression shown in the mood tab depends on hospitality
      if (Minecraft.getInstance().gui.screen() instanceof VillagerScreen screen
            && screen.getCurrentTab() instanceof MoodTab moodTab)
         moodTab.refresh();
   }

   public static void receiveVillagerMoodModifiersUpdated(
         VillagerMoodModifiersUpdated packet,
         IPayloadContext context) {
      if (!(context.player().containerMenu instanceof VillagerMenu menu)
            || menu.getVillager().getId() != packet.villagerEntityId())
         return;

      menu.getContext().moodModifiers(packet.modifiers());

      if (Minecraft.getInstance().gui.screen() instanceof VillagerScreen screen
            && screen.getCurrentTab() instanceof MoodTab moodTab)
         moodTab.refresh();
   }

   public static void receiveVisitorImpressionStates(VisitorImpressionStatesResponse packet, IPayloadContext context) {
      if (Minecraft.getInstance().gui.screen() instanceof ITabHost tabHost
            && tabHost.getCurrentTab() instanceof IVisitorImpressionStatesListener listener)
         listener.receiveVisitorImpressionStates(packet.requestId(), packet.results());
   }

   public static void receiveLoadoutSavedResult(LoadoutSavedResult packet, IPayloadContext context) {
      // this response is intended for both standalone screens and also specialized building menu tabs
      Screen screen = Minecraft.getInstance().gui.screen();
      if (screen instanceof ILoadoutListener listener) {
         listener.receiveLoadoutSavedResult(packet);
      } else if (screen instanceof ITabHost tabHost && tabHost.getCurrentTab() instanceof ILoadoutListener listener) {
         listener.receiveLoadoutSavedResult(packet);
      }
   }
}
