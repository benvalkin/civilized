package com.uncreated.civilized.ui.menu.building.widgets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import net.minecraft.client.renderer.RenderPipelines;
import com.uncreated.civilized.core.building.production.bills.RecipeAllowed;

import lombok.Getter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class RecipeAllowedIcon extends AbstractWidget {

   // note that blitSprite omits the full path
   private static final Identifier CHECKMARK =
         Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "icon/checkmark_long");
   private static final Identifier X = Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "icon/x_long");

   private final int iconSize;

   @Getter
   private RecipeAllowed recipeAllowed;

   Identifier imageToDraw;

   public RecipeAllowedIcon(int x, int y, int iconSize) {
      super(x, y, iconSize, iconSize, Component.literal("Recipe Allowed"));
      this.iconSize = iconSize;
   }

   public RecipeAllowedIcon changeStateToAllowed(Tooltip helpTooltip) {
      imageToDraw = null;
      recipeAllowed = RecipeAllowed.ALLOWED;
      this.setTooltip(helpTooltip);
      return this;
   }

   public RecipeAllowedIcon changeStateNotAllowed(Tooltip helpTooltip) {
      imageToDraw = X;
      recipeAllowed = RecipeAllowed.NOT_ALLOWED;
      this.setTooltip(helpTooltip);
      return this;
   }

   public RecipeAllowedIcon changeStateToInvalid() {
      imageToDraw = null;
      recipeAllowed = RecipeAllowed.INVALID_RECIPE;
      this.setTooltip(null);
      return this;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
      if (imageToDraw == null)
         return;

      guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, imageToDraw, getX(), getY(), iconSize, iconSize);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {

   }
}
