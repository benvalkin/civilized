package com.uncreated.civilized.client.notifications;

import java.util.ArrayList;
import java.util.List;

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
public class NotificationFeed {

   public static final NotificationFeed INSTANCE = new NotificationFeed();

   private static final int MAX_MESSAGES = 5;
   private static final int SCREEN_MARGIN = 4;
   private static final int MESSAGE_SPACING = 3;
   private static final int MAX_TEXT_WIDTH = 240;
   private static final int LINE_HEIGHT = 9;
   private static final int ICON_SIZE = 8;
   private static final int ITEM_SIZE = 16;
   private static final int TEXT_X_WITH_ICON = ICON_SIZE + 4;

   private static final int FADE_TICKS = 20;
   /** Messages that arrive this close together only play their sound once. */
   private static final int SOUND_COOLDOWN_TICKS = 10;
   private static final float SOUND_VOLUME = 0.5F;

   private final List<Message> messages = new ArrayList<>();

   private record Message(Component text, Severity severity, ItemStack icon, int addedAt) {
   }

   private NotificationFeed() {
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
         graphics.text(font, lines.get(i), textX, y + i * LINE_HEIGHT, color);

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
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(getSound(severity), 1.0F, SOUND_VOLUME));
   }

   private static SoundEvent getSound(Severity severity) {
      return switch (severity) {
      case POSITIVE -> SoundEvents.NOTE_BLOCK_CHIME.value();
      case INFO -> SoundEvents.AMETHYST_BLOCK_CHIME;
      case MINOR, MAJOR, CRITICAL -> SoundEvents.NOTE_BLOCK_BELL.value();
      };
   }

   private static float displayTicks(Severity severity) {
      int ticks = switch (severity) {
      case POSITIVE, INFO -> 6 * 20;
      case MINOR, MAJOR, CRITICAL -> 7 * 20;
      };
      // vanilla's accessibility setting for how long notifications stay up
      return ticks * Minecraft.getInstance().options.notificationDisplayTime().get().floatValue();
   }

   /** Doesn't advance while the game is paused, so messages aren't missed behind the pause menu. */
   private static int currentTick() {
      return Minecraft.getInstance().gui.hud.getGuiTicks();
   }
}
