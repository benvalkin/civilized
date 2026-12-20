package com.uncreated.civilized.core.dialogue.questline.visitor;

import static com.uncreated.civilized.core.dialogue.DialogueLines.text;

import com.uncreated.civilized.core.dialogue.ChoiceCondition;
import com.uncreated.civilized.core.dialogue.ChoiceState;
import com.uncreated.civilized.core.dialogue.context.DialogueContext;
import com.uncreated.civilized.core.recruitment.VisitorHospitality;
import com.uncreated.civilized.item.CurrencyItem;

public class GiveCoinsCheck implements ChoiceCondition {

   private final int amount;

   public GiveCoinsCheck(int amount) {
      this.amount = amount;
   }

   @Override
   public ChoiceState check(DialogueContext context) {
      // only visitors are limited to one gift
      VisitorHospitality hospitality = context.getVisitorHospitality();
      if (hospitality != null && hospitality.isReceivedGift())
         return ChoiceState.disabled(text("recruitment/tooltips", "already_given_coins"));

      if (CurrencyItem.countCurrency(context.getPlayer().getInventory()) < amount)
         return ChoiceState.disabled(
               text("recruitment/tooltips", "not_enough_coins", CurrencyItem.amountTranslation(amount)));

      return ChoiceState.enabled();
   }
}
