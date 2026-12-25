package com.uncreated.civilized.core.building.entity.behaviour.church;

import java.util.Optional;

import net.minecraft.server.level.ServerLevel;

/** Decides when a type of church event should be held, and who gets invited to it. */
public interface ChurchEventOrchestrator {

   /**
    * Called regularly while the church has no active event.
    *
    * @return the event that the church must start right now, or empty if it isn't time for one, or the event cannot be
    *         held.
    */
   Optional<NewChurchEvent> tryStart(ServerLevel level, long gameTime, long dayTime);
}
