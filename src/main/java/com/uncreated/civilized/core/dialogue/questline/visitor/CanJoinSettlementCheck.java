package com.uncreated.civilized.core.dialogue.questline.visitor;

import static com.uncreated.civilized.core.dialogue.DialogueLines.text;

import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.building.ClientBuildingStore;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.dialogue.ChoiceCondition;
import com.uncreated.civilized.core.dialogue.ChoiceState;
import com.uncreated.civilized.core.dialogue.context.DialogueContext;
import com.uncreated.civilized.core.recruitment.Impression;
import com.uncreated.civilized.core.recruitment.VisitorHospitality;
import com.uncreated.civilized.core.settlement.ClientSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.settlement.permission.ClientSettlementPermissionStore;
import com.uncreated.civilized.core.settlement.permission.SettlementPermissions;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.network.chat.MutableComponent;

/** The visitor must think highly enough of the settlement they're visiting. They can join without a job. */
public class CanJoinSettlementCheck implements ChoiceCondition {

   private static final String TOOLTIPS = "recruitment/tooltips";

   @Override
   public ChoiceState check(DialogueContext context) {
      VillagerInfo visitor = context.getVillager().getInfo();
      VisitorHospitality hospitality = context.getVisitorHospitality();
      if (hospitality == null)
         return ChoiceState.hidden();

      Optional<Settlement> visited = ClientSettlementsStore.INSTANCE.find(visitor.getVisitingSettlementId());
      if (visited.isEmpty())
         return ChoiceState.hidden();

      UUID settlementId = visited.get().getSettlementId();
      SettlementPermissions permissions = ClientSettlementPermissionStore.INSTANCE.getOrCreate(settlementId);
      if (!permissions.hasRecruitNewVillagersPermission(context.getPlayer().getUUID())) {
         return ChoiceState.disabled(
               text(TOOLTIPS, "no_permission", visited.get().displayNameTranslation())
                     .withColor(Colors.VALIDATION_ERROR));
      }

      Impression impression =
            Impression.compute(
                  visitor,
                  hospitality,
                  context.getVillager().getMood().currentMoodLevel(),
                  settlementId,
                  ClientBuildingStore.INSTANCE,
                  ClientVillagerStore.INSTANCE);
      MutableComponent tooltip = impression.breakdown();

      if (!impression.isWillingToJoin()) {
         tooltip.append("\n\n").append(impression.notWillingTooltip(visitor));
         return ChoiceState.disabled(tooltip);
      }

      tooltip.append("\n\n").append(impression.willingTooltip(visitor));

      if (BuildingUtil
            .findWorksiteFor(
                  visitor.getOccupation(),
                  settlementId,
                  ClientBuildingStore.INSTANCE,
                  ClientVillagerStore.INSTANCE)
            .isEmpty())
         tooltip.append("\n").append(text(TOOLTIPS, "no_job").withColor(Colors.VALIDATION_PARTIAL_SUCCESS));

      return ChoiceState.enabled(tooltip);
   }
}
