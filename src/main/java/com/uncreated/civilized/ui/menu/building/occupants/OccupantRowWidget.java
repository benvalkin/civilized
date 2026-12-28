package com.uncreated.civilized.ui.menu.building.occupants;

import java.util.List;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.ui.components.widget.CompactSkillWidget;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class OccupantRowWidget extends AbstractContainerWidget {

   public static final int HEIGHT = 18;
   public static final int BUTTON_WIDTH = 50;
   public static final int BUTTON_HEIGHT = 14;

   private static final int DETAIL_X = 110;
   private static final int DETAIL_GAP = 4;
   public static final int SKILL_WIDGET_WIDTH = 40;

   private final Font font;
   private final VillagerInfo villager;
   @Nullable
   private final Button button;
   @Nullable
   private final CompactSkillWidget skillWidget1;
   @Nullable
   private final CompactSkillWidget skillWidget2;

   public OccupantRowWidget(int x, int y, int width, Font font, VillagerInfo villager, @Nullable Button button) {
      this(x, y, width, font, villager, button, null);
   }

   public OccupantRowWidget(
         int x,
         int y,
         int width,
         Font font,
         VillagerInfo villager,
         @Nullable Button button,
         VillagerSkill skill) {
      this(x, y, width, font, villager, button, skill, null);
   }

   public OccupantRowWidget(
         int x,
         int y,
         int width,
         Font font,
         VillagerInfo villager,
         @Nullable Button button,
         @Nullable VillagerSkill skill1,
         @Nullable VillagerSkill skill2) {
      super(x, y, width, HEIGHT, Component.literal(villager.getFullName()));
      this.font = font;
      this.villager = villager;
      this.button = button;
      if (button != null) { // button can be repositioned anywhere
         button.setPosition(x + width - BUTTON_WIDTH, y + (HEIGHT - BUTTON_HEIGHT) / 2);
         button.setSize(BUTTON_WIDTH, BUTTON_HEIGHT);
      }

      if (skill1 != null) {

         int skill1X = getButtonLeft() - DETAIL_GAP - 50;
         int skillY = y + (HEIGHT - font.lineHeight) / 2 + 1;
         int skillWidgetWidth;
         if (skill2 != null) {
            skillWidgetWidth = SKILL_WIDGET_WIDTH / 2;
            int skill2X = skill1X + skillWidgetWidth;
            this.skillWidget2 =
                  new CompactSkillWidget(
                        font,
                        skill2X,
                        skillY,
                        skillWidgetWidth,
                        villager.getSkills().getSkill(skill2));
         } else {
            skillWidget2 = null;
            skillWidgetWidth = SKILL_WIDGET_WIDTH;
         }

         this.skillWidget1 =
               new CompactSkillWidget(font, skill1X, skillY, skillWidgetWidth, villager.getSkills().getSkill(skill1));
      } else {
         this.skillWidget1 = null;
         this.skillWidget2 = null;
      }
   }

   private int getButtonLeft() {
      return (button != null ? button.getX() : getRight()) + DETAIL_GAP;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      int textY = getY() + (HEIGHT - font.lineHeight) / 2 + 1;
      graphics.text(font, villager.getFullName(), getX(), textY, Colors.MENU_TEXT_DARK, false);

      int detailRight = (skillWidget1 != null ? skillWidget1.getX() : getButtonLeft()) - DETAIL_GAP;
      String job =
            font.plainSubstrByWidth(villager.getTitleTranslation().getString(), detailRight - (getX() + DETAIL_X));
      graphics.text(font, job, getX() + DETAIL_X, textY, Colors.BUILDING_DARK, false);

      if (skillWidget1 != null)
         skillWidget1.extractRenderState(graphics, mouseX, mouseY, partialTick);

      if (skillWidget2 != null)
         skillWidget2.extractRenderState(graphics, mouseX, mouseY, partialTick);

      if (button != null)
         button.extractRenderState(graphics, mouseX, mouseY, partialTick);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      return button != null ? List.of(button) : List.of();
   }

   @Override
   protected int contentHeight() {
      return height;
   }

   @Override
   protected double scrollRate() {
      return 0;
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
   }
}
