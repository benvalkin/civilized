package com.uncreated.civilized.core.settlement.gameevents;

import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import net.minecraft.server.level.ServerLevel;

public class GameEventOrchestrator {
   private final LoadedSettlement settlement;

   public GameEventOrchestrator(LoadedSettlement settlement) {
      this.settlement = settlement;
   }

    public void serverTick(ServerLevel level, long gameTime, long dayTime) {

    }
}
