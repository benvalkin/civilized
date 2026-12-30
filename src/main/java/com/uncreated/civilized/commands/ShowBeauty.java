package com.uncreated.civilized.commands;

import java.util.List;
import java.util.Optional;

import com.mojang.brigadier.CommandDispatcher;
import com.uncreated.civilized.core.beauty.BeautyCluster;
import com.uncreated.civilized.core.beauty.BeautyLevel;
import com.uncreated.civilized.core.beauty.BeautyMap;
import com.uncreated.civilized.core.beauty.Contribution;
import com.uncreated.civilized.core.beauty.RoomBeauty;
import com.uncreated.civilized.core.beauty.ServerBeauty;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;

/** Displays how beautiful the surroundings are, and which blocks contribute the most (prints them to chat). */
public class ShowBeauty {

   private static final int MAX_BLOCKS_SHOWN = 10;

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
            Commands.literal("showbeauty")
                  .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                  .executes(context -> showBeauty(context.getSource())));
   }

   private static int showBeauty(CommandSourceStack source) {
      ServerLevel level = source.getLevel();
      BlockPos pos = BlockPos.containing(source.getPosition());

      BeautyMap beautyMap = ServerBeauty.get(level);
      float villagerBeauty = beautyMap.getBeautyAt(pos, level);

      // the blocks are counted again, so that changes to the surroundings show up immediately
      Optional<RoomBeauty> room = beautyMap.findRoomBeautyAt(pos, level);
      BeautyCluster cluster = room.isPresent() ? room.get() : new BeautyCluster(pos, level.getGameTime());
      List<Contribution> contributions = cluster.computeContributions(level);
      float beauty = 0;
      for (Contribution contribution : contributions)
         beauty += contribution.total();

      Component beautyHere = describeBeauty(room.isPresent() ? "Beauty of this room" : "Beauty here", beauty);
      source.sendSuccess(() -> beautyHere, false);
      source.sendSuccess(
            () -> describeBeauty("Surrounding beauty experienced by villagers", villagerBeauty)
                  .withStyle(ChatFormatting.GRAY),
            false);

      int shown = Math.min(MAX_BLOCKS_SHOWN, contributions.size());
      for (Contribution contribution : contributions.subList(0, shown))
         source.sendSuccess(() -> describeContribution(contribution), false);

      if (contributions.size() > shown) {
         int hidden = contributions.size() - shown;
         source.sendSuccess(() -> Component.literal(" and " + hidden + " more").withStyle(ChatFormatting.GRAY), false);
      }

      return Math.round(beauty);
   }

   private static MutableComponent describeBeauty(String label, float beauty) {
      BeautyLevel beautyLevel = BeautyLevel.fromBeautyValue(beauty);
      return Component.literal(label + ": ")
            .append(Component.literal(String.format("%.1f - ", beauty)).withColor(Colors.VALIDATION_PARTIAL_SUCCESS))
            .append(beautyLevel.translation().withColor(Colors.VALIDATION_PARTIAL_SUCCESS))
            .append(String.format(" (%+d mood)", beautyLevel.moodValue()));
   }

   private static Component describeContribution(Contribution contribution) {
      return Component.literal(String.format(" %+.1f ", contribution.total()))
            .withStyle(contribution.total() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED)
            .append(contribution.block().getName())
            .append(
                  String.format(
                        contribution.isCapped() ? " (%d x %.1f, capped)" : " (%d x %.1f)",
                        contribution.count(),
                        contribution.beautyValue().value()));
   }
}
