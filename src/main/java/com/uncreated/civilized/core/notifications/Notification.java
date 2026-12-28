package com.uncreated.civilized.core.notifications;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@Accessors(fluent = true)
@Getter
public class Notification {

   private static final String FIELD_TYPE = "type";
   private static final String FIELD_SETTLEMENT_ID = "settlement_id";
   private static final String FIELD_VILLAGER_ID = "villager_id";
   private static final String FIELD_CHANNEL = "channel";
   private static final String FIELD_RECEIVER = "receiver";
   private static final String FIELD_SEVERITY = "severity";
   private static final String FIELD_EXPIRE_AFTER_SECONDS = "expire_after_seconds";
   private static final String FIELD_HEADLINE = "headline";
   private static final String FIELD_DETAIL = "detail";
   private static final String FIELD_ICON = "icon";

   private final String type;
   private final UUID settlementId;
   private final @Nullable UUID villagerId;
   private final NotificationChannel channel;
   private final Receiver receiver;
   private final Severity severity;
   private final Duration expireAfter;
   private final Component headline;
   private final Component detail;
   private final ItemStack icon;

   @Builder
   private Notification(
         String type,
         UUID settlementId,
         @Nullable UUID villagerId,
         @Nullable NotificationChannel channel,
         Receiver receiver,
         Severity severity,
         Duration expireAfter,
         Component headline,
         Component detail,
         @Nullable ItemStack icon) {
      this.type = type;
      this.settlementId = settlementId;
      this.villagerId = villagerId;
      this.channel = channel == null ? NotificationChannel.MESSAGE_TOP_LEFT : channel;
      this.receiver = receiver;
      this.severity = severity;
      this.expireAfter = expireAfter;
      this.headline = headline;
      this.detail = detail;
      // copied, so that changes to the stack it was made from don't show up in the notification
      this.icon = icon == null ? ItemStack.EMPTY : icon.copy();
   }

   public String key() {
      String key = type + "_" + settlementId;
      if (villagerId != null)
         key += "_" + villagerId;
      return key;
   }

   public static Notification.NotificationBuilder missingTool(String type, VillagerInfo info, Item item) {
      ItemStack icon = new ItemStack(item);
      return missingTool(type, info, icon.getItemName(), icon);
   }

   public static Notification.NotificationBuilder missingTool(
         String type,
         VillagerInfo info,
         Component toolName,
         ItemStack icon) {

      if (info.getSettlementId() == null)
         throw new IllegalArgumentException("Villager's settlementId must not be null");

      Component headline = Component.translatable("notification.worker.missing_tool.generic", toolName);

      Component detail =
            Component.translatable(
                  "notification.worker.missing_tool.generic.detail",
                  info.getFirstName(),
                  info.getOccupation().translation(),
                  toolName);

      return workBlockedNotification(type, info, headline, detail, icon);
   }

   public static Notification.NotificationBuilder missingItem(
         String type,
         VillagerInfo info,
         Component itemName,
         ItemStack icon) {

      Component headline = Component.translatable("notification.worker.missing_item.generic", itemName);

      Component detail =
            Component.translatable(
                  "notification.worker.missing_item.generic.detail",
                  info.getFirstName(),
                  info.getOccupation().translation(),
                  itemName);

      return workBlockedNotification(type, info, headline, detail, icon);
   }

   public static Notification.NotificationBuilder missingIngredients(String type, VillagerInfo info, Item item) {

      if (info.getSettlementId() == null)
         throw new IllegalArgumentException("Villager's settlementId must not be null");

      ItemStack icon = new ItemStack(item);
      Component headline =
            Component.translatable("notification.worker.missing_ingredients.generic", icon.getItemName());

      Component detail =
            Component.translatable(
                  "notification.worker.missing_ingredients.generic.detail",
                  info.getFirstName(),
                  info.getOccupation().translation(),
                  icon.getItemName());

      return workBlockedNotification(type, info, headline, detail, icon);
   }

