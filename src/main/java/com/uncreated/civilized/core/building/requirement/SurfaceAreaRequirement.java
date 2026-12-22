package com.uncreated.civilized.core.building.requirement;

import java.math.RoundingMode;
import java.text.DecimalFormat;

import com.uncreated.civilized.core.building.BuildingType;
import com.uncreated.civilized.core.building.bounds.BuildingBounds;
import com.uncreated.civilized.ui.style.Colors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.AABB;

public class SurfaceAreaRequirement implements IBuildingRequirement {

   private final int minArea;
   private final int maxArea;

   public SurfaceAreaRequirement(int minArea, int maxArea) {
      this.minArea = minArea;
      this.maxArea = maxArea;
   }

   @Override
   public RequirementKind kind() {
      return RequirementKind.STRUCTURAL;
   }

   @Override
   public IBuildingRequirementResult evaluate(RequirementContext context) {
      return getResult(context.bounds());
   }

   public Result getResult(BuildingBounds bounds) {
      return getResult(bounds.getEncapsulatingAABB());
   }

   public Result getResult(AABB bounds) {
      double area = bounds.getXsize() * bounds.getZsize();
      return new Result(area, minArea, maxArea);
   }

   public class Result implements IBuildingRequirementResult {
      private final double actualArea;
      private final int minArea;
      private final int maxArea;

      private Result(double actualArea, int minArea, int maxArea) {
         this.actualArea = actualArea;
         this.minArea = minArea;
         this.maxArea = maxArea;
      }

      @Override
      public boolean isSatisfied() {
         return actualArea >= minArea && actualArea <= maxArea;
      }

      public boolean tooSmall() {
         return actualArea < minArea;
      }

      public boolean tooLarge() {
         return actualArea > maxArea;
      }

      @Override
      public Component getDescription() {
         double minAreaSqr = Math.sqrt(minArea);
         double maxAreaSqr = Math.sqrt(maxArea);
         return Component
               .translatable(
                     "menu.building.management.requirements.surface_area.description",
                     "%.1s²".formatted(decimalFormatter.format(minAreaSqr)),
                     "%.1s²".formatted(decimalFormatter.format(maxAreaSqr)),
                     SurfaceAreaRequirement.this.minArea)
               .withColor(Colors.MENU_TEXT_DARK);
      }

      @Override
      public Component getTooltipDescription() {
         double minAreaSqr = Math.sqrt(minArea);
         double maxAreaSqr = Math.sqrt(maxArea);
         double actualAreaSqr = Math.sqrt(actualArea);
         return Component.translatable(
               "menu.building.management.requirements.surface_area.tooltip",
               "%1$sx%1$s".formatted(decimalFormatter.format(minAreaSqr)),
               "%1$sx%1$s".formatted(decimalFormatter.format(maxAreaSqr)),
               "%1$sx%1$s".formatted(decimalFormatter.format(actualAreaSqr)),
               SurfaceAreaRequirement.this.minArea);
      }

      public MutableComponent getTooSmallMessage(BuildingType buildingType) {
         double minAreaSqr = Math.sqrt(minArea);
         return Component.translatable(
               "menu.building.management.requirements.surface_area.early_validation_message.too_small",
               buildingType.translation(),
               Component.literal("%1$sx%1$s".formatted(decimalFormatter.format(minAreaSqr)))
                     .withColor(Colors.VALIDATION_PARTIAL_SUCCESS),
               SurfaceAreaRequirement.this.minArea);
      }

      public MutableComponent getTooLargeMessage(BuildingType buildingType) {
         double maxAreaSqr = Math.sqrt(maxArea);
         return Component.translatable(
               "menu.building.management.requirements.surface_area.early_validation_message.too_large",
               buildingType.translation(),
               Component.literal("%1$sx%1$s".formatted(decimalFormatter.format(maxAreaSqr)))
                     .withColor(Colors.VALIDATION_PARTIAL_SUCCESS),
               SurfaceAreaRequirement.this.minArea);
      }

      @Override
      public boolean hideIfSatisfied() {
         return true;
      }

      private static final DecimalFormat decimalFormatter = new DecimalFormat("#.#");
      static {
         decimalFormatter.setRoundingMode(RoundingMode.HALF_UP); // Standard rounding (e.g., 2.35 -> 2.4)
      }
   }
}
