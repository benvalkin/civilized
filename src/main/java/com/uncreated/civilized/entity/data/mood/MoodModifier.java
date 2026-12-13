package com.uncreated.civilized.entity.data.mood;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;

@Getter
@Accessors(fluent = true)
public abstract class MoodModifier {

   /**
    * A unique identifier for this type of mood modifier. Activating it will replace or override any existing modifier
    * with the same key.
    */
   protected final String key;

   public MoodModifier(String key) {
      this.key = key;
   }

   public Component defaultTranslation() {
      return Component.translatable("villager.mood.modifier." + key);
   }
}
