package com.uncreated.civilized.entity.data.mood;

import java.util.List;
import java.util.Optional;

import com.uncreated.civilized.ui.style.Colors;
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
                     ComponentSerialization.STREAM_CODEC,
                     ActiveMoodModifier::headline,
                     ComponentSerialization.STREAM_CODEC,
                     ActiveMoodModifier::description,
                     ByteBufCodecs.INT,
                     ActiveMoodModifier::valueColor,
                     ActiveMoodModifier::new)
               .apply(ByteBufCodecs.list());

   protected final String key;
   protected final int value;
   protected final Component headline;
   protected final Component description;
   protected final int valueColor;

   public ActiveMoodModifier(String key, int value, Component headline, Component description, int valueColor) {
      this.key = key;
      this.value = value;
      this.headline = headline;
      this.description = description;
      this.valueColor = valueColor;
   }

   public static Optional<ActiveMoodModifier> of(String key, int value, Component headline, Component description) {
      return Optional.of(new ActiveMoodModifier(key, value, headline, description, -1));
   }

   public static Optional<ActiveMoodModifier> of(
         String key,
         int value,
         Component headline,
         Component description,
         int valueColor) {
      return Optional.of(new ActiveMoodModifier(key, value, headline, description, valueColor));
   }

   public static Optional<ActiveMoodModifier> none() {
      return Optional.empty();
   }

   public int getValueColor() {

      if (valueColor != -1)
         return valueColor;

      if (value > 0) {
         return Colors.VALIDATION_SUCCESS;
      } else if (value == 0) {
         return Colors.TEXT_LIGHT_MUTED;
      } else {
         return Colors.VALIDATION_ERROR;
      }
   }
}
