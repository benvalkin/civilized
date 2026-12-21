package com.uncreated.civilized.core.dialogue.questline.visitor;

import static com.uncreated.civilized.core.dialogue.DialogueScript.script;
import static com.uncreated.civilized.core.dialogue.actions.server.ServerDialogueActions.JOIN_SETTLEMENT;
import static com.uncreated.civilized.core.dialogue.actions.server.ServerDialogueActions.WELCOME;

import com.uncreated.civilized.core.dialogue.DialogueScript;

/** The dialogue of visitors that only ask to join, which picks its lines from the role's folder of numbered sets */
public final class VisitorDialogue {

   public static final DialogueScript TRAVELLER = create("dialogue/traveller");
   public static final DialogueScript VETERAN = create("dialogue/veteran");
   public static final DialogueScript JOURNEYMAN = create("dialogue/journeyman");
   public static final DialogueScript SUITOR = create("dialogue/suitor");
   public static final DialogueScript PROSPECTOR = create("dialogue/prospector");
   public static final DialogueScript HUNTER = create("dialogue/hunter");
   public static final DialogueScript WEALTHY_TRAVELLER = create("dialogue/wealthy_traveller");
   public static final DialogueScript ENVOY = create("dialogue/envoy");

   private VisitorDialogue() {
   }

   // @formatter:off
   private static DialogueScript create(String linesFolder) {
      return script(linesFolder).linesFileName("grunt")
            .node("opening").say("grunt")
            .choice(WelcomeCheck::choiceText).when(new WelcomeCheck()).runOnServer(WELCOME).then("welcomed")
            .choiceAction("join").when(new CanJoinSettlementCheck()).runOnServer(JOIN_SETTLEMENT).then("joined")
            .leave()
            .node("welcomed").say("welcomed")
            .node("joined").say("joined")
            .build();
   }
   // @formatter:on
}
