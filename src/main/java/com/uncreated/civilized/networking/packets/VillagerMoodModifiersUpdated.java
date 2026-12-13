package com.uncreated.civilized.networking.packets;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.List;

import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record VillagerMoodModifiersUpdated(int villagerEntityId,
      List<ActiveMoodModifier> modifiers) implements CustomPacketPayload {

   public static final Type<VillagerMoodModifiersUpdated> TYPE =
         new Type<>(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "villager_mood_modifiers_updated"));

   public static final StreamCodec<RegistryFriendlyByteBuf, VillagerMoodModifiersUpdated> STREAM_CODEC =
         StreamCodec.composite(
               ByteBufCodecs.VAR_INT,
               VillagerMoodModifiersUpdated::villagerEntityId,
               ActiveMoodModifier.LIST_STREAM_CODEC,
               VillagerMoodModifiersUpdated::modifiers,
               VillagerMoodModifiersUpdated::new);

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