   public static Notification.NotificationBuilder workBlockedNotification(
         String type,
         VillagerInfo info,
         Component headline,
         Component detail,
         ItemStack icon) {

      if (info.getSettlementId() == null)
         throw new IllegalArgumentException("Villager's settlementId must not be null");

      return Notification.builder()
            .type(type)
            .settlementId(info.getSettlementId())
            .villagerId(info.getVillagerId())
            .channel(NotificationChannel.MESSAGE_TOP_LEFT)
            .receiver(Receiver.ADMINISTRATION)
            .severity(Severity.MINOR)
            .headline(headline)
            // a full Minecraft day, so a worker who stays blocked is only mentioned once a day
            .expireAfter(Duration.of(20, ChronoUnit.MINUTES))
            .detail(detail)
            .icon(icon);
   }

   public CompoundTag toNbt(HolderLookup.Provider registries) {
      RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);

      CompoundTag tag = new CompoundTag();
      tag.putString(FIELD_TYPE, type);
      tag.store(FIELD_SETTLEMENT_ID, UUIDUtil.CODEC, settlementId);
      if (villagerId != null)
         tag.store(FIELD_VILLAGER_ID, UUIDUtil.CODEC, villagerId);
      tag.putString(FIELD_CHANNEL, channel.name());
      tag.putString(FIELD_RECEIVER, receiver.name());
      tag.putString(FIELD_SEVERITY, severity.name());
      tag.putLong(FIELD_EXPIRE_AFTER_SECONDS, expireAfter.toSeconds());
      tag.put(FIELD_HEADLINE, ComponentSerialization.CODEC.encodeStart(ops, headline).getOrThrow());
      tag.put(FIELD_DETAIL, ComponentSerialization.CODEC.encodeStart(ops, detail).getOrThrow());
      if (!icon.isEmpty())
         tag.put(FIELD_ICON, ItemStack.CODEC.encodeStart(ops, icon).getOrThrow());
      return tag;
   }

   /** Empty if the notification can't be read, e.g. because a receiver or severity it used no longer exists. */
   public static Optional<Notification> fromNbt(CompoundTag tag, HolderLookup.Provider registries) {
      RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);

      try {
         return Optional.of(
               Notification.builder()
                     .type(tag.getStringOr(FIELD_TYPE, ""))
                     .settlementId(tag.read(FIELD_SETTLEMENT_ID, UUIDUtil.CODEC).orElseThrow())
                     .villagerId(
                           tag.contains(FIELD_VILLAGER_ID) ? tag.read(FIELD_VILLAGER_ID, UUIDUtil.CODEC).orElseThrow()
                                 : null)
                     // notifications saved before channels existed were all toasts
                     .channel(
                           NotificationChannel
                                 .valueOf(tag.getStringOr(FIELD_CHANNEL, NotificationChannel.TOAST.name())))
                     .receiver(Receiver.valueOf(tag.getStringOr(FIELD_RECEIVER, "")))
                     .severity(Severity.valueOf(tag.getStringOr(FIELD_SEVERITY, "")))
                     .expireAfter(Duration.ofSeconds(tag.getLongOr(FIELD_EXPIRE_AFTER_SECONDS, 0L)))
                     .headline(ComponentSerialization.CODEC.parse(ops, tag.get(FIELD_HEADLINE)).getOrThrow())
                     .detail(ComponentSerialization.CODEC.parse(ops, tag.get(FIELD_DETAIL)).getOrThrow())
                     .icon(
                           tag.contains(FIELD_ICON)
                                 ? ItemStack.CODEC.parse(ops, tag.get(FIELD_ICON)).result().orElse(ItemStack.EMPTY)
                                 : ItemStack.EMPTY)
                     .build());
      } catch (IllegalArgumentException | IllegalStateException ex) {
         return Optional.empty();
      }
   }
}
