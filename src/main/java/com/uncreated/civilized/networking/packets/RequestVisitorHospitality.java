package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.recruitment.VisitorHospitality;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.VisitorBehaviour;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks for the hospitality of every visitor staying in a building, e.g. an inn's guests. */
public record RequestVisitorHospitality(int requestId, UUID buildingId) implements CustomPacketPayload {

   public static final Type<RequestVisitorHospitality> TYPE =
         new Type<>(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "request_visitor_hospitality"));

   public static final StreamCodec<FriendlyByteBuf, RequestVisitorHospitality> STREAM_CODEC =
         StreamCodec.composite(
               ByteBufCodecs.VAR_INT,
               RequestVisitorHospitality::requestId,
               UUIDUtil.STREAM_CODEC,
               RequestVisitorHospitality::buildingId,
               RequestVisitorHospitality::new);

   private static int lastRequestId = 0;

   public static int nextRequestId() {
      return ++lastRequestId;
   }

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveRequest(RequestVisitorHospitality packet, IPayloadContext context) {
      Map<UUID, VisitorHospitality> results = new HashMap<>();
      Optional<Building> building = ServerBuildingsStore.INSTANCE.find(packet.buildingId());
      if (building.isEmpty()) {
         context.reply(new VisitorHospitalityResponse(packet.requestId(), results));
         return;
      }

      for (VillagerInfo visitor : ServerVillagerStore.INSTANCE.getVisitors(building.get())) {
         // hospitality lives on the entity, so unloaded visitors are left out
         Optional<VisitorBehaviour> behaviour =
                 LoadedVillagers.find(visitor.getVillagerId()).flatMap(VisitorBehaviour::tryGet);

         if (behaviour.isPresent())
            results.put(visitor.getVillagerId(), behaviour.get().getHospitality());
      }

      context.reply(new VisitorHospitalityResponse(packet.requestId(), results));
   }
}
