package com.uncreated.civilized.core.building.entity.behaviour.church;

/** An event that is ready to start, along with where everyone will stand. */
public record NewChurchEvent(ActiveChurchEvent event, ChurchSeating seating) {

}
