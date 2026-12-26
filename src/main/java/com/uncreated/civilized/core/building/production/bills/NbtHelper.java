package com.uncreated.civilized.core.building.production.bills;

import java.util.ArrayList;
import java.util.List;

import lombok.extern.log4j.Log4j2;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

@Log4j2
public final class NbtHelper {
   /**
    * Reads an {@link ItemStack} from an NBT tag. Items that fail to be read (e.g. from a removed mod) come back empty.
    */
   public static ItemStack readItem(Tag tag, HolderLookup.Provider registryAccess) {
      return ItemStack.OPTIONAL_CODEC.parse(registryAccess.createSerializationContext(NbtOps.INSTANCE), tag)
            .resultOrPartial(error -> log.error("Tried to load invalid item: '{}'", error))
            .orElse(ItemStack.EMPTY);
   }

   /**
    * Saves an {@link ItemStack} to a new NBT tag and returns the tag. Empty items are allowed, and are saved as an
    * empty tag.
    */
   public static Tag writeItem(ItemStack item, HolderLookup.Provider registryAccess) {
      return ItemStack.OPTIONAL_CODEC.encodeStart(registryAccess.createSerializationContext(NbtOps.INSTANCE), item)
            .getOrThrow();
   }

   public static List<ItemStack> readItemList(ListTag listTag, HolderLookup.Provider registryAccess) {
      List<ItemStack> result = new ArrayList<>();
      for (Tag tag : listTag) {
         if (!(tag instanceof CompoundTag itemTag))
            continue;

         result.add(readItem(itemTag, registryAccess));
      }
      return result;
   }

   public static ListTag writeItemList(List<ItemStack> items, HolderLookup.Provider registryAccess) {
      ListTag list = new ListTag();
      for (ItemStack item : items) {
         list.add(writeItem(item, registryAccess));
      }

      return list;
   }
}
