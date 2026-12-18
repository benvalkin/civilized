package com.uncreated.civilized.ui.menu.building.residence.tabs;

import java.util.List;

import org.jetbrains.annotations.Nullable;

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

   private static final int TOP = 20;
   private static final int LINE_HEIGHT = 12;

   private List<VillagerInfo> occupants = List.of();
   /** The adult whose class and progress stand for the household, since a family always shares them. */
   @Nullable
   private VillagerInfo householdRepresentative;

   public ResidenceInfoTab(ITabHost tabHost, Font font, BuildingScreenContext context) {
      super(tabHost, font, Component.translatable("menu.building.info.tab.heading"), context);
      refresh();
   }

   @Override
   public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
      super.renderWidget(graphics, mouseX, mouseY, partialTicks);

      int y = getY() + TOP;
      boolean isFamilyHome = context.building().getBuildingType().isFamilyResidence();

      if (isFamilyHome && householdRepresentative != null) {
         drawLine(
               graphics,
               Component.translatable("menu.building.residence.household", householdRepresentative.getLastName()),
               y);
         y += LINE_HEIGHT;
      }

      drawLine(graphics, Component.translatable("menu.building.residence.residents.count", occupants.size()), y);
      y += LINE_HEIGHT;

      if (isFamilyHome && householdRepresentative != null) {
         Component className =
               VillagerInfo.getSocialClassTranslation(householdRepresentative.getSocialClass())
                     .copy()
                     .withColor(Colors.SOCIAL_CLASS);
         drawLine(graphics, Component.translatable("menu.building.residence.social_class", className), y);
         y += LINE_HEIGHT;

         // there is no higher class to develop towards
         if (householdRepresentative.getSocialClass() < VillagerInfo.MAX_SOCIAL_CLASS_LEVEL) {
            int points = (int) householdRepresentative.getSocialDevelopmentPoints();
            Component percentage = Component.literal(points + "%").withColor(Colors.SOCIAL_CLASS);
            drawLine(graphics, Component.translatable("menu.building.residence.social_development", percentage), y);
         }
      }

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

   private void drawLine(GuiGraphics graphics, Component text, int y) {
      graphics.drawString(font, text, getX(), y, Colors.MENU_TEXT_DARK, false);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      return List.of();
   }

   @Override
   public void refresh() {
      this.occupants = BuildingUtil.getOccupants(context.building(), ClientVillagerStore.INSTANCE);

      householdRepresentative = null;
      for (VillagerInfo occupant : occupants) {
         if (occupant.isChild())
            continue;
         if (householdRepresentative == null || occupant.getSocialClass() > householdRepresentative.getSocialClass())
            householdRepresentative = occupant;
      }
   }
}
