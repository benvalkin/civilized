package com.uncreated.civilized.ui.menu.building.townhall.tabs;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ClientBuildingStore;
import com.uncreated.civilized.core.settlement.ClientSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.networking.packets.RenameSettlement;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.ABuildingScreenTab;
import com.uncreated.civilized.ui.menu.building.IBuildingInfoTab;
import com.uncreated.civilized.ui.menu.building.widgets.BuildingLevelWidget;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;

public class TownHallInfoTab extends ABuildingScreenTab implements IBuildingInfoTab {

   private static final int NAME_Y = 15;
   private static final int NAME_BOX_WIDTH = 140;
   private static final int NAME_BOX_HEIGHT = 16;
   private static final Component NAME_LABEL = Component.translatable("menu.building.info.town_hall.name");

   private int population;
   private int buildings;
   private int worksites;
   private Settlement settlement;
   private @Nullable EditBox nameBox;
   /** The last name sent to the server, so that the same rename isn't sent twice before the server replies. */
   private @Nullable String lastRequestedName;
   private BuildingLevelWidget buildingLevelWidget;

   public TownHallInfoTab(ITabHost tabHost, Font font, BuildingScreenContext context) {
      super(tabHost, font, Component.translatable("menu.building.info.tab.heading"), context);
      refresh();

      boolean canRename = context.permissions().hasRenameSettlementPermission(Minecraft.getInstance().player.getUUID());
      if (canRename)
         nameBox = createNameBox();
   }

   private EditBox createNameBox() {
      EditBox box =
            new EditBox(
                  font,
                  getNameBoxX(),
                  getY() + NAME_Y,
                  NAME_BOX_WIDTH,
                  NAME_BOX_HEIGHT,
                  NAME_LABEL) {
               @Override
               public void setFocused(boolean focused) {
                  super.setFocused(focused);
                  // clicking away from the box saves the name (also pressing enter)
                  if (!focused)
                     saveName();
               }
            };
      box.setMaxLength(Settlement.DISPLAY_NAME_MAX_LENGTH);
      box.setValue(settlement.getDisplayName());
      box.setTooltip(Tooltip.create(Component.translatable("menu.building.info.town_hall.name.tooltip")));
      return box;
   }

   private int getNameBoxX() {
      return getX() + font.width(NAME_LABEL) + 4;
   }

   private void saveName() {
      if (nameBox == null)
         return;

      String newName = nameBox.getValue().trim();
      if (newName.isEmpty() || newName.equals(settlement.getDisplayName())) {
         nameBox.setValue(settlement.getDisplayName());
         return;
      }

      if (newName.equals(lastRequestedName))
         return;

      lastRequestedName = newName;
      ClientPacketDistributor.sendToServer(new RenameSettlement(settlement.getSettlementId(), newName));
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (nameBox != null && nameBox.isFocused()
            && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
         setFocused(null); // remove focus if enter is pressed, which saves the name
         return true;
      }
      return super.keyPressed(keyCode, scanCode, modifiers);
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (nameBox != null && nameBox.isFocused() && !nameBox.isMouseOver(mouseX, mouseY))
         setFocused(null); // remove focus if clicking outside the name box, which saves the name
      return super.mouseClicked(mouseX, mouseY, button);
   }

   @Override
   protected void onClose() {
      saveName();
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);

      int nameTextY = getY() + NAME_Y + (NAME_BOX_HEIGHT - font.lineHeight) / 2 + 1;
      graphics.text(font, NAME_LABEL, getX(), nameTextY, Colors.MENU_TEXT_DARK, false);
      if (nameBox != null)
         nameBox.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      else
         graphics.text(
               font,
               settlement.displayNameTranslation(),
               getNameBoxX(),
               nameTextY,
               Colors.MENU_TEXT_DARK,
               false);
      graphics.text(
            font,
            Component.translatable("menu.building.info.town_hall.population.count", population),
            getX() + 8,
            getY() + 35,
            Colors.MENU_TEXT_DARK,
            false);

      graphics.text(
            font,
            Component.translatable("menu.building.info.town_hall.buildings.count", buildings),
            getX() + 8,
            getY() + 45,
            Colors.MENU_TEXT_DARK,
            false);

      graphics.text(
            font,
            Component.translatable("menu.building.info.town_hall.worksites.count", worksites),
            getX() + 8,
            getY() + 55,
            Colors.MENU_TEXT_DARK,
            false);

      buildingLevelWidget.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      return nameBox != null ? List.of(nameBox) : List.of();
   }

   @Override
   public void refresh() {
      // recreated in case the town hall was upgraded
      buildingLevelWidget =
            new BuildingLevelWidget(
                  font,
                  getX(),
                  getBottom() - 13,
                  "menu.building.info.town_hall.level",
                  context.building());
      settlement =
            ClientSettlementsStore.INSTANCE.find(context.settlement().getSettlementId()).orElse(context.settlement());

      // don't overwrite a name that's still being typed
      if (nameBox != null && !nameBox.isFocused())
         nameBox.setValue(settlement.getDisplayName());

      population = ClientVillagerStore.INSTANCE.getCitizens(context.settlement().getSettlementId()).size();
      Set<Building> allBuildings =
            ClientBuildingStore.INSTANCE.findForSettlement(context.settlement().getSettlementId());
      buildings = (int) allBuildings.stream().filter(b -> !b.getBuildingType().isWorksite()).count();
      worksites = (int) allBuildings.stream().filter(b -> b.getBuildingType().isWorksite()).count();
   }
}
