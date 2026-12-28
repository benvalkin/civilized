package com.uncreated.civilized.ui.menu.building.worksite.animalfarm;

import com.uncreated.civilized.ui.menu.building.BuildingMenu;
import com.uncreated.civilized.ui.menu.building.worksite.animalfarm.tabs.AnimalFoodTab;
import com.uncreated.civilized.ui.menu.building.worksite.animalfarm.tabs.CowFarmInfoTab;
import com.uncreated.civilized.ui.tabs.ATab;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class CowFarmBuildingScreen extends AnimalFarmBuildingScreen {

   public CowFarmBuildingScreen(BuildingMenu menu, Inventory playerInventory, Component title) {
      super(menu, playerInventory, title);
   }

   @Override
   protected ATab createDefaultTab(ITabHost tabHost) {
      return new CowFarmInfoTab(tabHost, this.font, context, t -> new AnimalFoodTab(t, this.font, context, this));
   }
}
