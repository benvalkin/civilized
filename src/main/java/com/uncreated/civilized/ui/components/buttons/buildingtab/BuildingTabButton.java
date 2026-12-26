package com.uncreated.civilized.ui.components.buttons.buildingtab;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import net.minecraft.client.renderer.RenderPipelines;
import java.util.function.Function;

import com.uncreated.civilized.ui.tabs.ATab;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.resources.Identifier;

public class BuildingTabButton extends ImageButton {

   protected static final WidgetSprites SPRITES =
         new WidgetSprites(
               Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "widget/button_building_tab"),
               Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "widget/button_building_tab"),
               Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "widget/button_building_tab_selected"));
   private static final int IMAGE_WIDTH = 32;
   private static final int IMAGE_HEIGHT = 32;
   private final Identifier iconTexture;
   private final int imageX;
   private final int imageY;
   protected static final int BUTTON_SPACING = 23;

   public BuildingTabButton(
         ITabHost tabHost,
         int buttonTabIndex,
         Identifier iconTexture,
         Tooltip tooltip,
         Function<ITabHost, ATab> createTab) {
      super(
            tabHost.getFirstTabButtonX(),
            tabHost.getFirstTabButtonY() + buttonTabIndex * BUTTON_SPACING,
            28,
            20,
            SPRITES,
            b -> {
               ATab tab = createTab.apply(tabHost);
               tabHost.changeTab(tab);
            });
      this.iconTexture = iconTexture;
      imageX = tabHost.getFirstTabButtonX() - 2;
      imageY = tabHost.getFirstTabButtonY() - 7 + buttonTabIndex * BUTTON_SPACING;
      this.setTooltip(tooltip);
   }

   @Override
   public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
      Identifier resourcelocation = this.sprites.get(this.isActive(), this.isHoveredOrFocused());
      guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, resourcelocation, imageX, imageY, IMAGE_WIDTH, IMAGE_HEIGHT);
      guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, iconTexture, imageX, imageY, IMAGE_WIDTH, IMAGE_HEIGHT);
   }
}
