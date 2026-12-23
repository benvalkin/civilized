package com.uncreated.civilized.core.building.production.bills;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;

import com.uncreated.civilized.item.quality.ItemQuality;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

@Accessors(fluent = true)
@Getter
public class ItemFilter {

   private final ItemFilterMode mode;
   private final List<ItemStack> items;

   public ItemFilter(ItemFilterMode mode, List<ItemStack> items) {
      this.mode = mode;
      this.items = new ArrayList<>(items);
   }

   public boolean acceptsItem(ItemStack stack) {
      // everything is allowed unless the filter specifies an item (except for WHITELIST_STRICT which will not allow
      // anything if empty)
      if (mode != ItemFilterMode.WHITELIST_STRICT && items.isEmpty())
         return true;

      return switch (mode) {
      case WHITELIST, WHITELIST_STRICT -> items.stream().anyMatch(i -> ItemStack.isSameItem(i, stack));
      case BLACKLIST -> items.stream().noneMatch(i -> ItemStack.isSameItem(i, stack));
      };
   }

   /**
    * Prefers items further left in the filter. If two items are the same, the one with the better {@link ItemQuality}
    * is preferred.
    */
   public Comparator<ItemStack> leftMostPreferred() {
      return Comparator.comparingInt(this::preferenceIndex).thenComparing(ItemQuality::of, Comparator.reverseOrder());
   }

   public int preferenceIndex(ItemStack stack) {
      for (int i = 0; i < items.size(); i++) {
         if (ItemStack.isSameItem(items.get(i), stack))
            return i;
      }
      return Integer.MAX_VALUE;
   }

   public static final int MAX_ITEMS = 8;

   public static final StreamCodec<RegistryFriendlyByteBuf, ItemFilter> STREAM_CODEC =
         StreamCodec.composite(
               NeoForgeStreamCodecs.enumCodec(ItemFilterMode.class),
               ItemFilter::mode,
               ItemStack.OPTIONAL_LIST_STREAM_CODEC,
               ItemFilter::items,
               ItemFilter::new);

   public ItemFilter sanitized() {
      List<ItemStack> sanitizedItems =
            items.stream().filter(i -> !i.isEmpty()).limit(MAX_ITEMS).map(item -> item.copyWithCount(1)).toList();

      return new ItemFilter(mode, new LinkedList<>(sanitizedItems));
   }

   public boolean allowsEverything() {
      return (mode == ItemFilterMode.WHITELIST || mode == ItemFilterMode.BLACKLIST) && items.isEmpty();
   }

   public boolean allowsNothing() {
      return mode == ItemFilterMode.WHITELIST_STRICT && items.isEmpty();
   }

   public static ItemFilter allowAllItems() {
      return new ItemFilter(ItemFilterMode.WHITELIST, new LinkedList<>());
   }

   public static ItemFilter allowNothing() {
      return new ItemFilter(ItemFilterMode.WHITELIST_STRICT, new LinkedList<>());
   }

   // production lines that take burnable fuel should start with coal & charcoal default filters to avoid burning all
   // the village's wood until sensible filters are set
   public static ItemFilter coalAndCharcoal() {
      return new ItemFilter(
            ItemFilterMode.WHITELIST,
            List.of(new ItemStack(Items.COAL), new ItemStack(Items.CHARCOAL)));
   }

   public static ItemFilter logs() {
      return new ItemFilter(
            ItemFilterMode.WHITELIST,
            List.of(new ItemStack(Items.OAK_LOG), new ItemStack(Items.BIRCH_LOG), new ItemStack(Items.SPRUCE_LOG)));
   }
}
