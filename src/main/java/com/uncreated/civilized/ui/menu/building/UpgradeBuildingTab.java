package com.uncreated.civilized.ui.menu.building;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import java.util.List;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.requirement.IBuildingRequirementResult;
import com.uncreated.civilized.core.building.requirement.registry.BuildingRequirements;
import com.uncreated.civilized.networking.packets.CheckUpgradeRequirements;
import com.uncreated.civilized.networking.packets.UpgradeBuilding;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.widgets.BuildingRequirementsView;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;

/**
 * Shows the requirements for a building's next level, which the server checks, and lets the player upgrade it once
 * they're all met.
 */
public class UpgradeBuildingTab extends ABuildingScreenTab implements IRequirementsCheckListener {

   private static final int VIEW_TOP = 15;
   private static final int BUTTON_WIDTH = 88;
   private static final int BUTTON_HEIGHT = 18;

   private final BuildingRequirementsView requirementsView;
   private final Button upgradeButton;
   private int requestId;
   /** The level the shown requirements were checked at, so they're only checked again once the building changes. */
   private int checkedLevel;

   public UpgradeBuildingTab(ITabHost tabHost, Font font, BuildingScreenContext context) {
      super(
            tabHost,
            font,
            Component.translatable(
                  "menu.building.upgrade.tab.heading",
                  Building.upgradeLevelTranslationFull(context.building().getUpgradeLevel() + 1)),
            context);

      requirementsView =
            new BuildingRequirementsView(getX(), getY() + VIEW_TOP, width, height - VIEW_TOP - BUTTON_HEIGHT - 4, font);
      upgradeButton =
            Button.builder(Component.translatable("menu.building.upgrade.button"), button -> upgrade())
                  .pos(getRight() - BUTTON_WIDTH, getBottom() - BUTTON_HEIGHT)
                  .size(BUTTON_WIDTH, BUTTON_HEIGHT)
                  .build();

      checkRequirements();
   }

   private Building building() {
      return context.building();
   }

   private boolean isAtHighestLevel() {
      return BuildingRequirements.find(building().getBuildingType(), building().getUpgradeLevel() + 1).isEmpty();
   }

   private void checkRequirements() {
      checkedLevel = building().getUpgradeLevel();
      requirementsView.setResults(null);
      upgradeButton.active = false;

      if (isAtHighestLevel())
         return;

      requestId = CheckUpgradeRequirements.nextRequestId();
      ClientPacketDistributor.sendToServer(new CheckUpgradeRequirements(requestId, building().getBuildingId()));
      requirementsView.updateConfirmButton(upgradeButton);
   }

   @Override
   public void receiveRequirementsChecked(int requestId, List<? extends IBuildingRequirementResult> results) {
      if (requestId != this.requestId)
         return;

      requirementsView.setResults(results);
      requirementsView.updateConfirmButton(upgradeButton);
   }

   private void upgrade() {
      ClientPacketDistributor.sendToServer(new UpgradeBuilding(building().getBuildingId()));
      // checked again straight away, since the server handles packets in order. If the upgrade failed, this shows the
      // player why. If it worked, the server closes the menu, so the answer is ignored
      checkRequirements();
   }

   @Override
   public void refresh() {
      // the building changes often, e.g. when its villagers do something, but only an upgrade changes the requirements
      if (building().getUpgradeLevel() != checkedLevel)
         checkRequirements();
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);

      if (isAtHighestLevel()) {
         graphics.textWithWordWrap(
               font,
               Component.translatable("menu.building.upgrade.highest_level"),
               getX(),
               getY() + VIEW_TOP,
               width,
               Colors.MENU_TEXT_DARK,
               false);
         return;
      }

      // graphics.text(
      // font,
      // Component.translatable(
      // "menu.building.upgrade.levels",
      // Building.upgradeLevelTranslationFull(building().getUpgradeLevel() + 1)),
      // getX(),
      // getBottom() - BUTTON_HEIGHT + 5,
      // Colors.MENU_TEXT_DARK,
      // false);

      requirementsView.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      upgradeButton.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      if (isAtHighestLevel())
         return List.of();

      return List.of(requirementsView, upgradeButton);
   }
}
