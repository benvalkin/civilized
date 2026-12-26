package com.uncreated.civilized.ui.menu.building.widgets;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.requirement.registry.BuildingLevelPerksTooltips;
import com.uncreated.civilized.core.building.requirement.registry.BuildingRequirementList;
import com.uncreated.civilized.core.building.requirement.registry.BuildingRequirements;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class BuildingLevelWidget extends AbstractWidget {

   private final Font font;

   /**
    * @param labelKey
    *           translation key for the label, which is given the building's level
    */
   public BuildingLevelWidget(Font font, int x, int y, String labelKey, Building building) {
      this(
            font,
            x,
            y,
            Component.translatable(labelKey, Building.upgradeLevelTranslationFull(building.getUpgradeLevel())),
            building);
   }

   private BuildingLevelWidget(Font font, int x, int y, Component label, Building building) {
      super(x, y, font.width(label), font.lineHeight, label);
      this.font = font;

      BuildingRequirements.find(building.getBuildingType(), building.getUpgradeLevel())
            .flatMap(BuildingRequirementList::perks)
            .ifPresent(
                  perks -> this.setTooltip(
                        Tooltip.create(
                              BuildingLevelPerksTooltips
                                    .withHeading(Component.translatable("menu.building.info.level.perks"), perks))));
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      graphics.text(font, getMessage(), getX(), getY(), Colors.MENU_TEXT_DARK, false);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
