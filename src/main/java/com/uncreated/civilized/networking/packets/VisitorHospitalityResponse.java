package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.uncreated.civilized.core.recruitment.VisitorHospitality;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Answers {@link RequestVisitorHospitality}, keyed by villager id. */
public record VisitorHospitalityResponse(int requestId, Map<UUID, VisitorHospitality> results)
      implements CustomPacketPayload {

   public static final Type<VisitorHospitalityResponse> TYPE =
         new Type<>(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "list_visitor_hospitality"));

   public static final StreamCodec<FriendlyByteBuf, VisitorHospitalityResponse> STREAM_CODEC =
         StreamCodec.composite(
               ByteBufCodecs.VAR_INT,
               VisitorHospitalityResponse::requestId,
               ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, VisitorHospitality.STREAM_CODEC),
               VisitorHospitalityResponse::results,
               VisitorHospitalityResponse::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
