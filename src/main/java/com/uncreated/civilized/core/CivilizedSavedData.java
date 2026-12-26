package com.uncreated.civilized.core;

import java.util.function.BiFunction;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import com.uncreated.civilized.CivilizedMod;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** A dedicated server storage file for all Civilized saved data. */
public abstract class CivilizedSavedData extends SavedData {

   public abstract CompoundTag save(CompoundTag tag, HolderLookup.Provider registryAccess);

   protected static <T extends CivilizedSavedData> T loadOrCreate(
         MinecraftServer server,
         String fileName,
         Supplier<T> createDefault,
         BiFunction<CompoundTag, HolderLookup.Provider, T> load) {
      HolderLookup.Provider registryAccess = server.registryAccess();
      // Note: the way in which Minecraft loads saved data differs a lot between different MC versions.
      // Since 62.1, we use a codec to save and load.
      Codec<T> codec =
            CompoundTag.CODEC
                  .xmap(tag -> load.apply(tag, registryAccess), data -> data.save(new CompoundTag(), registryAccess));

      Identifier id = Identifier.fromNamespaceAndPath(CivilizedMod.CIVILIZED_MOD_ID, fileName);
      return server.getDataStorage().computeIfAbsent(new SavedDataType<>(id, createDefault, codec, null));
   }
}
