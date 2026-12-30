package com.uncreated.civilized.ui.menu.building;

import java.time.Duration;
import java.util.List;

import com.uncreated.civilized.client.renderer.BuildingBoundsDragTool;
import com.uncreated.civilized.client.renderer.BuildingBoundsVisualizer;
import com.uncreated.civilized.networking.packets.DeleteBuilding;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class BuildingSettingsTab extends ABuildingScreenTab {

   private static final Duration VISUALIZE_BOUNDS_DURATION = Duration.ofSeconds(30);

   private final Checkbox autoAssignOccupants;
   private final Button visualizeBounds;
   private final Button decommission;
   private final Button decommissionConfirm;
   private final Button decommissionCancel;

   private boolean decommissionRequested;

   public BuildingSettingsTab(ITabHost tabHost, Font font, BuildingScreenContext context) {
      super(tabHost, font, Component.translatable("menu.building.settings.tab.heading"), context);
      decommissionRequested = false;

      autoAssignOccupants =
            Checkbox.builder(Component.translatable("menu.building.settings.option.auto_assign_occupants"), font)
                  .pos(getX(), getY() + 15)
                  .maxWidth(width)
                  .build();

      visualizeBounds =
            Button.builder(
                  Component.translatable("menu.building.settings.option.visualize_bounds"),
                  this::onPressVisualizeBounds)
                  .pos(getX(), getY() + 15)
                  .size(120, 18)
                  .tooltip(
                        Tooltip.create(
                              Component.translatable(
                                    "menu.building.settings.option.visualize_bounds.tooltip",
                                    VISUALIZE_BOUNDS_DURATION.toSeconds())))
                  .build();

      decommission =
            Button.builder(
                  Component.translatable("menu.building.settings.option.delete_building"),
                  this::onPressDecommission).pos(getX(), getY() + 37).size(120, 18).build();

      decommissionConfirm =
            Button.builder(Component.translatable("gui.misc.button.confirm"), this::onPressDecommissionConfirm)
                  .pos(getX() + width / 2 + 5, getBottom() - 20)
                  .size(width / 2 - 5, 18)
                  .build();

      decommissionCancel =
            Button.builder(Component.translatable("gui.misc.button.cancel"), this::onPressDecommissionCancel)
                  .pos(getX(), getBottom() - 20)
                  .size(width / 2 - 5, 18)
                  .build();

   }

   private void onPressVisualizeBounds(Button button) {
      BuildingBoundsVisualizer.show(
            BuildingBoundsVisualizer.Channel.VISUALIZE_BUILDING_BOUNDS,
            List.of(),
            context.building().getBounds(),
            BuildingBoundsDragTool.BOX_COLOR_VALID,
            VISUALIZE_BOUNDS_DURATION,
            () -> true);

      // close screen immediately so the player can look at the bounds
      if (Minecraft.getInstance().player != null)
         Minecraft.getInstance().player.closeContainer();
   }

   private void onPressDecommission(Button button) {
      decommissionRequested = true;
   }

   private void onPressDecommissionConfirm(Button button) {
      ClientPacketDistributor.sendToServer(new DeleteBuilding(context.building().getBuildingId()));
      Minecraft.getInstance().gui.setScreen(null);
      decommissionRequested = false;
   }

   private void onPressDecommissionCancel(Button button) {
      decommissionRequested = false;
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {

      if (decommissionRequested) {

         MutableComponent titleDecommission =
               Component.translatable("menu.building.settings.option.delete_building").withStyle(ChatFormatting.RED);
         graphics.textWithWordWrap(
               font,
               titleDecommission,
               getX() + (width - font.width(titleDecommission)) / 2,
               getY(),
               width,
               Colors.MENU_TEXT_DARK,
               false);

         graphics.textWithWordWrap(
               font,
               Component.translatable("menu.building.settings.option.delete_building.confirm"),
               getX(),
               getY() + 20,
               width,
               Colors.MENU_TEXT_DARK,
               false);
         decommissionConfirm.extractRenderState(graphics, mouseX, mouseY, partialTicks);
         decommissionCancel.extractRenderState(graphics, mouseX, mouseY, partialTicks);
         return;
      }

      super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);
      // autoAssignOccupants.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      visualizeBounds.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      decommission.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      // only what's showing can be clicked, or the hidden confirm button would decommission the building without asking
      if (decommissionRequested)
         return List.of(decommissionConfirm, decommissionCancel);

      return List.of(/* autoAssignOccupants, */visualizeBounds, decommission);
   }
}
