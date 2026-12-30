package com.uncreated.civilized.networking;

import java.util.function.Supplier;

import com.uncreated.civilized.client.ClientPacketHandlers;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ClientBuildingStore;
import com.uncreated.civilized.core.dialogue.rewards.GiveItemsToPlayer;
import com.uncreated.civilized.core.dialogue.rewards.RewardActions;
import com.uncreated.civilized.core.quest.ActivatedQuest;
import com.uncreated.civilized.core.quest.attachments.PlayerQuests;
import com.uncreated.civilized.core.settlement.ClientSettlementsStore;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.settlement.permission.ClientSettlementPermissionStore;
import com.uncreated.civilized.core.settlement.permission.SettlementPermissions;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.networking.packets.AssignLoadoutRequest;
import com.uncreated.civilized.networking.packets.AssignWorkAreaRequest;
import com.uncreated.civilized.networking.packets.AssignWorkShiftRequest;
import com.uncreated.civilized.networking.packets.AssignWorkerRequest;
import com.uncreated.civilized.networking.packets.BuildingDetected;
import com.uncreated.civilized.networking.packets.BuildingPlacementRejected;
import com.uncreated.civilized.networking.packets.BuyItem;
import com.uncreated.civilized.networking.packets.CheckUpgradeRequirements;
import com.uncreated.civilized.networking.packets.CreateNewBuilding;
import com.uncreated.civilized.networking.packets.DeleteBuilding;
import com.uncreated.civilized.networking.packets.ListSettlementLoadouts;
import com.uncreated.civilized.networking.packets.ListSoldierEquipment;
import com.uncreated.civilized.networking.packets.LoadDefaultProductionBills;
import com.uncreated.civilized.networking.packets.LoadoutSavedResult;
import com.uncreated.civilized.networking.packets.OpenEstablishBuildingScreen;
import com.uncreated.civilized.networking.packets.PreviewProductionBill;
import com.uncreated.civilized.networking.packets.ProductionBillPreview;
import com.uncreated.civilized.networking.packets.RemoveProductionBill;
import com.uncreated.civilized.networking.packets.RenameSettlement;
import com.uncreated.civilized.networking.packets.RequestEstablishBuilding;
import com.uncreated.civilized.networking.packets.RequestSettlementLoadouts;
import com.uncreated.civilized.networking.packets.RequestSoldierEquipment;
import com.uncreated.civilized.networking.packets.RequestVisitorImpressionStates;
import com.uncreated.civilized.networking.packets.RequirementsChecked;
import com.uncreated.civilized.networking.packets.RunDialogueAction;
import com.uncreated.civilized.networking.packets.SaveLoadoutRequest;
import com.uncreated.civilized.networking.packets.SaveProductionBill;
import com.uncreated.civilized.networking.packets.SellItem;
import com.uncreated.civilized.networking.packets.SetEyeDropperSlotItem;
import com.uncreated.civilized.networking.packets.SetMilkBucketLimit;
import com.uncreated.civilized.networking.packets.SetSettlementAccessLevel;
import com.uncreated.civilized.networking.packets.SetSettlementTaxRate;
import com.uncreated.civilized.networking.packets.SettlementAccessLevelDenied;
import com.uncreated.civilized.networking.packets.ShowNotification;
import com.uncreated.civilized.networking.packets.StartFestival;
import com.uncreated.civilized.networking.packets.ToggleProductionBill;
import com.uncreated.civilized.networking.packets.TradeSlotUpdated;
import com.uncreated.civilized.networking.packets.UpgradeBuilding;
import com.uncreated.civilized.networking.packets.VendorTradeAdded;
import com.uncreated.civilized.networking.packets.VillagerMoodModifiersUpdated;
import com.uncreated.civilized.networking.packets.VisitorHospitalityUpdated;
import com.uncreated.civilized.networking.packets.VisitorImpressionStatesResponse;
import com.uncreated.civilized.networking.packets.VisualizeBoundsInstruction;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class PacketRegistry {
   @SubscribeEvent
   public static void register(final RegisterPayloadHandlersEvent event) {
      // Sets the current network version
      final PayloadRegistrar registrar = event.registrar("1");
      // registrar.executesOn(HandlerThread.NETWORK); // All subsequent payloads will register on the network thread

      // synced data stores
      registrar.playToClient(
            Building.Packet.SYNC_TYPE,
            Building.Packet.STREAM_CODEC,
            ClientBuildingStore::receiveSyncFromServer);

      registrar.playBidirectional(
            Settlement.Packet.SYNC_TYPE,
            Settlement.Packet.STREAM_CODEC,
            ServerSettlementsStore::receiveSyncFromClient,
            ClientSettlementsStore::receiveSyncFromServer);

      registrar.playBidirectional(
            VillagerInfo.Packet.SYNC_TYPE,
            VillagerInfo.Packet.STREAM_CODEC,
            ServerVillagerStore::receiveSyncFromClient,
            ClientVillagerStore::receiveSyncFromServer);

      registrar.playToClient(
            SettlementPermissions.Packet.SYNC_TYPE,
            SettlementPermissions.Packet.STREAM_CODEC,
            ClientSettlementPermissionStore::receiveSyncFromServer);

      // quests
      registrar.playBidirectional(
            ActivatedQuest.TYPE,
            ActivatedQuest.STREAM_CODEC,
            PlayerQuests::receiveSyncFromClient,
            PlayerQuests::receiveSyncFromServer);

      // bespoke actions
      registrar.playToServer(
            CreateNewBuilding.TYPE,
            CreateNewBuilding.STREAM_CODEC,
            CreateNewBuilding::serverReceiveCreateNewBuilding);

      registrar.playToServer(
            DeleteBuilding.TYPE,
            DeleteBuilding.STREAM_CODEC,
            DeleteBuilding::serverReceiveDeleteBuilding);

      registrar.playToServer(
            RequestEstablishBuilding.TYPE,
            RequestEstablishBuilding.STREAM_CODEC,
            RequestEstablishBuilding::serverReceiveRequestEstablishBuilding);

      registrar.playToClient(
            BuildingPlacementRejected.TYPE,
            BuildingPlacementRejected.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveBuildingPlacementRejected));

      registrar.playToClient(
            BuildingDetected.TYPE,
            BuildingDetected.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveBuildingDetected));

      registrar.playToClient(
            VisualizeBoundsInstruction.TYPE,
            VisualizeBoundsInstruction.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveShowBoundsDetection));

      registrar.playToClient(
            OpenEstablishBuildingScreen.TYPE,
            OpenEstablishBuildingScreen.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::openEstablishBuildingScreen));

      registrar.playToServer(
            UpgradeBuilding.TYPE,
            UpgradeBuilding.STREAM_CODEC,
            UpgradeBuilding::serverReceiveUpgradeBuilding);

      registrar.playToServer(StartFestival.TYPE, StartFestival.STREAM_CODEC, StartFestival::serverReceiveStartFestival);

      registrar.playToServer(
            CheckUpgradeRequirements.TYPE,
            CheckUpgradeRequirements.STREAM_CODEC,
            CheckUpgradeRequirements::serverReceiveCheckUpgradeRequirements);

      registrar.playToClient(
            RequirementsChecked.TYPE,
            RequirementsChecked.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveRequirementsChecked));

      registrar.playToServer(
            SetEyeDropperSlotItem.TYPE,
            SetEyeDropperSlotItem.STREAM_CODEC,
            SetEyeDropperSlotItem::serverReceiveSetEyeDropperSlotItem);

      registrar.playToServer(
            SetMilkBucketLimit.TYPE,
            SetMilkBucketLimit.STREAM_CODEC,
            SetMilkBucketLimit::serverReceiveSetMilkBucketLimit);

      registrar.playToServer(
            GiveItemsToPlayer.TYPE,
            GiveItemsToPlayer.STREAM_CODEC,
            RewardActions::serverGiveItemsToPlayer);

      registrar.playToServer(
            PreviewProductionBill.TYPE,
            PreviewProductionBill.STREAM_CODEC,
            PreviewProductionBill::serverReceivePreviewProductionBill);

      registrar.playToClient(
            ProductionBillPreview.TYPE,
            ProductionBillPreview.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveProductionBillPreview));

      registrar.playToServer(
            SaveProductionBill.TYPE,
            SaveProductionBill.STREAM_CODEC,
            SaveProductionBill::serverReceiveSaveProductionBill);

      registrar.playToServer(
            RemoveProductionBill.TYPE,
            RemoveProductionBill.STREAM_CODEC,
            RemoveProductionBill::serverReceiveRemoveProductionBill);

      registrar.playToServer(
            ToggleProductionBill.TYPE,
            ToggleProductionBill.STREAM_CODEC,
            ToggleProductionBill::serverReceiveToggleProductionBill);

      registrar.playToServer(
            LoadDefaultProductionBills.TYPE,
            LoadDefaultProductionBills.STREAM_CODEC,
            LoadDefaultProductionBills::serverReceiveLoadDefaultProductionBills);

      registrar.playToServer(
            SetSettlementAccessLevel.TYPE,
            SetSettlementAccessLevel.STREAM_CODEC,
            SetSettlementAccessLevel::serverReceiveSetSettlementAccessLevel);

      registrar.playToServer(
            RenameSettlement.TYPE,
            RenameSettlement.STREAM_CODEC,
            RenameSettlement::serverReceiveRenameSettlement);

      registrar.playToServer(
            SetSettlementTaxRate.TYPE,
            SetSettlementTaxRate.STREAM_CODEC,
            SetSettlementTaxRate::serverReceiveSetSettlementTaxRate);

      registrar.playToClient(
            ShowNotification.TYPE,
            ShowNotification.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveShowNotification));

      registrar.playToClient(
            SettlementAccessLevelDenied.TYPE,
            SettlementAccessLevelDenied.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveSettlementAccessLevelDenied));

      registrar.playToServer(BuyItem.TYPE, BuyItem.STREAM_CODEC, BuyItem::serverReceiveBuyItem);

      registrar.playToServer(SellItem.TYPE, SellItem.STREAM_CODEC, SellItem::serverReceiveSellItem);

      registrar.playToServer(
            RunDialogueAction.TYPE,
            RunDialogueAction.STREAM_CODEC,
            RunDialogueAction::serverReceiveRunDialogueAction);

      registrar.playToClient(
            VisitorHospitalityUpdated.TYPE,
            VisitorHospitalityUpdated.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveVisitorHospitalityUpdated));

      registrar.playToClient(
            VillagerMoodModifiersUpdated.TYPE,
            VillagerMoodModifiersUpdated.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveVillagerMoodModifiersUpdated));

      registrar.playToServer(
            RequestVisitorImpressionStates.TYPE,
            RequestVisitorImpressionStates.STREAM_CODEC,
            RequestVisitorImpressionStates::serverReceiveRequest);

      registrar.playToClient(
            VisitorImpressionStatesResponse.TYPE,
            VisitorImpressionStatesResponse.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveVisitorImpressionStates));

      registrar.playToClient(
            TradeSlotUpdated.TYPE,
            TradeSlotUpdated.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveTradeSlotUpdated));

      registrar.playToClient(
            VendorTradeAdded.TYPE,
            VendorTradeAdded.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveVendorTradeAdded));

      registrar.playToServer(
            RequestSettlementLoadouts.TYPE,
            RequestSettlementLoadouts.STREAM_CODEC,
            RequestSettlementLoadouts::serverReceiveRequest);

      registrar.playToClient(
            ListSettlementLoadouts.TYPE,
            ListSettlementLoadouts.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveListSettlementLoadouts));

      registrar.playToServer(
            SaveLoadoutRequest.TYPE,
            SaveLoadoutRequest.STREAM_CODEC,
            SaveLoadoutRequest::serverSaveLoadoutRequest);

      registrar.playToClient(
            LoadoutSavedResult.TYPE,
            LoadoutSavedResult.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveLoadoutSavedResult));

      registrar.playToServer(
            AssignWorkAreaRequest.TYPE,
            AssignWorkAreaRequest.STREAM_CODEC,
            AssignWorkAreaRequest::serverReceiveRequest);

      registrar.playToServer(
            AssignWorkerRequest.TYPE,
            AssignWorkerRequest.STREAM_CODEC,
            AssignWorkerRequest::serverReceiveRequest);

      registrar.playToServer(
            AssignLoadoutRequest.TYPE,
            AssignLoadoutRequest.STREAM_CODEC,
            AssignLoadoutRequest::serverReceiveRequest);

      registrar.playToServer(
            AssignWorkShiftRequest.TYPE,
            AssignWorkShiftRequest.STREAM_CODEC,
            AssignWorkShiftRequest::serverReceiveRequest);

      registrar.playToServer(
            RequestSoldierEquipment.TYPE,
            RequestSoldierEquipment.STREAM_CODEC,
            RequestSoldierEquipment::serverReceiveRequest);

      registrar.playToClient(
            ListSoldierEquipment.TYPE,
            ListSoldierEquipment.STREAM_CODEC,
            invokeClientPacketHandler(() -> ClientPacketHandlers::receiveListSoldierEquipment));
   }

   /**
    * This invoker method is necessary because directly calling {@code ClientPacketHandlers::someMethod} causes a crash
    * on a dedicated server because the compiled code ends up referencing {@link ClientPacketHandlers} directly in this
    * class. Using an explicit lambda gets around the crash because the compiled code does not do this. We could also
    * directly call the inner lambda each time, but this ends up being an extremely brittle artifact since Intellij
    * suggests to always replace them with a method reference, which would add back the dedicated server crash.
    * Therefore, this invoker method is preferred for intentionality.
    */
   private static <T extends CustomPacketPayload> IPayloadHandler<T> invokeClientPacketHandler(
         Supplier<IPayloadHandler<T>> handler) {
      return (packet, context) -> handler.get().handle(packet, context);
   }
}
