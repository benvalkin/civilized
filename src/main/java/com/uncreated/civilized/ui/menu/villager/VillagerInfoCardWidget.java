package com.uncreated.civilized.ui.menu.villager;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.skills.CapableSkillValue;
import com.uncreated.civilized.core.villagerinfo.skills.SkillValue;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkills;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.VillagerHunger;
import com.uncreated.civilized.ui.components.widget.MoodBarWidget;
import com.uncreated.civilized.ui.components.widget.SkillWidget;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class VillagerInfoCardWidget extends AbstractWidget {

   public static final int WIDTH = 140;

   private static final int PADDING = 8;
   private static final int SECTION_GAP = 6;
   private static final int ICON_SIZE = 9;
   private static final int ICON_SPACING = 8;
   private static final int ICON_ROW_GAP = 2;
   private static final int MOOD_GAP = 4;
   private static final int SKILLS_SHOWN = 4;
   private static final int SKILL_INDENT = 4;

   private static final Identifier HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
   private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
   private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
   private static final Identifier FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
   private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
   private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");

   private final Font font;
   private final CivilizedVillager villager;
   private final MoodBarWidget moodBar;
   private final List<SkillWidget> skillRows = new ArrayList<>();

   /**
    * @param bottom
    *           the lowest Y coordinate of the card on the screen. The card is as tall as its contents.
    */
   public VillagerInfoCardWidget(Font font, CivilizedVillager villager, int x, int bottom) {
      super(x, 0, WIDTH, heightFor(font), Component.literal(villager.getInfo().getFullName()));
      this.font = font;
      this.villager = villager;
      setY(bottom - height);
      moodBar = createMoodBar();
      createSkillRows();
   }

   /**
    * Combined pixel height of the following child widgets stacked below each other: Name, title and social class, then
    * health, hunger and mood, then the skills heading and the list of skills.
    */
   private static int heightFor(Font font) {
      return skillListY(font) + SkillWidget.heightFor(font) * SKILLS_SHOWN + PADDING;
   }

   private static int skillListY(Font font) {
      return iconRowsBottom(font) + MOOD_GAP + MoodBarWidget.heightFor(font) + SECTION_GAP + font.lineHeight;
   }

   private static int iconRowsBottom(Font font) {
      return PADDING + font.lineHeight * 3 + SECTION_GAP + SECTION_GAP + ICON_SIZE * 2 + ICON_ROW_GAP;
   }

   private MoodBarWidget createMoodBar() {
      int y = getY() + iconRowsBottom(font) + MOOD_GAP;
      return new MoodBarWidget(font, getX() + PADDING, y, width - PADDING * 2, villager);
   }

   private void createSkillRows() {
      int x = getX() + PADDING + SKILL_INDENT;
      int y = getY() + skillListY(font);
      int rowWidth = getRight() - PADDING - x;
      for (CapableSkillValue skill : findBestSkills(villager.getInfo().getSkills())) {
         skillRows.add(new SkillWidget(font, x, y, rowWidth, new SkillValue(skill.skill(), skill.totalXp())));
         y += SkillWidget.heightFor(font);
      }

      // every row's bar starts after the longest name, so they line up
      int longestNameRight = x;
      for (SkillWidget row : skillRows)
         longestNameRight = Math.max(longestNameRight, row.getSkillNameRight());
      for (SkillWidget row : skillRows)
         row.alignBarAfter(longestNameRight);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      // card does not respond to clicks
      return false;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      graphics.fill(getX(), getY(), getRight(), getBottom(), VillagerScreen.PANEL_COLOUR);

      VillagerInfo info = villager.getInfo();
      int x = getX() + PADDING;
      int y = getY() + PADDING;
      int centreX = getX() + width / 2;

      graphics.centeredText(font, info.getFirstName(), centreX, y, Colors.TEXT_LIGHT);
      y += font.lineHeight;
      graphics.centeredText(
            font,
            info.getTitleTranslation().copy().withColor(Colors.BUILDING_LIGHT),
            centreX,
            y,
            Colors.TEXT_LIGHT_MUTED);
      y += font.lineHeight + SECTION_GAP;
      graphics.centeredText(
            font,
            VillagerInfo.getSocialClassTranslation(info.getSocialClass()).copy().withColor(Colors.TEXT_DARK_MUTED),
            centreX,
            y,
            Colors.TEXT_LIGHT_MUTED);
      y += font.lineHeight + SECTION_GAP;

      renderHealth(graphics, x, y);
      y += ICON_SIZE + ICON_ROW_GAP;
      renderHunger(graphics, x, y);
      y += ICON_SIZE + MOOD_GAP + MoodBarWidget.heightFor(font) + SECTION_GAP;

      moodBar.extractRenderState(graphics, mouseX, mouseY, partialTick);

      graphics.text(font, Component.translatable("menu.villager.skills"), x, y, Colors.TEXT_LIGHT);
      skillRows.forEach(row -> row.extractRenderState(graphics, mouseX, mouseY, partialTick));

   }

   private void renderHealth(GuiGraphicsExtractor graphics, int x, int y) {
      int hearts = Math.min(10, Mth.ceil(villager.getMaxHealth() / 2));
      int health = Mth.ceil(villager.getHealth());
      for (int i = 0; i < hearts; i++) {
         int iconX = x + i * ICON_SPACING;
         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_CONTAINER, iconX, y, ICON_SIZE, ICON_SIZE);
         if (health >= i * 2 + 2)
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_FULL, iconX, y, ICON_SIZE, ICON_SIZE);
         else if (health == i * 2 + 1)
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_HALF, iconX, y, ICON_SIZE, ICON_SIZE);
      }
   }

   private void renderHunger(GuiGraphicsExtractor graphics, int x, int y) {
      int hunger = villager.getHunger().hunger();
      int icons = VillagerHunger.MAX_HUNGER / 2;
      for (int i = 0; i < icons; i++) {
         // hunger icons are drawn from right to left (like the player's hunger bar) otherwise the half-hunger icon
         // looks like it's flipped.
         int iconX = x + (icons - 1 - i) * ICON_SPACING;
         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_EMPTY, iconX, y, ICON_SIZE, ICON_SIZE);
         if (hunger >= i * 2 + 2)
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_FULL, iconX, y, ICON_SIZE, ICON_SIZE);
         else if (hunger == i * 2 + 1)
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_HALF, iconX, y, ICON_SIZE, ICON_SIZE);
      }
   }

   private static List<CapableSkillValue> findBestSkills(VillagerSkills skills) {
      List<CapableSkillValue> best = skills.capableSkills();
      best.sort(Comparator.comparingInt(CapableSkillValue::totalXp).reversed());
      return best.subList(0, Math.min(SKILLS_SHOWN, best.size()));
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
