package com.uncreated.civilized.ui.menu.building.occupants;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;

import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.ui.components.widget.CompactSkillWidget;
import com.uncreated.civilized.ui.components.widget.MoodBarWidget;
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
   public static final int BAR_WIDGET_WIDTH = 40;
   private static final int MOOD_BAR_WIDTH = 50;

   private final Font font;
   private final VillagerInfo villager;
   @Nullable
   private final Button button;
   @Nullable
   private CompactSkillWidget skillWidget1;
   @Nullable
   private CompactSkillWidget skillWidget2;
   @Nullable
   private MoodBarWidget moodBarWidget;

   public OccupantRowWidget(int x, int y, int width, Font font, VillagerInfo villager, @Nullable Button button) {
      this(x, y, width, font, villager, button, true, null, null);
   }

   public OccupantRowWidget(
         int x,
         int y,
         int width,
         Font font,
         VillagerInfo villager,
         @Nullable Button button,
         VillagerSkill skill) {
      this(x, y, width, font, villager, button, false, skill, null);
   }

   public OccupantRowWidget(
         int x,
         int y,
         int width,
         Font font,
         VillagerInfo villager,
         @Nullable Button button,
         VillagerSkill skill1,
         VillagerSkill skill2) {
      this(x, y, width, font, villager, button, false, skill1, skill2);
   }

   public OccupantRowWidget(
         int x,
         int y,
         int width,
         Font font,
         VillagerInfo villager,
         @Nullable Button button,
         boolean showMood,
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

      int barWidgetX = getButtonLeft() - DETAIL_GAP - 50;
      int barWidgetY = y + (HEIGHT - font.lineHeight) / 2 + 1;
      if (showMood) {
         Optional<CivilizedVillager> civilizedVillager =
               ClientVillagerStore.INSTANCE.findLoaded(List.of(villager)).stream().findFirst();
         if (civilizedVillager.isPresent()) {
            // the mood bar's text sits 2 pixels below its top, so this lines it up with the rest of the row
            this.moodBarWidget =
                  new MoodBarWidget(font, barWidgetX, barWidgetY - 2, MOOD_BAR_WIDTH, civilizedVillager.get())
                        .lightMode();
         }
      } else if (skill1 != null) {
         int skill1X = barWidgetX;
         int skillY = barWidgetY;
         int skillWidgetWidth;
         if (skill2 != null) {
            skillWidgetWidth = BAR_WIDGET_WIDTH / 2;
            int skill2X = skill1X + skillWidgetWidth;
            this.skillWidget2 =
                  new CompactSkillWidget(
                        font,
                        skill2X,
                        skillY,
                        skillWidgetWidth,
                        villager.getSkills().getSkill(skill2));
         } else {
            skillWidgetWidth = BAR_WIDGET_WIDTH;
         }

         this.skillWidget1 =
               new CompactSkillWidget(font, skill1X, skillY, skillWidgetWidth, villager.getSkills().getSkill(skill1));
      }
   }

   private int getDetailRight() {
      if (moodBarWidget != null)
         return moodBarWidget.getX() - DETAIL_GAP;
      if (skillWidget1 != null)
         return skillWidget1.getX() - DETAIL_GAP;
      return getButtonLeft() - DETAIL_GAP;
   }

   private int getButtonLeft() {
      return (button != null ? button.getX() : getRight()) + DETAIL_GAP;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      int textY = getY() + (HEIGHT - font.lineHeight) / 2 + 1;
      graphics.text(font, villager.getFullName(), getX(), textY, Colors.MENU_TEXT_DARK, false);

      String job =
            font.plainSubstrByWidth(villager.getTitleTranslation().getString(), getDetailRight() - (getX() + DETAIL_X));
      graphics.text(font, job, getX() + DETAIL_X, textY, Colors.BUILDING_DARK, false);

      if (moodBarWidget != null)
         moodBarWidget.extractRenderState(graphics, mouseX, mouseY, partialTick);
      else {
         if (skillWidget1 != null)
            skillWidget1.extractRenderState(graphics, mouseX, mouseY, partialTick);

         if (skillWidget2 != null)
            skillWidget2.extractRenderState(graphics, mouseX, mouseY, partialTick);
      }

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
