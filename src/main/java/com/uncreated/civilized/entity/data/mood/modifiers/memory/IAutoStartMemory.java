package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;

public interface IAutoStartMemory {
   Optional<ActiveMemoryMoodModifier> tryStart(CivilizedVillager villager, long dayTime);
}
