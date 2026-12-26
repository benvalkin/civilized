package com.uncreated.civilized.core.settlement.loadouts;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;

import com.google.common.collect.ImmutableList;
import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.CivilizedSavedData;

public abstract class LoadoutsStore extends CivilizedSavedData {

   protected static final Logger LOGGER = LogUtils.getLogger();

   protected final LoadoutsDB loadouts = new LoadoutsDB();

   public Optional<Loadout> find(UUID loadoutId) {
      return loadouts.find(loadoutId);
   }

   public ImmutableList<Loadout> all() {
      return loadouts.all();
   }

   public Set<Loadout> findForSettlement(UUID settlementId) {
      return loadouts.getSettlementsToLoadoutsIndex().getValues(settlementId);
   }
}
