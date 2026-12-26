package com.uncreated.civilized.core.building.entity.behaviour.church;

import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.uncreated.civilized.core.building.entity.behaviour.church.counselling.ActiveCounselling;
import com.uncreated.civilized.core.building.entity.behaviour.church.sermon.ActiveSermon;
import com.uncreated.civilized.core.building.entity.behaviour.church.wedding.ActiveWedding;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minecraft.util.StringRepresentable;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum ChurchEventType implements StringRepresentable {

   SERMON("sermon", 1000, 1000, ActiveSermon::new),
   WEDDING("wedding", 90 * 20, 45 * 20, ActiveWedding::new),
   COUNSELLING("counselling", 60 * 20, 30 * 20, ActiveCounselling::new);

   public static final Codec<ChurchEventType> CODEC = StringRepresentable.fromEnum(ChurchEventType::values);

   private final String key;
   /** The longest the event waits for everyone to arrive before it begins without them. */
   private final int gatheringTicks;
   /** How long the event goes on for once it has begun. */
   private final int durationTicks;
   /** Recreates a saved event as the right kind of {@link ActiveChurchEvent}. */
   private final Loader loader;

   @Override
   public String getSerializedName() {
      return key;
   }

   @FunctionalInterface
   public interface Loader {
      ActiveChurchEvent load(UUID priestId, List<UUID> attendeeIds, long announcedTime, long beginTime);
   }
}
