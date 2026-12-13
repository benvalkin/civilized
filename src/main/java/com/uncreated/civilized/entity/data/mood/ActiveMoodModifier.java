package com.uncreated.civilized.entity.data.mood;

import java.util.Optional;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;

@Getter
@Accessors(fluent = true)
public class ActiveMoodModifier {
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
