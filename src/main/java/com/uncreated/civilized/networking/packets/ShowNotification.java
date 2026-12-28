package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import com.uncreated.civilized.core.notifications.Notification;
import com.uncreated.civilized.core.notifications.NotificationChannel;
import com.uncreated.civilized.core.notifications.Severity;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** Shows a notification to a player. The channel decides where it appears on their screen. */
public record ShowNotification(NotificationChannel channel, Component headline, Component detail, Severity severity,
      ItemStack icon) implements CustomPacketPayload {

   public static final Type<ShowNotification> TYPE =
         new Type<>(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "show_notification"));

   public static final StreamCodec<RegistryFriendlyByteBuf, ShowNotification> STREAM_CODEC =
         StreamCodec.composite(
               NeoForgeStreamCodecs.enumCodec(NotificationChannel.class),
               ShowNotification::channel,
               ComponentSerialization.TRUSTED_STREAM_CODEC,
               ShowNotification::headline,
               ComponentSerialization.TRUSTED_STREAM_CODEC,
               ShowNotification::detail,
               NeoForgeStreamCodecs.enumCodec(Severity.class),
               ShowNotification::severity,
               // optional icon - not every notification needs an icon
               ItemStack.OPTIONAL_STREAM_CODEC,
               ShowNotification::icon,
               ShowNotification::new);

   public static ShowNotification of(Notification notification) {
      return new ShowNotification(
            notification.channel(),
            notification.headline(),
            notification.detail(),
            notification.severity(),
            notification.icon());
   }

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
