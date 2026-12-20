package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.recruitment.StatefulImpressionValues;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.VisitorBehaviour;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Asks for the stateful impression components (namely hospitality and mood levels) of every visitor staying in a
 * building, e.g. an inn's guests.
 */
public record RequestVisitorImpressionStates(int requestId, UUID buildingId) implements CustomPacketPayload {

   public static final Type<RequestVisitorImpressionStates> TYPE =
         new Type<>(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "request_visitor_impression_states"));

   public static final StreamCodec<FriendlyByteBuf, RequestVisitorImpressionStates> STREAM_CODEC =
         StreamCodec.composite(
               ByteBufCodecs.VAR_INT,
               RequestVisitorImpressionStates::requestId,
               UUIDUtil.STREAM_CODEC,
               RequestVisitorImpressionStates::buildingId,
               RequestVisitorImpressionStates::new);

   private static int lastRequestId = 0;

   public static int nextRequestId() {
      return ++lastRequestId;
   }

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void serverReceiveRequest(RequestVisitorImpressionStates packet, IPayloadContext context) {
      Map<UUID, StatefulImpressionValues> results = new HashMap<>();
      Optional<Building> building = ServerBuildingsStore.INSTANCE.find(packet.buildingId());
      if (building.isEmpty()) {
         context.reply(new VisitorImpressionStatesResponse(packet.requestId(), results));
         return;
      }

      for (VillagerInfo visitor : ServerVillagerStore.INSTANCE.getVisitors(building.get())) {
         // stateful impression values live on the entity, so unloaded visitors are left out
         Optional<CivilizedVillager> villager = LoadedVillagers.find(visitor.getVillagerId());
         Optional<VisitorBehaviour> behaviour = villager.flatMap(VisitorBehaviour::tryGet);
         if (behaviour.isEmpty())
            continue;

         StatefulImpressionValues values =
               new StatefulImpressionValues(
                     behaviour.get().getHospitality(),
                     villager.get().getMood().currentMoodLevel());
         results.put(visitor.getVillagerId(), values);
      }

      context.reply(new VisitorImpressionStatesResponse(packet.requestId(), results));
   }
}
