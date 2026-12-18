package com.uncreated.civilized.ui.menu.building.residence.tabs;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.Gender;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.ui.components.widget.SocialDevelopmentProgressWidget;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.ABuildingScreenTab;
import com.uncreated.civilized.ui.menu.building.IBuildingInfoTab;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public class ResidenceInfoTab extends ABuildingScreenTab implements IBuildingInfoTab {

   private static final int TOP = 20;
   private static final int LINE_HEIGHT = 12;

   private List<VillagerInfo> occupants = List.of();
   @Nullable
   private VillagerInfo householdRepresentative;
   @Nullable
   private SocialDevelopmentProgressWidget socialDevelopmentProgress;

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

         if (socialDevelopmentProgress != null) {
            drawLine(graphics, socialDevelopmentLabel(), y);
            socialDevelopmentProgress.render(graphics, mouseX, mouseY, partialTicks);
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

   private static Component socialDevelopmentLabel() {
      return Component.translatable("menu.building.residence.social_development_progress");
   }

   @Override
   public List<? extends GuiEventListener> children() {
      return List.of();
   }

   @Override
   public void refresh() {
      this.occupants = BuildingUtil.getOccupants(context.building(), ClientVillagerStore.INSTANCE);

      householdRepresentative = null;
      Set<UUID> adultIds = new HashSet<>();
      for (VillagerInfo occupant : occupants) {
         if (occupant.isChild())
            continue;
         adultIds.add(occupant.getVillagerId());
         if (householdRepresentative == null || householdRepresentative.getGender() == Gender.FEMALE)
            householdRepresentative = occupant;
      }
      socialDevelopmentProgress = createSocialDevelopmentProgressWidget(adultIds);
   }

   private @Nullable SocialDevelopmentProgressWidget createSocialDevelopmentProgressWidget(Set<UUID> household) {
      boolean isFamilyHome = context.building().getBuildingType().isFamilyResidence();
      if (!isFamilyHome || householdRepresentative == null
            || householdRepresentative.getSocialClass() >= VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         return null;

      // widget is positioned after the label text "Next class progress:"
      int x = getX() + font.width(socialDevelopmentLabel()) + font.width(" ");
      int y = getY() + TOP + LINE_HEIGHT * 3 - 2;
      // only villagers near the player are loaded on the client, so mood may be known for some parents
      return new SocialDevelopmentProgressWidget(
            font,
            x,
            y,
            householdRepresentative,
            findClientLoadedVillagers(household)).lightMode();
   }

   private List<CivilizedVillager> findClientLoadedVillagers(Set<UUID> villagerIds) {
      List<CivilizedVillager> found = new ArrayList<>();
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null || villagerIds.isEmpty())
         return found;

      for (Entity entity : level.entitiesForRendering()) {
         if (entity instanceof CivilizedVillager villager && villagerIds.contains(villager.getVillagerId()))
            found.add(villager);
      }
      return found;
   }
}
