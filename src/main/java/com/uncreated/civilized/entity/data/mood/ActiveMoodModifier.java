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
         StreamCodec
               .composite(
                     ByteBufCodecs.STRING_UTF8,
                     ActiveMoodModifier::key,
                     ByteBufCodecs.INT,
                     ActiveMoodModifier::value,
                     ByteBufCodecs.BOOL,
                     ActiveMoodModifier::intrinsic,
                     ComponentSerialization.STREAM_CODEC,
                     ActiveMoodModifier::headline,
                     ComponentSerialization.STREAM_CODEC,
                     ActiveMoodModifier::description,
                     ActiveMoodModifier::new)
               .apply(ByteBufCodecs.list());

   protected final String key;
   protected final int value;
   protected final boolean intrinsic;
   protected final Component headline;
   protected final Component description;

   public ActiveMoodModifier(String key, int value, boolean intrinsic, Component headline, Component description) {
      this.key = key;
      this.value = value;
      this.intrinsic = intrinsic;
      this.headline = headline;
      this.description = description;
   }

   public static Optional<ActiveMoodModifier> of(String key, int value, Component headline, Component description) {
      return Optional.of(new ActiveMoodModifier(key, value, false, headline, description));
   }

   public static Optional<ActiveMoodModifier> of(
         String key,
         int value,
         boolean intrinsic,
         Component headline,
         Component description) {
      return Optional.of(new ActiveMoodModifier(key, value, intrinsic, headline, description));
   }

   public static Optional<ActiveMoodModifier> none() {
      return Optional.empty();
   }
}
