package com.uncreated.civilized.core.dialogue.questline.visitor;

import static com.uncreated.civilized.core.dialogue.DialogueScript.script;
import static com.uncreated.civilized.core.dialogue.actions.server.ServerDialogueActions.*;
import static net.minecraft.network.chat.Component.translatable;

import com.uncreated.civilized.core.dialogue.DialogueLines;
import com.uncreated.civilized.core.dialogue.DialogueScript;
import com.uncreated.civilized.core.dialogue.context.DialogueContext;
import com.uncreated.civilized.core.recruitment.VisitorHospitality;
import com.uncreated.civilized.item.CurrencyItem;
import com.uncreated.civilized.ui.style.Colors;

import net.minecraft.network.chat.Component;

public final class BeggarDialogue {

   private static final Component PLUS_IMPRESSION =
         translatable("villager.dialogue.misc.tooltip.plus_impression", VisitorHospitality.GIFT_BONUS)
               .withColor(Colors.VALIDATION_SUCCESS);

   // @formatter:off
   public static final DialogueScript SCRIPT =
         script("dialogue/beggar").linesFileName("grunt")
               .node("opening").say("grunt")
//               .choice(WelcomeCheck::choiceText).when(new WelcomeCheck()).runOnServer(WELCOME).then("welcomed")
               .choice(BeggarDialogue::offerCoinsText).when(new GiveCoinsCheck(COINS_TO_GIVE)).tooltip(PLUS_IMPRESSION)
               .runOnServer(GIVE_COINS).then("given_coins")
               .choiceAction("join").when(new CanJoinSettlementCheck()).runOnServer(JOIN_SETTLEMENT).then("joined")
               .leave()
//               .node("welcomed").say("welcomed")
               .node("given_coins").say("given_coins").choicesFromOtherNode("opening")
               .node("joined").say("joined")
               .build();
   // @formatter:on

   private BeggarDialogue() {
   }

   private static Component offerCoinsText(DialogueContext context) {
      Component amount = CurrencyItem.amountTranslation(COINS_TO_GIVE);
      return DialogueLines.text("dialogue/beggar/choices", "offer_coins", amount)
            .withColor(Colors.MENU_TEXT_VILLAGER_DIALOGUE_ACTION);
   }
}
