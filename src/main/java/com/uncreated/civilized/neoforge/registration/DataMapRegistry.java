package com.uncreated.civilized.neoforge.registration;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import com.mojang.serialization.Codec;
import com.uncreated.civilized.core.beauty.BeautyValue;
import com.uncreated.civilized.core.trading.MarketValue;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

public class DataMapRegistry {

   /** Loaded from {@code data/<namespace>/data_maps/item/market_values.json}. */
   public static final DataMapType<Item, MarketValue> MARKET_VALUE =
         DataMapType
               .builder(
                     Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "market_values"),
                     Registries.ITEM,
                     MarketValue.CODEC)
               // synced so the client can show values, e.g. in tooltips
               .synced(MarketValue.CODEC, false)
               .build();

   /** Loaded from {@code data/<namespace>/data_maps/block/beauty_values.json}. */
   public static final DataMapType<Block, BeautyValue> BEAUTY_VALUE =
         DataMapType
               .builder(
                     Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "beauty_values"),
                     Registries.BLOCK,
                     Codec.FLOAT)
               .build();

   @SubscribeEvent // on the mod event bus
   public static void registerDataMapTypes(RegisterDataMapTypesEvent event) {
      event.register(MARKET_VALUE);
      event.register(BEAUTY_VALUE);
   }
}
