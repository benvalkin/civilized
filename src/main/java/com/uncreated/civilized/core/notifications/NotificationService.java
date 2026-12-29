package com.uncreated.civilized.core.notifications;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.CivilizedSavedData;
import com.uncreated.civilized.core.settlement.permission.PlayerPermission;
import com.uncreated.civilized.core.settlement.permission.ServerSettlementPermissionStore;
import com.uncreated.civilized.networking.packets.ShowNotification;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class NotificationService extends CivilizedSavedData {

   public static NotificationService INSTANCE;

   public static final String STORAGE_FILE_NAME = "civilized_notifications";
   private static final String FIELD_NOTIFICATIONS = "notifications";

   private static final int TICK_INTERVAL = 20 * 10;

   private final Map<String, PendingNotification> notifications = new HashMap<>();
   private final Map<String, DelayedNotification> delayedNotifications = new HashMap<>();
   private @Nullable MinecraftServer server;

   public static void loadServer(MinecraftServer server) {
      INSTANCE = loadOrCreate(server, STORAGE_FILE_NAME, NotificationService::new, NotificationService::load);
      INSTANCE.server = server;
   }

   public void sendNotification(Notification notification) {
      PendingNotification existing = notifications.get(notification.key());
      if (existing != null) {
         // do not resend similar notifications
         existing.resolved(false); // unresolve in case it was recently resolved
         existing.notification(notification); // update the existing's notification in case it's different
         return;
      }
      PendingNotification pendingNotification = new PendingNotification(notification, server.overworld().getGameTime());
      notifications.put(notification.key(), pendingNotification);
      setDirty();
      pushNotificationToRelevantPlayers(pendingNotification);
   }

   public void sendNotification(Notification notification, Delay delay) {

      PendingNotification existingAlreadySent = notifications.get(notification.key());
      // do not resend similar notifications,
      // unresolve existing notifications recently resolved,
      // update existing's notification instances in case the new one is different
      if (existingAlreadySent != null) {
         existingAlreadySent.resolved(false);
         existingAlreadySent.notification(notification);
         return;
      }
      // must do the same thing if the notification is still waiting to be sent
      DelayedNotification existingNotSentYet = delayedNotifications.get(notification.key());
      if (existingNotSentYet != null) {
         existingNotSentYet.notification(notification); // update the existing's notification in case it's different
         return;
      }
      DelayedNotification delayedNotification =
            new DelayedNotification(notification, delay, server.overworld().getGameTime());
      delayedNotifications.put(notification.key(), delayedNotification);
   }

   private void sendDelayedNotifications(long gameTime) {
      Set<String> finished = new HashSet<>();
      for (Map.Entry<String, DelayedNotification> entry : delayedNotifications.entrySet()) {
         DelayedNotification delayedNotification = entry.getValue();
         if (delayedNotification.isTimeToDeliver(gameTime)) {
            if (delayedNotification.isStillRelevant())
               sendNotification(delayedNotification.notification());

            finished.add(entry.getKey());
         }
      }
      for (String key : finished) {
         delayedNotifications.remove(key);
      }
   }

   public void tick(long gameTime) {

      if (gameTime % TICK_INTERVAL != 0)
         return;

      // because of the tick interval, delayed notifications may not be sent exactly on time.
      sendDelayedNotifications(gameTime);

      List<String> keysToRemove = new LinkedList<>();
      for (PendingNotification pending : notifications.values()) {
         if (pending.resolved() || pending.isExpired(gameTime)) {
            keysToRemove.add(pending.notification().key());
            continue;
         }

         if (!pending.delivered())
            pushNotificationToRelevantPlayers(pending);
      }

      for (String keyToRemove : keysToRemove)
         notifications.remove(keyToRemove);

      if (!keysToRemove.isEmpty())
         setDirty();
   }

   public void resolveNotification(@Nullable Notification notification) {
      if (notification == null)
         return;

      PendingNotification removed = notifications.remove(notification.key());
      if (removed != null) {
         removed.resolved(true);
         setDirty();
      }

      delayedNotifications.remove(notification.key());
   }

   private void pushNotificationToRelevantPlayers(PendingNotification pending) {
      Notification notification = pending.notification();
      List<ServerPlayer> players = findOnlinePlayers(notification.settlementId(), notification.receiver());
      if (players.isEmpty())
         return; // everyone is offline, so it's tried again later

      for (ServerPlayer player : players)
         PacketDistributor.sendToPlayer(player, ShowNotification.of(notification));

      pending.delivered(true);
      setDirty();
   }

   public void sendChatMessage(UUID settlementId, Receiver receiver, Component message) {
      for (ServerPlayer player : findOnlinePlayers(settlementId, receiver))
         player.sendSystemMessage(message);
   }

   private List<ServerPlayer> findOnlinePlayers(UUID settlementId, Receiver receiver) {
      List<ServerPlayer> players = new ArrayList<>();
      for (PlayerPermission permission : ServerSettlementPermissionStore.INSTANCE.getOrCreate(settlementId).entries()) {
         if (!Receiver.fromAccessLevel(permission.accessLevel()).contains(receiver))
            continue;

         ServerPlayer player = server.getPlayerList().getPlayer(permission.playerId());
         if (player != null)
            players.add(player);
      }
      return players;
   }

   @Override
   public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
      ListTag list = new ListTag();
      for (PendingNotification pending : notifications.values()) {
         list.add(pending.toNbt(registries));
      }

      tag.put(FIELD_NOTIFICATIONS, list);
      return tag;
   }

   private static NotificationService load(CompoundTag tag, HolderLookup.Provider registries) {
      NotificationService service = new NotificationService();
      for (Tag t : tag.getListOrEmpty(FIELD_NOTIFICATIONS)) {
         if (t instanceof CompoundTag pendingTag)
            PendingNotification.fromNbt(pendingTag, registries)
                  .ifPresent(pending -> service.notifications.put(pending.notification().key(), pending));
      }
      return service;
   }
}
