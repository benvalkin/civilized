package com.uncreated.civilized.ui.menu.building.military.tabs;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.ClientBuildingStore;
import com.uncreated.civilized.core.settlement.loadouts.Loadout;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import com.uncreated.civilized.entity.equipment.CarriedEquipmentSlot;
import com.uncreated.civilized.networking.packets.AssignLoadoutRequest;
import com.uncreated.civilized.networking.packets.AssignWorkShiftRequest;
import com.uncreated.civilized.networking.packets.AssignWorkerRequest;
import com.uncreated.civilized.networking.packets.RequestSettlementLoadouts;
import com.uncreated.civilized.networking.packets.RequestSoldierEquipment;
import com.uncreated.civilized.ui.components.widget.ArrowSelectorWidget;
import com.uncreated.civilized.ui.components.widget.CarriedSlotIconWidget;
import com.uncreated.civilized.ui.components.widget.ItemDisplayWidget;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.ABuildingScreenTab;
import com.uncreated.civilized.ui.menu.building.military.ILoadoutListener;
import com.uncreated.civilized.ui.menu.building.military.LoadoutSlotLayout;
import com.uncreated.civilized.ui.menu.building.military.widgets.LoadoutChoice;
import com.uncreated.civilized.ui.menu.building.military.widgets.LoadoutSelectorWidget;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ManageSoldierTab extends ABuildingScreenTab implements ILoadoutListener {

   private static final int LABEL_Y = 12;
   private static final int CONTENT_Y = 24;
   private static final int SLOT_SPACING = 18;
   private static final int ROW_SPACING = 19;

   /** Where the settings start, to the right of the equipment grid. */
   private static final int SETTINGS_X = 160;
   private static final int SELECTOR_WIDTH = 126;
   /** The work shift setting sits under the loadout selector and its preview. */
   private static final int WORK_SHIFT_LABEL_Y = CONTENT_Y + LoadoutSelectorWidget.heightFor(true) + 8;
   private static final int WORK_SHIFT_SELECTOR_Y = WORK_SHIFT_LABEL_Y + 12;

   private static final int BUTTON_WIDTH = 60;
   private static final int BUTTON_HEIGHT = 18;

   private final VillagerInfo soldier;
   private List<CarriedSlotIconWidget> equipmentIcons = new ArrayList<>();
   private final Button backButton;
   private final Button dismissButton;

   private int equipmentRequestId;
   /** Empty until the server answers. */
   private List<ItemDisplayWidget> equipmentItems = new ArrayList<>();
   private boolean equipmentLoading = true;
   /** The soldier is not loaded in a chunk (e.g. too far away) so the server cannot tell what they're carrying. */
   private boolean equipmentUnavailable;

   private int loadoutsRequestId;
   private final LoadoutSelectorWidget loadoutSelector;

   private final List<Optional<WorkShift>> workShiftChoices;
   private final ArrowSelectorWidget<Optional<WorkShift>> workShiftSelector;
   private static final List<WorkShift> SELECTABLE_PRESETS =
         List.of(WorkShift.MORNING, WorkShift.AFTERNOON, WorkShift.NIGHT);

   public ManageSoldierTab(ITabHost tabHost, Font font, BuildingScreenContext context, VillagerInfo soldier) {
      super(
            tabHost,
            font,
            Component.translatable("menu.building.military.soldier.tab.heading", soldier.getFullName()),
            context);
      this.soldier = soldier;

      backButton =
            Button.builder(
                  Component.translatable("gui.misc.button.back"),
                  button -> tabHost.changeTab(new ManageSoldiersTab(tabHost, font, context)))
                  .pos(getX(), getBottom() - BUTTON_HEIGHT)
                  .size(BUTTON_WIDTH, BUTTON_HEIGHT)
                  .build();

      // a soldier is someone working at a military post, so dismissing them takes them off it
      dismissButton =
            Button.builder(
                  Component.translatable("menu.building.military.soldier.button.dismiss"),
                  button -> dismiss(tabHost, soldier))
                  .pos(getRight() - BUTTON_WIDTH, getBottom() - BUTTON_HEIGHT)
                  .size(BUTTON_WIDTH, BUTTON_HEIGHT)
                  .build();

      equipmentRequestId = RequestSoldierEquipment.nextRequestId();
      ClientPacketDistributor.sendToServer(new RequestSoldierEquipment(equipmentRequestId, soldier.getVillagerId()));

      loadoutSelector =
            new LoadoutSelectorWidget(
                  getX() + SETTINGS_X,
                  getY() + CONTENT_Y,
                  SELECTOR_WIDTH,
                  font,
                  Colors.MENU_TEXT_DARK,
                  true,
                  this::assignLoadout);
      loadoutsRequestId = RequestSettlementLoadouts.nextRequestId();
      ClientPacketDistributor
            .sendToServer(new RequestSettlementLoadouts(loadoutsRequestId, context.settlement().getSettlementId()));

      workShiftChoices = createWorkShiftChoices(soldier);
      WorkShift defaultWorkShift = findDefaultWorkShift(soldier);
      workShiftSelector =
            new ArrowSelectorWidget<>(
                  getX() + SETTINGS_X,
                  getY() + WORK_SHIFT_SELECTOR_Y,
                  SELECTOR_WIDTH,
                  LoadoutSelectorWidget.SELECTOR_HEIGHT,
                  font,
                  workShiftChoices,
                  workShiftChoices.indexOf(Optional.ofNullable(soldier.getWorkshift())),
                  choice -> choice.map(WorkShift::translation)
                        .orElseGet(
                              () -> Component.translatable(
                                    "menu.building.military.soldier.work_shift.default",
                                    defaultWorkShift.translation())),
                  this::assignWorkShift).withTooltip(choice -> workShiftTooltip(choice.orElse(defaultWorkShift)));
   }

   private Component workShiftTooltip(WorkShift workShift) {
      return Component.translatable(
            "menu.building.military.soldier.work_shift.tooltip",
            workShift.workHoursTranslation().withColor(Colors.TIME),
            workShift.restHoursTranslation().withColor(Colors.TIME));
   }

   private void dismiss(ITabHost tabHost, VillagerInfo soldier) {
      ClientPacketDistributor.sendToServer(new AssignWorkerRequest(soldier.getVillagerId(), Optional.empty()));
      tabHost.changeTab(new ManageSoldiersTab(tabHost, font, context));
   }

   public void receiveEquipment(int requestId, @Nullable List<ItemStack> carried) {
      if (requestId != equipmentRequestId)
         return;

      equipmentLoading = false;
      equipmentUnavailable = carried == null;
      if (carried == null) {
         equipmentItems = List.of();
         return;
      }

      equipmentIcons = new ArrayList<>();
      equipmentItems = new ArrayList<>();
      for (int i = 0; i < Loadout.SUPPORTED_SLOTS.size(); i++) {
         CarriedEquipmentSlot slot = Loadout.SUPPORTED_SLOTS.get(i);
         ItemStack itemStack = i < carried.size() ? carried.get(i) : ItemStack.EMPTY;
         int x = getX(i);
         int y = getY() + CONTENT_Y;
         equipmentItems.add(new ItemDisplayWidget(x, y, itemStack));
         equipmentIcons.add(
               new CarriedSlotIconWidget(
                     x,
                     y,
                     LoadoutSlotLayout.watermarkIconFor(slot),
                     LoadoutSlotLayout.nameOf(slot)));
      }
   }

   private int getX(int i) {
      return getX() + i * SLOT_SPACING;
   }

   @Override
   public void receiveListLoadouts(int requestId, List<Loadout> results) {
      if (requestId != loadoutsRequestId)
         return;

      loadoutSelector.setLoadouts(results, soldier.getLoadoutId());
   }

   private void assignLoadout(LoadoutChoice loadoutChoice) {
      ClientPacketDistributor.sendToServer(
            new AssignLoadoutRequest(soldier.getVillagerId(), loadoutChoice.getLoadout().map(Loadout::loadoutId)));
   }

   private List<Optional<WorkShift>> createWorkShiftChoices(VillagerInfo soldier) {
      // the post's default is always first, so going back to it is always one arrow click away
      List<Optional<WorkShift>> choices = new ArrayList<>();
      choices.add(Optional.empty());
      for (WorkShift preset : SELECTABLE_PRESETS)
         choices.add(Optional.of(preset));

      // e.g. a custom shift, which can't be picked here but should still be shown
      WorkShift assigned = soldier.getWorkshift();
      if (assigned != null && !SELECTABLE_PRESETS.contains(assigned))
         choices.add(Optional.of(assigned));

      return choices;
   }

   private WorkShift findDefaultWorkShift(VillagerInfo soldier) {
      return ClientBuildingStore.INSTANCE.find(soldier.getWorkBuildingId())
            .map(post -> post.getBuildingType().defaultWorkshift())
            .orElse(WorkShift.UNEMPLOYED);
   }

   private void assignWorkShift(Optional<WorkShift> workShift) {
      ClientPacketDistributor.sendToServer(new AssignWorkShiftRequest(soldier.getVillagerId(), workShift));
   }

   @Override
   public void refresh() {
      loadoutSelector.showAssigned(soldier.getLoadoutId());

      int assignedIndex = workShiftChoices.indexOf(Optional.ofNullable(soldier.getWorkshift()));
      if (assignedIndex >= 0)
         workShiftSelector.forceSetSelectedIndex(assignedIndex);
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);

      renderEquipment(graphics, mouseX, mouseY, partialTicks);
      renderLoadout(graphics, mouseX, mouseY, partialTicks);
      renderWorkShift(graphics, mouseX, mouseY, partialTicks);

      backButton.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      dismissButton.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   private void renderEquipment(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      graphics.text(
            font,
            Component.translatable("menu.building.military.soldier.equipment"),
            getX(),
            getY() + LABEL_Y,
            Colors.MENU_TEXT_DARK,
            false);

      for (int i = 0; i < equipmentItems.size(); i++) {
         ItemDisplayWidget item = equipmentItems.get(i);
         if (!item.getDisplayItem().isEmpty())
            item.extractRenderState(graphics, mouseX, mouseY, partialTicks);
         else {
            CarriedSlotIconWidget watermarkIcon = equipmentIcons.get(i);
            watermarkIcon.extractRenderState(graphics, mouseX, mouseY, partialTicks);
         }
      }

      Component status = null;
      if (equipmentLoading)
         status = Component.translatable("gui.misc.loading");
      else if (equipmentUnavailable)
         status = Component.translatable("menu.building.military.soldier.equipment.unavailable");

      if (status != null)
         graphics.textWithWordWrap(
               font,
               status,
               getX(),
               getY() + CONTENT_Y + ROW_SPACING * 2 + 4,
               SETTINGS_X - 10,
               Colors.MENU_TEXT_DARK,
               false);
   }

   private void renderLoadout(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      graphics.text(
            font,
            Component.translatable("menu.building.military.soldier.loadout"),
            getX() + SETTINGS_X,
            getY() + LABEL_Y,
            Colors.MENU_TEXT_DARK,
            false);

      loadoutSelector.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   private void renderWorkShift(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      graphics.text(
            font,
            Component.translatable("menu.building.military.soldier.work_shift"),
            getX() + SETTINGS_X,
            getY() + WORK_SHIFT_LABEL_Y,
            Colors.MENU_TEXT_DARK,
            false);

      workShiftSelector.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      return List.of(backButton, dismissButton, loadoutSelector, workShiftSelector);
   }
}
