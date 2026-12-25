package com.uncreated.civilized.core.building.entity.behaviour.church;

import com.mojang.serialization.Codec;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minecraft.util.StringRepresentable;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum ChurchEventType implements StringRepresentable {

   SERMON("sermon", 1000, 1000);

   public static final Codec<ChurchEventType> CODEC = StringRepresentable.fromEnum(ChurchEventType::values);

   private final String key;
   /** The longest the event waits for everyone to arrive before it begins without them. */
   private final int gatheringTicks;
   /** How long the event goes on for once it has begun. */
   private final int durationTicks;

   @Override
   public String getSerializedName() {
      return key;
   }
}
