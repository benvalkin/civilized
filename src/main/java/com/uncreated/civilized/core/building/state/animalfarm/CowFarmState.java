package com.uncreated.civilized.core.building.state.animalfarm;

import com.uncreated.civilized.core.building.Building;

import lombok.Getter;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class CowFarmState extends AnimalFarmState {

   private static final String FIELD_MILK_BUCKET_LIMIT = "milk_bucket_limit";

   @Getter
   private int milkBucketLimit;

   public CowFarmState(Building building) {
      super(building);
   }

   @Override
   public void applyNbt(CompoundTag compoundTag, HolderLookup.Provider registryAccess) {
      super.applyNbt(compoundTag, registryAccess);
      setMilkBucketLimit(compoundTag.getIntOr(FIELD_MILK_BUCKET_LIMIT, 0));
   }

   @Override
   public CompoundTag toNbt(HolderLookup.Provider registryAccess) {
      CompoundTag tag = super.toNbt(registryAccess);
      tag.putInt(FIELD_MILK_BUCKET_LIMIT, milkBucketLimit);
      return tag;
   }

   public void setMilkBucketLimit(int milkBucketLimit) {
      this.milkBucketLimit = Math.max(milkBucketLimit, 0);
   }

   @Override
   public void tryApplyDefaults(ItemStack[] foodSlots) {
      foodSlots[0] = new ItemStack(Items.WHEAT);
   }

   @Override
   public boolean isCorrectAnimalFood(ItemStack itemStack) {
      return itemStack.is(ItemTags.COW_FOOD);
   }
}
