package com.uncreated.civilized.core.building.requirement;

import com.uncreated.civilized.core.building.bounds.BuildingBounds;
import com.uncreated.civilized.core.building.bounds.detection.BoundsDetector;
import com.uncreated.civilized.core.building.bounds.detection.Room;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** Requires the building's main room to be enclosed, by the same rules that building placement uses. */
public class EnclosedRoomRequirement implements IBuildingRequirement {

   @Override
   public RequirementKind kind() {
      return RequirementKind.STRUCTURAL;
   }

   @Override
   public IBuildingRequirementResult evaluate(RequirementContext context) {
      return getResult(context.level(), context.bounds());
   }

   public Result getResult(Level level, BuildingBounds bounds) {
      return new Result(new BoundsDetector().detect(bounds.getCenter(), level).mainRoom());
   }

   public static class Result implements IBuildingRequirementResult {
      private final Room mainRoom;

      private Result(Room mainRoom) {
         this.mainRoom = mainRoom;
      }

      @Override
      public boolean isSatisfied() {
         // the room has no blocks if there was nowhere free to start detecting it from
         return mainRoom.enclosed() && !mainRoom.tooLarge() && !mainRoom.passableBlocks().isEmpty();
      }

      @Override
      public Component getDescription() {
         return Component.translatable("menu.building.management.requirements.enclosed_walls.description")
               .withColor(Colors.MENU_TEXT_DARK);
      }

      @Override
      public Component getTooltipDescription() {
         if (mainRoom.leak() != null)
            return Component.translatable(
                  "menu.building.management.requirements.enclosed_walls.tooltip.gap",
                  mainRoom.leak().toShortString());

         return Component.translatable("menu.building.management.requirements.enclosed_walls.tooltip");
      }

      @Override
      public boolean hideIfSatisfied() {
         return true;
      }
   }
}
