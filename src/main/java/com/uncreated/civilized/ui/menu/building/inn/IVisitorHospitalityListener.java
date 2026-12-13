package com.uncreated.civilized.ui.menu.building.inn;

import java.util.Map;
import java.util.UUID;

import com.uncreated.civilized.core.recruitment.VisitorHospitality;

public interface IVisitorHospitalityListener {

   void receiveVisitorHospitality(int requestId, Map<UUID, VisitorHospitality> results);
}
