package com.uncreated.civilized.core.settlement.entity.behaviour;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.building.logistics.LogisticsManager;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.settlement.defense.SettlementDefenseHighCommand;
import com.uncreated.civilized.core.settlement.defense.patrol.PatrolRouteMap;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import com.uncreated.civilized.core.settlement.family.BirthOrganiser;
import com.uncreated.civilized.core.settlement.festival.FestivalOrganiser;
import com.uncreated.civilized.core.settlement.gameevents.GameEventOrchestrator;
import com.uncreated.civilized.core.settlement.tax.TaxCollector;
import com.uncreated.civilized.core.settlement.visitor.VisitorManager;
import lombok.Getter;
import net.minecraft.server.level.ServerLevel;

public class SettlementBehaviour {

   protected final Logger LOGGER = LogUtils.getLogger();

   @Getter
   private final GameEventOrchestrator gameEventOrchestrator;

   @Getter
   private final LogisticsManager logisticsManager;

   @Getter
   private final SettlementDefenseHighCommand defenseHighCommand;

   @Getter
   private final PatrolRouteMap patrolRoutes;

   @Getter
   private final TaxCollector taxCollector;

   @Getter
   private final FestivalOrganiser festivalOrganiser;

   @Getter
   private final BirthOrganiser birthOrganiser;

   @Getter
   private final VisitorManager visitorManager;

   @Getter
   private final LoadedSettlement entity;

   public Settlement getSettlement() {
      return entity.getSettlement();
   }

   public SettlementBehaviour(LoadedSettlement entity) {
      this.entity = entity;
      gameEventOrchestrator = new GameEventOrchestrator(entity);
      logisticsManager = new LogisticsManager();
      defenseHighCommand = new SettlementDefenseHighCommand(entity);
      patrolRoutes = new PatrolRouteMap(entity);
      taxCollector = new TaxCollector(entity);
      festivalOrganiser = new FestivalOrganiser(entity);
      birthOrganiser = new BirthOrganiser(entity);
      visitorManager = new VisitorManager(entity);
   }

   public void serverTick(ServerLevel level, long gameTime, long dayTime) {
      gameEventOrchestrator.serverTick(level, gameTime, dayTime);
      defenseHighCommand.serverTick(level, gameTime);
      taxCollector.serverTick(level, gameTime, dayTime);
      festivalOrganiser.serverTick(level, gameTime, dayTime);
      birthOrganiser.serverTick(level, gameTime, dayTime);
      visitorManager.serverTick(level, gameTime, dayTime);
   }
}
