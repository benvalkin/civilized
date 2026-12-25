package com.uncreated.civilized.entity.data.mood;

import net.minecraft.network.chat.Component;

public record CreateMemoryParams(int moodValue, float daysToExpire, Component headline,
                                 Component description) {
}
