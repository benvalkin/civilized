package com.uncreated.civilized.core.building.requirement.registry;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import com.uncreated.civilized.core.building.BuildingType;
import com.uncreated.civilized.core.building.requirement.IBuildingRequirement;
import com.uncreated.civilized.core.building.requirement.IBuildingRequirementResult;
import com.uncreated.civilized.core.building.requirement.RequirementContext;
import com.uncreated.civilized.core.building.requirement.RequirementKind;
import lombok.Builder;
import lombok.Getter;

@Builder(builderMethodName = "forBuilding", buildMethodName = "create")
public class BuildingRequirementList implements Iterable<IBuildingRequirement> {
   private final List<IBuildingRequirement> requirements;
   @Getter
   private final BuildingType buildingType;
   @Getter
   private final int upgradeLevel;
   @Getter
   @Builder.Default
   @Nullable
   private final Supplier<List<Component>> perksTooltipLines = null;

   public static BuildingRequirementListBuilder forBuilding(
         BuildingType buildingType,
         int upgradeLevel,
         @Nullable Supplier<List<Component>> perksTooltip) {
      return new BuildingRequirementListBuilder().buildingType(buildingType)
            .upgradeLevel(upgradeLevel)
            .perksTooltipLines(perksTooltip);
   }

   public static BuildingRequirementListBuilder forBuilding(BuildingType buildingType, int upgradeLevel) {
      return forBuilding(buildingType, upgradeLevel, null);
   }

   public static class BuildingRequirementListBuilder {
      private final List<IBuildingRequirement> requirements = new ArrayList<>();

      public BuildingRequirementListBuilder add(IBuildingRequirement requirement) {
         requirements.add(requirement);
         return this;
      }
   }

   /** Checks every requirement. */
   public List<IBuildingRequirementResult> evaluate(RequirementContext context) {
      return evaluate(context, EnumSet.allOf(RequirementKind.class));
   }

   /** Checks only requirements of the specified kinds. */
   public List<IBuildingRequirementResult> evaluate(RequirementContext context, Set<RequirementKind> kinds) {
      return requirements.stream()
            .filter(requirement -> kinds.contains(requirement.kind()))
            .map(requirement -> requirement.evaluate(context))
            .toList();
   }

   @Override
   public @NotNull Iterator<IBuildingRequirement> iterator() {
      return requirements.iterator();
   }

   @Override
   public void forEach(Consumer<? super IBuildingRequirement> action) {
      requirements.forEach(action);
   }
}
