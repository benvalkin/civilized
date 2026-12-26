package com.uncreated.civilized.core.dialogue.actions.server;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.uncreated.civilized.networking.packets.RunDialogueAction;

import net.minecraft.resources.Identifier;

public final class ServerDialogueActions {

   private static final Map<Identifier, IServerDialogueAction> ACTIONS = new HashMap<>();

   public static final int MINIMUM_FOOD_TO_GIVE = 4;
   public static final int MINIMUM_MEAL_TO_GIVE = 6;
   public static final int COINS_TO_GIVE = 5;

   public static final Identifier GIVE_FOOD = register("give_food", new GiveFoodAction(MINIMUM_FOOD_TO_GIVE));
   public static final Identifier GIVE_MEAL = register("give_meal", new GiveFoodAction(MINIMUM_MEAL_TO_GIVE));
   public static final Identifier GIVE_COINS = register("give_coins", new GiveCoinsAction(COINS_TO_GIVE));
   public static final Identifier WELCOME = register("welcome", new WelcomeAction());
   public static final Identifier JOIN_SETTLEMENT = register("join_settlement", new JoinSettlementAction());

   private ServerDialogueActions() {
   }

   private static Identifier register(String name, IServerDialogueAction action) {
      Identifier id = Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, name);
      ACTIONS.put(id, action);
      return id;
   }

   public static @Nullable IServerDialogueAction get(Identifier id) {
      return ACTIONS.get(id);
   }

   public static void runOnServer(Identifier actionId) {
      ClientPacketDistributor.sendToServer(new RunDialogueAction(actionId));
   }
}
