package com.uncreated.civilized.commands;

import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.uncreated.civilized.core.notifications.NotificationChannel;
import com.uncreated.civilized.core.notifications.Severity;
import com.uncreated.civilized.networking.packets.ShowNotification;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Dev command to send a notification to the caller. {@code /testnotification <channel> <severity> [text]}
 */
public class TestNotification {

   private static final String TEXT_ARGUMENT = "text";
   private static final String DEFAULT_TEXT = "Hilda the Traveller has arrived in Blizzhollow";

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      LiteralArgumentBuilder<CommandSourceStack> command =
            Commands.literal("testnotification").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));

      for (NotificationChannel channel : NotificationChannel.values()) {
         LiteralArgumentBuilder<CommandSourceStack> channelArgument = Commands.literal(argumentName(channel));
         for (Severity severity : Severity.values())
            channelArgument.then(createSeverityArgument(channel, severity));
         command.then(channelArgument);
      }

      dispatcher.register(command);
   }

   private static LiteralArgumentBuilder<CommandSourceStack> createSeverityArgument(
         NotificationChannel channel,
         Severity severity) {
      return Commands.literal(argumentName(severity))
            .executes(context -> show(context.getSource(), channel, severity, DEFAULT_TEXT))
            .then(
                  Commands.argument(TEXT_ARGUMENT, StringArgumentType.greedyString())
                        .executes(
                              context -> show(
                                    context.getSource(),
                                    channel,
                                    severity,
                                    StringArgumentType.getString(context, TEXT_ARGUMENT))));
   }

   private static String argumentName(Enum<?> value) {
      return value.name().toLowerCase(Locale.ROOT);
   }

   private static int show(CommandSourceStack source, NotificationChannel channel, Severity severity, String text)
         throws CommandSyntaxException {
      // skips the NotificationService, which wouldn't show the same notification twice
      PacketDistributor.sendToPlayer(
            source.getPlayerOrException(),
            new ShowNotification(
                  channel,
                  Component.literal("Test notification"),
                  Component.literal(text),
                  severity,
                  new ItemStack(Items.BELL)));
      return 1;
   }
}
