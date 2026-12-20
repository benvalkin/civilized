package com.uncreated.civilized.core.dialogue.actions.server;

import java.util.List;
import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.VisitorBehaviour;
import com.uncreated.civilized.item.CurrencyItem;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class GiveCoinsAction implements IServerDialogueAction {

   private final int amount;

   public GiveCoinsAction(int amount) {
      this.amount = amount;
   }

   @Override
   public boolean run(ServerPlayer player, CivilizedVillager villager) {
      if (CurrencyItem.countCurrency(player.getInventory()) < amount)
         return false;

      Optional<VisitorBehaviour> visitor = VisitorBehaviour.tryGet(villager);
      if (visitor.isPresent() && !visitor.get().receiveGift())
         return false;

      CurrencyItem.debit(List.of(player.getInventory()), amount);
      villager.level()
            .playSound(
                  null,
                  villager.getX(),
                  villager.getY(),
                  villager.getZ(),
                  SoundEvents.ITEM_PICKUP,
                  SoundSource.NEUTRAL,
                  1,
                  1);
      return true;
   }
}
