package com.uncreated.civilized.entity.data.mood;

import java.util.List;
import java.util.Optional;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

@Getter
@EqualsAndHashCode
@Accessors(fluent = true)
public class ActiveMoodModifier {

   public static final StreamCodec<RegistryFriendlyByteBuf, List<ActiveMoodModifier>> LIST_STREAM_CODEC =
         StreamCodec.composite(
               ByteBufCodecs.STRING_UTF8,
               ActiveMoodModifier::key,
               ByteBufCodecs.INT,
               ActiveMoodModifier::value,
               ComponentSerialization.STREAM_CODEC,
               ActiveMoodModifier::translation,
               ActiveMoodModifier::new).apply(ByteBufCodecs.list());

   protected final String key;
   protected final int value;
   protected final Component translation;

   public ActiveMoodModifier(String key, int value, Component translation) {
      this.key = key;
      this.value = value;
      this.translation = translation;
   }

   public static Optional<ActiveMoodModifier> of(String key, int value, Component translation) {
      return Optional.of(new ActiveMoodModifier(key, value, translation));
   }

   public static Optional<ActiveMoodModifier> none() {
      return Optional.empty();
   }
}
