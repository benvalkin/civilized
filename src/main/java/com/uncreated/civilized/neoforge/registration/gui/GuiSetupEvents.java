package com.uncreated.civilized.neoforge.registration.gui;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import com.uncreated.civilized.client.notifications.MessageTopLeftFeed;
import com.uncreated.civilized.ui.menu.building.ABuildingMenuScreen;
import com.uncreated.civilized.ui.menu.building.BuildingMenu;
import com.uncreated.civilized.ui.menu.building.BuildingScreens;

import com.uncreated.civilized.ui.menu.trading.TradingMenu;
import com.uncreated.civilized.ui.menu.trading.TradingMenuScreen;
import com.uncreated.civilized.ui.menu.villager.VillagerMenu;
import com.uncreated.civilized.ui.menu.villager.VillagerScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public class GuiSetupEvents {

   @SubscribeEvent
   public static void registerScreens(RegisterMenuScreensEvent event) {
      // every building screen shares this one menu type. The building's BuildingType decides which screen it gets.
      event.register(
            GuiRegistry.BUILDING_MENU.get(),
            (MenuScreens.ScreenConstructor<BuildingMenu, ABuildingMenuScreen>) (buildingMenu, inventory,
                  component) -> BuildingScreens.create(buildingMenu, inventory));

      event.register(
              GuiRegistry.TRADING_MENU.get(),
              (MenuScreens.ScreenConstructor<TradingMenu, TradingMenuScreen>) TradingMenuScreen::new);

      event.register(
            GuiRegistry.VILLAGER_MENU.get(),
            (MenuScreens.ScreenConstructor<VillagerMenu, VillagerScreen>) VillagerScreen::new);
   }

   @SubscribeEvent
   public static void registerGuiLayers(RegisterGuiLayersEvent event) {
      event.registerBelow(
            VanillaGuiLayers.CHAT,
            Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "notification_feed"),
            MessageTopLeftFeed.INSTANCE::extractRenderState);
   }
}
