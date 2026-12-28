package com.uncreated.civilized.client.notifications;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;
import com.uncreated.civilized.core.notifications.Severity;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Short messages listed in the top left corner of the screen. */
public class MessageTopLeftFeed {

   public static final MessageTopLeftFeed INSTANCE = new MessageTopLeftFeed();

   private static final int MAX_MESSAGES = 5;
   private static final int SCREEN_MARGIN = 4;
   private static final int MESSAGE_SPACING = 3;
   private static final int MAX_TEXT_WIDTH = 240;
   private static final int LINE_HEIGHT = 9;
   private static final int TEXT_Y_OFFSET = 1;
   private static final int ICON_SIZE = 10;
   private static final int ITEM_SIZE = 16;
   private static final int TEXT_X_WITH_ICON = ICON_SIZE + 4;

   private static final int FADE_TICKS = 20;
   /** Messages that arrive this close together only play their sound once. */
   private static final int SOUND_COOLDOWN_TICKS = 10;
   private static final float SOUND_VOLUME = 0.65F;

   private final List<Message> messages = new ArrayList<>();

   private record Message(Component text, Severity severity, ItemStack icon, int addedAt) {
   }

   private MessageTopLeftFeed() {
   }

   public void addMessage(Component text, Severity severity, ItemStack icon) {
      int now = currentTick();
      if (!hasJustPlayedSound(severity, now))
         playSound(severity);

      messages.add(new Message(text, severity, icon, now));
      if (messages.size() > MAX_MESSAGES)
         messages.removeFirst();
   }

   public void clear() {
      messages.clear();
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
      float now = currentTick() + deltaTracker.getGameTimeDeltaPartialTick(false);
      messages.removeIf(message -> now >= message.addedAt() + displayTicks(message.severity()));

      Minecraft minecraft = Minecraft.getInstance();
      // the F3 screen uses the same corner
      if (minecraft.gui.hud.isHidden() || minecraft.debugEntries.isOverlayVisible())
         return;

      int y = SCREEN_MARGIN;
      for (Message message : messages) {
         float ticksLeft = message.addedAt() + displayTicks(message.severity()) - now;
         float visibility = Mth.clamp(ticksLeft / FADE_TICKS, 0.0F, 1.0F);
         y += extractMessage(graphics, minecraft.font, message, y, visibility) + MESSAGE_SPACING;
      }
   }

   /** Returns the height of the message. */
   private int extractMessage(GuiGraphicsExtractor graphics, Font font, Message message, int y, float visibility) {
      int textX = SCREEN_MARGIN;
      if (!message.icon().isEmpty()) {
         // items can't be drawn see-through, so the icon slides off the screen while the text fades
         float slide = (1.0F - visibility) * (SCREEN_MARGIN + ICON_SIZE);
         extractIcon(graphics, message.icon(), SCREEN_MARGIN - slide, y);
         textX += TEXT_X_WITH_ICON;
      }

      int maxTextWidth = Math.min(MAX_TEXT_WIDTH, graphics.guiWidth() / 2);
      List<FormattedCharSequence> lines = font.split(message.text(), maxTextWidth);
      int color = ARGB.multiplyAlpha(Colors.TEXT_LIGHT, visibility);
      for (int i = 0; i < lines.size(); i++)
         graphics.text(font, lines.get(i), textX, y + i * LINE_HEIGHT + TEXT_Y_OFFSET, color);

      return lines.size() * LINE_HEIGHT;
   }

   private static void extractIcon(GuiGraphicsExtractor graphics, ItemStack icon, float x, float y) {
      float scale = (float) ICON_SIZE / ITEM_SIZE;
      graphics.pose().pushMatrix();
      graphics.pose().translate(x, y);
      graphics.pose().scale(scale, scale);
      graphics.fakeItem(icon, 0, 0);
      graphics.pose().popMatrix();
   }

   private boolean hasJustPlayedSound(Severity severity, int now) {
      for (Message message : messages) {
         if (getSound(message.severity()) == getSound(severity) && now - message.addedAt() < SOUND_COOLDOWN_TICKS)
            return true;
      }
      return false;
   }

   private static void playSound(Severity severity) {
      Pair<SoundEvent, Float> sound = getSound(severity);
      SoundEvent first = sound.getFirst();
      float pitch = sound.getSecond();
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(first, pitch, SOUND_VOLUME));
   }

   private static Pair<SoundEvent, Float> getSound(Severity severity) {
      return switch (severity) {
      case POSITIVE -> Pair.of(SoundEvents.NOTE_BLOCK_CHIME.value(), 1F);
      case INFO -> Pair.of(SoundEvents.BRUSH_GENERIC, 1F);
      case MINOR -> Pair.of(SoundEvents.PINK_PETALS_HIT, 1F);
      case MAJOR -> Pair.of(SoundEvents.RED_SHRUB_PLACE, 1F);
      case CRITICAL -> Pair.of(SoundEvents.RESIN_BREAK, 1F);
      };
   }

   private static float displayTicks(Severity severity) {
      int ticks = switch (severity) {
      case POSITIVE, INFO -> 7 * 20;
      case MINOR, MAJOR, CRITICAL -> 8 * 20;
      };
      // vanilla's accessibility setting for how long notifications stay up
      return ticks * Minecraft.getInstance().options.notificationDisplayTime().get().floatValue();
   }

   /** Doesn't advance while the game is paused, so messages aren't missed behind the pause menu. */
   private static int currentTick() {
      return Minecraft.getInstance().gui.hud.getGuiTicks();
   }
}
