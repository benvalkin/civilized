package com.uncreated.civilized.ui.menu.building;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.requirement.registry.BuildingLevelPerksTooltips;
import com.uncreated.civilized.core.building.requirement.registry.BuildingRequirementList;
import com.uncreated.civilized.core.building.requirement.registry.BuildingRequirements;
import com.uncreated.civilized.ui.components.SlotFrameRenderer;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ATab;
import com.uncreated.civilized.ui.tabs.ITabHost;
import com.uncreated.civilized.ui.tabs.TabController;
import com.uncreated.civilized.ui.tabs.TabCoords;
import lombok.Getter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The tabbed screen of a building. It is backed by {@link BuildingMenu} so that the player's inventory is available for
 * certain actions (e.g. Editing Recipe tabs). Switching between them never opens or closes a menu.
 */
public abstract class ABuildingMenuScreen extends AbstractContainerScreen<BuildingMenu>
      implements ITabHost, IBuildingScreen {

   private static final Identifier MENU_TEXTURE =
         Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "textures/gui/building_menu.png");

   private static final int CONTENT_MARGIN_X = 25;
   private static final int CONTENT_MARGIN_Y = 20;
   private static final int UPGRADE_BUTTON_WIDTH = 88;
   private static final int UPGRADE_BUTTON_HEIGHT = 18;

   @Getter
   protected final BuildingScreenContext context;

   private TabController tabController;
   /** Shown in the bottom right of the building's info tab, and opens its upgrade tab. */
   private Button upgradeButton;

   @Getter
   protected TabCoords tabCoords;

   public ABuildingMenuScreen(BuildingMenu menu, Inventory playerInventory, Component title) {
      super(menu, playerInventory, title, 340, 200);
      this.context = menu.getContext();
      this.titleLabelX = 30;
      this.titleLabelY = 2;
      this.inventoryLabelX = 90;
      this.inventoryLabelY = this.imageHeight - 107;
   }

   protected abstract ATab createDefaultTab(ITabHost tabHost);

   protected abstract List<Button> createTabButtons(ITabHost tabHost);

   @Override
   protected void init() {
      super.init();

      tabCoords =
            new TabCoords(
                  leftPos + CONTENT_MARGIN_X,
                  topPos + CONTENT_MARGIN_Y,
                  imageWidth - CONTENT_MARGIN_X * 2,
                  imageHeight - CONTENT_MARGIN_Y * 2);

      tabController = new TabController(this::createDefaultTab, this::addWidget, this::removeWidget);

      createTabButtons(this).forEach(this::addRenderableWidget);

      // added before the tab, so that it gets clicks before the tab does
      upgradeButton =
            Button.builder(
                  Component.translatable("menu.building.upgrade.button"),
                  button -> changeTab(new UpgradeBuildingTab(this, font, context)))
                  .pos(
                        tabCoords.contentLeftPos() + tabCoords.tabWidth() - UPGRADE_BUTTON_WIDTH,
                        tabCoords.contentTopPos() + tabCoords.tabHeight() - UPGRADE_BUTTON_HEIGHT)
                  .size(UPGRADE_BUTTON_WIDTH, UPGRADE_BUTTON_HEIGHT)
                  .build();
      addRenderableWidget(upgradeButton);

      ATab openTab = tabController.changeToDefaultTabIfNotSet(this);
      menu.setPlayerInventoryVisible(openTab.showsPlayerInventory());
      refreshUpgradeButton();
   }

   @Override
   public ATab changeTab(ATab newTab) {
      tabController.changeTab(newTab);
      menu.setPlayerInventoryVisible(newTab.showsPlayerInventory());
      refreshUpgradeButton();
      return newTab;
   }

   private void refreshUpgradeButton() {
      if (upgradeButton == null)
         return;

      Building building = context.building();
      boolean canUpgrade =
            BuildingRequirements.find(building.getBuildingType(), building.getUpgradeLevel() + 1).isPresent();
      boolean hasPermission = AlterBuildingPermissions.hasPermission(context);

      upgradeButton.visible = canUpgrade && getCurrentTab() instanceof IBuildingInfoTab;
      upgradeButton.active = hasPermission;
      if (!hasPermission)
         upgradeButton.setTooltip(Tooltip.create(Component.translatable("menu.building.upgrade.no_permission")));
      else
         upgradeButton.setTooltip(Tooltip.create(createUpgradeTooltip(building)));
   }

   private Component createUpgradeTooltip(Building building) {
      int nextLevel = building.getUpgradeLevel() + 1;
      Optional<Component> nextLevelPerks =
            BuildingRequirements.find(building.getBuildingType(), nextLevel).flatMap(BuildingRequirementList::perks);

      Component levelName = Building.upgradeLevelTranslationFull(nextLevel);
      if (nextLevelPerks.isEmpty())
         return Component.translatable("menu.building.upgrade.levels", levelName);

      return BuildingLevelPerksTooltips.withHeading(
            Component.translatable("menu.building.upgrade.next_level_perks", levelName),
            nextLevelPerks.get());
   }

   /**
    * Child widgets of the Building Screen (particularly buttons inside them) can change tabs. Minecraft focuses
    * whatever widget took the click once the click is done, which by then is the tab that was just switched away from
    * and is no longer on the screen. In this method override, we ensure that focus is always on the current tab -
    * otherwise, remove tabs will still receive GUI events such a mouse clicks etc.
    */
   @Override
   public void setFocused(@Nullable GuiEventListener listener) {
      if (listener instanceof ATab tab && tab != tabController.getCurrentTab())
         listener = null;

      super.setFocused(listener);
   }

   public @Nullable ATab getCurrentTab() {
      return tabController.getCurrentTab();
   }

   @Override
   public void removed() {
      tabController.onScreenClosed();
      super.removed();
   }

   /**
    * While typing into a text box, keys like the inventory key (E) or the hotbar number keys would otherwise close the
    * screen or move items, so every key except escape goes to the text box instead.
    */
   @Override
   public boolean keyPressed(KeyEvent event) {
      GuiEventListener focused = getFocused();
      if (!event.isEscape() && focused != null && isTypingInTextBox()) {
         focused.keyPressed(event);
         return true;
      }
      return super.keyPressed(event);
   }

   private boolean isTypingInTextBox() {
      GuiEventListener focused = getFocused();
      while (focused instanceof ContainerEventHandler container)
         focused = container.getFocused();
      return focused instanceof EditBox textBox && textBox.canConsumeInput();
   }

   @Override
   public int getFirstTabButtonX() {
      return leftPos - 12;
   }

   @Override
   public int getFirstTabButtonY() {
      return topPos + 14;
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      super.extractBackground(graphics, mouseX, mouseY, partialTick);
      graphics.blit(
            RenderPipelines.GUI_TEXTURED,
            MENU_TEXTURE,
            leftPos,
            topPos,
            0.0F,
            0.0F,
            this.imageWidth,
            this.imageHeight,
            384,
            384);

      // the background texture has no slots painted on it, since the inventory only shows on some tabs
      for (Slot slot : menu.slots) {
         if (slot.isActive())
            SlotFrameRenderer.render(graphics, leftPos + slot.x, topPos + slot.y);
      }
   }

   @Override
   protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      // commented out the below line as it might be better for GUI space not to render the the building name at the top
      // graphics.text(font, title, titleLabelX, titleLabelY, Colors.MENU_TEXT_DARK, false);

      // the inventory heading would otherwise sit on its own above nothing
      if (menu.isPlayerInventoryVisible())
         graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, Colors.MENU_TEXT_DARK, false);
   }

   @Override
   public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      super.extractContents(graphics, mouseX, mouseY, partialTick);

      // tabs must be drawn here in #extractContents because carried items (item on the player's cursor) as well as
      // tooltips are drawn straight after this. Tabs must not be drawn before #extractContents this because they'd
      // cover the carried item and any rendering tooltips.
      if (tabController != null)
         tabController.renderCurrentTabContents(graphics, mouseX, mouseY, partialTick);
   }

   /**
    * This override is in place for two reasons: 1) because {@link AbstractContainerScreen}'s implementation of
    * {@code mouseClicked} returns early if ANY other {@link GuiEventListener}, including the tab widget itself, which
    * ends up preventing picking up items from slots 2) because we can disable the player's inventory using
    * {@code  TogglableSlots}, we need to checking if we are hovering over a disabled inventory slot so that other
    * {@link GuiEventListener} covering it can still run. Without it, a slot may handle another
    * {@link GuiEventListener}'s {@code mouseClicked} method despite being disabled.
    */
   @Override
   public Optional<GuiEventListener> getChildAt(double mouseX, double mouseY) {
      if (isOverActiveSlot(mouseX, mouseY))
         return Optional.empty();

      return super.getChildAt(mouseX, mouseY);
   }

   private boolean isOverActiveSlot(double mouseX, double mouseY) {
      for (Slot slot : menu.slots) {
         if (slot.isActive() && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY))
            return true;
      }

      return false;
   }

   @Override
   public void refresh() {
      if (tabController != null)
         tabController.refresh();

      // the building's level or the player's permissions may have changed
      refreshUpgradeButton();
   }
}
