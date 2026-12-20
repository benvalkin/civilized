package com.uncreated.civilized.core.recruitment;

import com.uncreated.civilized.entity.data.mood.MoodLevel;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * A visitor's {@link Impression} components that are stored on the villager entity and must be synced to clients.
 */
public record StatefulImpressionValues(VisitorHospitality hospitality, MoodLevel moodLevel) {

   public static final StreamCodec<FriendlyByteBuf, StatefulImpressionValues> STREAM_CODEC =
         StreamCodec.composite(
               VisitorHospitality.STREAM_CODEC,
               StatefulImpressionValues::hospitality,
               NeoForgeStreamCodecs.enumCodec(MoodLevel.class),
               StatefulImpressionValues::moodLevel,
               StatefulImpressionValues::new);
}
