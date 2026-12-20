package com.uncreated.civilized.ui.menu.building.inn;

import java.util.Map;
import java.util.UUID;

import com.uncreated.civilized.core.recruitment.StatefulImpressionValues;

public interface IVisitorImpressionStatesListener {

   void receiveVisitorImpressionStates(int requestId, Map<UUID, StatefulImpressionValues> results);
}
