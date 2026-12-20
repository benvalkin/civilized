package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.uncreated.civilized.core.recruitment.StatefulImpressionValues;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Answers {@link RequestVisitorImpressionStates}, keyed by villager id.
 */
public record VisitorImpressionStatesResponse(int requestId, Map<UUID, StatefulImpressionValues> results)
      implements CustomPacketPayload {

   public static final Type<VisitorImpressionStatesResponse> TYPE =
         new Type<>(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "visitor_impression_states_response"));

   public static final StreamCodec<FriendlyByteBuf, VisitorImpressionStatesResponse> STREAM_CODEC =
         StreamCodec.composite(
               ByteBufCodecs.VAR_INT,
               VisitorImpressionStatesResponse::requestId,
               ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, StatefulImpressionValues.STREAM_CODEC),
               VisitorImpressionStatesResponse::results,
               VisitorImpressionStatesResponse::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
