package com.uncreated.civilized.core.building.state;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.entity.behaviour.church.ActiveChurchEvent;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;

@Getter
@Setter
public class ChurchState extends BuildingState {

   public static final String FIELD_ACTIVE_EVENT = "active_event";
   public static final String FIELD_LAST_SERMON_DAY = "last_sermon_day";

   private static final long NEVER = -1;

   private @Nullable ActiveChurchEvent activeEvent;
   private long lastSermonDay = NEVER;

   public ChurchState(Building building) {
      super(building);
   }

   @Override
   public void applyNbt(CompoundTag compoundTag, HolderLookup.Provider registryAccess) {
      activeEvent = null;
      if (compoundTag.contains(FIELD_ACTIVE_EVENT)) {
         ActiveChurchEvent.CODEC.parse(NbtOps.INSTANCE, compoundTag.get(FIELD_ACTIVE_EVENT))
               .ifSuccess(event -> activeEvent = event);
      }
      if (compoundTag.contains(FIELD_LAST_SERMON_DAY))
         lastSermonDay = compoundTag.getLongOr(FIELD_LAST_SERMON_DAY, 0L);
      else
         lastSermonDay = NEVER;
   }

   @Override
   public CompoundTag toNbt(HolderLookup.Provider registryAccess) {
      CompoundTag tag = new CompoundTag();
      if (activeEvent != null) {
         Tag activeEventTag = ActiveChurchEvent.CODEC.encodeStart(NbtOps.INSTANCE, activeEvent).getOrThrow();
         tag.put(FIELD_ACTIVE_EVENT, activeEventTag);
      }
      tag.putLong(FIELD_LAST_SERMON_DAY, lastSermonDay);
      return tag;
   }
}
