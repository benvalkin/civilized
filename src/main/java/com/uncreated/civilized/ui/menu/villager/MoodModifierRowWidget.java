package com.uncreated.civilized.ui.menu.villager;

import java.util.Objects;

import org.jetbrains.annotations.Nullable;

import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class MoodModifierRowWidget extends AbstractWidget {

   public static final int HEIGHT = 12;
   private static final int PADDING_X = 10;

   private final Font font;
   private final ActiveMoodModifier modifier;
   @Nullable
   private Component timeLeft;

   public MoodModifierRowWidget(int x, int y, int width, Font font, ActiveMoodModifier modifier) {
      super(x, y, width, HEIGHT, modifier.headline());
      this.font = font;
      this.modifier = modifier;
      setTooltip(Tooltip.create(modifier.description()));
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      // read only widget - mouse clicks are ignored
      return false;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {

      updateTimeLeftTooltip(); // 'time left' line needs to manually updated every tick as time progress because that's
                               // how tooltips work

      int textY = getY() + (HEIGHT - font.lineHeight) / 2 + 1;
      graphics.text(font, getMessage(), getX() + PADDING_X, textY, Colors.TEXT_LIGHT_MUTED);

      String value = String.format("%+d", modifier.value());

      int valueColour = modifier.getValueColor();

      graphics.text(font, value, getRight() - PADDING_X - font.width(value), textY, valueColour);
   }

   private void updateTimeLeftTooltip() {
      @Nullable
      Component timeLeft = buildTimeLeftLine();
      if (timeLeft == null)
         return;

      if (Objects.equals(timeLeft, this.timeLeft))
         return; // text is the same as before - no need to update it

      this.timeLeft = timeLeft;
      Component timeLeftLine = timeLeft.copy().withColor(Colors.TEXT_LIGHT_MUTED);
      setTooltip(Tooltip.create(modifier.description().copy().append("\n").append(timeLeftLine)));
   }

   private @Nullable Component buildTimeLeftLine() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level == null)
         return null;

      if (modifier.expiresAtDayTime() == ActiveMoodModifier.NO_EXPIRY)
         return null;

      long ticksLeft = Math.max(0, modifier.expiresAtDayTime() - minecraft.level.getOverworldClockTime());
      if (ticksLeft >= 24000) {
         int days = Math.round((float) ticksLeft / 24000);
         String key = days == 1 ? "menu.villager.mood.time_left.day" : "menu.villager.mood.time_left.days";
         return Component.translatable(key, days);
      }

      int hours = Math.max(1, (int) Math.ceil((double) ticksLeft / 1000));
      String key = hours == 1 ? "menu.villager.mood.time_left.hour" : "menu.villager.mood.time_left.hours";
      return Component.translatable(key, hours);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      defaultButtonNarrationText(narrationElementOutput);
   }
}
