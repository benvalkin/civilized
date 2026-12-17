package com.uncreated.civilized.ui.menu.building.residence.tabs;

import java.util.List;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.ABuildingScreenTab;
import com.uncreated.civilized.ui.menu.building.IBuildingInfoTab;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;

public class ResidenceInfoTab extends ABuildingScreenTab implements IBuildingInfoTab {

   private List<VillagerInfo> occupants;

   public ResidenceInfoTab(ITabHost tabHost, Font font, BuildingScreenContext context) {
      super(tabHost, font, Component.translatable("menu.building.info.tab.heading"), context);
      this.occupants = createOccupantsList();
   }

   @Override
   public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
      super.renderWidget(graphics, mouseX, mouseY, partialTicks);

      graphics.drawString(
            font,
            Component.translatable("menu.building.residence.residents.count", occupants.size()),
            getX(),
            getY() + 20,
            Colors.MENU_TEXT_DARK,
            false);

      for (int i = 0; i < occupants.size(); i++) {

         VillagerInfo occupant = occupants.get(i);
         graphics.drawString(
               font,
               Component.literal(occupant.getFullName()),
               getX() + 8,
               getY() + 35 + i * 10,
               Colors.MENU_TEXT_DARK,
               false);
      }

      renderHouseholdSocialClass(graphics);

      graphics.drawString(
            font,
            Component.translatable(
                  "menu.building.info.level",
                  Building.upgradeLevelTranslationFull(context.building().getUpgradeLevel())),
            getX(),
            getBottom() - 13,
            Colors.MENU_TEXT_DARK,
            false);
   }

   private void renderHouseholdSocialClass(GuiGraphics graphics) {
      if (!context.building().getBuildingType().isFamilyResidence())
         return;

      Component className =
            VillagerInfo.getSocialClassTranslation(householdSocialClass).copy().withColor(Colors.SOCIAL_CLASS);
      graphics.drawString(
            font,
            Component.translatable("menu.building.residence.social_class", className),
            getX(),
            getBottom() - 35,
            Colors.MENU_TEXT_DARK,
            false);

      if (householdSocialClass >= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         return; // there is no higher class to develop towards

      graphics.drawString(
            font,
            Component.translatable("menu.building.residence.social_development", householdSocialDevelopmentPoints),
            getX(),
            getBottom() - 24,
            Colors.MENU_TEXT_DARK,
            false);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      return List.of();
   }

   private List<VillagerInfo> createOccupantsList() {
      return BuildingUtil.getOccupants(context.building(), ClientVillagerStore.INSTANCE);
   }

   private int householdSocialClass = 0;
   private float householdSocialDevelopmentPoints = 0;

   @Override
   public void refresh() {
      this.occupants = createOccupantsList();

      int householdSocialClass = 0;
      float householdSocialDevelopmentPoints = 0;
      int nHouseholdAdults = 0;
      for (VillagerInfo occupant : occupants) {
         if (occupant.isChild())
            continue;
         householdSocialClass = Math.max(householdSocialClass, occupant.getSocialClass());
         householdSocialDevelopmentPoints += occupant.getSocialDevelopmentPoints();
         nHouseholdAdults++;
      }
      this.householdSocialClass = householdSocialClass;
      this.householdSocialDevelopmentPoints = householdSocialDevelopmentPoints / nHouseholdAdults;
   }
}
