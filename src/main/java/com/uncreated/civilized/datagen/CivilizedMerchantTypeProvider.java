package com.uncreated.civilized.datagen;

import java.util.List;

import com.uncreated.civilized.core.trading.MerchantType;
import com.uncreated.civilized.core.trading.MerchantTypes;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

public class CivilizedMerchantTypeProvider {

   public static void bootstrap(BootstrapContext<MerchantType> context) {
      HolderGetter<Item> itemTags = context.lookup(Registries.ITEM);

      context.register(
            MerchantTypes.key("farmer_market"),
            new MerchantType(
                  10,
                  UniformInt.of(4, 8),
                  UniformInt.of(60, 200),
                  List.of(
                        offerOneOf(items(Items.WHEAT), 5, UniformInt.of(16, 48)),
                        offerOneOf(items(Items.BREAD), 4, UniformInt.of(8, 24)),
                        offerOneOf(items(Items.CARROT, Items.POTATO, Items.BEETROOT), 5, UniformInt.of(8, 16)),
                        offerOneOf(items(Items.BAKED_POTATO), 2, UniformInt.of(4, 12)),
                        offerOneOf(items(Items.APPLE), 3, UniformInt.of(4, 16)),
                        offerOneOf(items(Items.SUGAR_CANE), 2, UniformInt.of(4, 16)),
                        offerOneOf(items(Items.EGG), 2, UniformInt.of(8, 16)),
                        offerOneOf(items(Items.COD, Items.SALMON), 3, UniformInt.of(4, 12)),
                        offerOneOf(items(Items.HONEY_BOTTLE), 2, UniformInt.of(2, 8)),
                        offerOneOf(items(Items.PUMPKIN, Items.MELON), 2, UniformInt.of(4, 12)))));

      context.register(
            MerchantTypes.key("foodstuffs"),
            new MerchantType(
                  8,
                  UniformInt.of(4, 8),
                  UniformInt.of(80, 250),
                  List.of(
                        offerOneOf(items(Items.BREAD), 5, UniformInt.of(8, 24)),
                        offerOneOf(
                              items(
                                    Items.COOKED_BEEF,
                                    Items.COOKED_PORKCHOP,
                                    Items.COOKED_CHICKEN,
                                    Items.COOKED_MUTTON),
                              5,
                              UniformInt.of(4, 16)),
                        offerOneOf(items(Items.COOKED_COD, Items.COOKED_SALMON), 4, UniformInt.of(4, 16)),
                        offerOneOf(items(Items.PUMPKIN_PIE), 3, UniformInt.of(2, 8)),
                        offerOneOf(
                              items(
                                    Items.MUSHROOM_STEW,
                                    Items.BEETROOT_SOUP,
                                    Items.RABBIT_STEW),
                              3,
                              UniformInt.of(1, 4)),
                        offerOneOf(items(Items.COOKIE), 2, UniformInt.of(8, 24)),
                        offerOneOf(items(Items.CAKE), 1, UniformInt.of(1, 2)),
                        offerOneOf(items(Items.SUGAR), 3, UniformInt.of(4, 16)),
                        offerOneOf(items(Items.EGG), 3, UniformInt.of(8, 16)),
                        offerOneOf(items(Items.HONEY_BOTTLE), 2, UniformInt.of(2, 8)),
                        offerOneOf(items(Items.RED_MUSHROOM, Items.BROWN_MUSHROOM), 2, UniformInt.of(4, 12)),
                        offerOneOf(items(Items.COCOA_BEANS), 2, UniformInt.of(4, 12)))));

      context.register(
            MerchantTypes.key("trapper"),
            new MerchantType(
                  8,
                  UniformInt.of(4, 8),
                  UniformInt.of(60, 200),
                  List.of(
                        offerAllOf(items(Items.BEEF, Items.LEATHER), 4, UniformInt.of(4, 16)),
                        offerAllOf(items(Items.CHICKEN, Items.FEATHER), 4, UniformInt.of(4, 16)),
                        offerAllOf(items(Items.RABBIT, Items.RABBIT_HIDE), 4, UniformInt.of(4, 16)),
                        offerOneOf(
                              items(
                                    Items.COOKED_BEEF,
                                    Items.COOKED_PORKCHOP,
                                    Items.COOKED_CHICKEN,
                                    Items.COOKED_MUTTON),
                              3,
                              UniformInt.of(4, 12)),
                        offerOneOf(items(Items.ARROW), 3, UniformInt.of(16, 48)),
                        offerOneOf(items(Items.BOW), 2, UniformInt.of(1, 3)),
                        offerOneOf(
                              items(
                                    Items.LEATHER_HELMET,
                                    Items.LEATHER_CHESTPLATE,
                                    Items.LEATHER_LEGGINGS,
                                    Items.LEATHER_BOOTS),
                              2,
                              UniformInt.of(1, 2)))));

      context.register(
            MerchantTypes.key("lumber_merchant"),
            new MerchantType(
                  8,
                  UniformInt.of(4, 8),
                  UniformInt.of(80, 300),
                  List.of(
                        offerOneOf(itemTags.getOrThrow(ItemTags.LOGS), 5, UniformInt.of(16, 64)),
                        offerOneOf(itemTags.getOrThrow(ItemTags.PLANKS), 3, UniformInt.of(16, 32)),
                        offerOneOf(items(Items.STICK), 2, UniformInt.of(8, 16)),
                        offerOneOf(items(Items.CHARCOAL), 2, UniformInt.of(8, 16)),
                        offerOneOf(items(Items.CHEST, Items.BARREL), 2, UniformInt.of(2, 6)),
                        offerOneOf(items(Items.STONE_AXE, Items.IRON_AXE), 2, UniformInt.of(1, 2)),
                        offerOneOf(itemTags.getOrThrow(ItemTags.SAPLINGS), 2, UniformInt.of(4, 12)))));

      context.register(
            MerchantTypes.key("mason"),
            new MerchantType(
                  6,
                  UniformInt.of(4, 8),
                  UniformInt.of(80, 300),
                  List.of(
                        offerOneOf(items(Items.COBBLESTONE), 5, UniformInt.of(16, 32)),
                        offerOneOf(items(Items.STONE), 3, UniformInt.of(16, 32)),
                        offerOneOf(items(Items.BRICKS), 2, UniformInt.of(8, 32)),
                        offerOneOf(items(Items.GLASS), 2, UniformInt.of(8, 32)),
                        offerOneOf(items(Items.STONE_BRICKS), 3, UniformInt.of(8, 32)),
                        offerOneOf(
                              items(Items.POLISHED_ANDESITE, Items.POLISHED_DIORITE, Items.POLISHED_GRANITE),
                              2,
                              UniformInt.of(8, 32)),
                        offerOneOf(items(Items.FLOWER_POT), 1, UniformInt.of(2, 8)),
                        offerOneOf(items(Items.STONE_PICKAXE, Items.IRON_PICKAXE), 2, UniformInt.of(1, 2)),
                        offerOneOf(items(Items.SAND, Items.GRAVEL, Items.CLAY_BALL), 3, UniformInt.of(8, 32)))));

      context.register(
            MerchantTypes.key("bulk_goods"),
            new MerchantType(
                  6,
                  UniformInt.of(4, 10),
                  UniformInt.of(100, 350),
                  List.of(
                        offerOneOf(itemTags.getOrThrow(ItemTags.WOOL), 4, UniformInt.of(8, 32)),
                        offerOneOf(items(Items.STRING), 3, UniformInt.of(8, 32)),
                        offerOneOf(items(Items.LEATHER), 3, UniformInt.of(4, 24)),
                        offerOneOf(items(Items.SUGAR), 3, UniformInt.of(4, 32)),
                        offerOneOf(items(Items.EGG), 3, UniformInt.of(4, 20)),
                        offerOneOf(items(Items.IRON_INGOT), 3, UniformInt.of(4, 24)),
                        offerOneOf(items(Items.COAL), 3, UniformInt.of(4, 32)),
                        offerOneOf(itemTags.getOrThrow(Tags.Items.DYES), 3, UniformInt.of(4, 32)),
                        offerOneOf(items(Items.PAPER), 3, UniformInt.of(8, 24)),
                        offerOneOf(items(Items.GOLD_INGOT), 2, UniformInt.of(4, 32)),
                        offerOneOf(items(Items.BOOK), 2, UniformInt.of(1, 4)),
                        offerOneOf(itemTags.getOrThrow(ItemTags.WOOL_CARPETS), 2, UniformInt.of(8, 24)),
                        offerOneOf(itemTags.getOrThrow(ItemTags.CANDLES), 2, UniformInt.of(2, 12)),
                        offerOneOf(items(Items.HONEYCOMB), 2, UniformInt.of(4, 12)),
                        offerOneOf(
                              items(Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE),
                              3,
                              UniformInt.of(1, 3)),
                        offerOneOf(items(Items.SHEARS, Items.FISHING_ROD), 2, UniformInt.of(1, 2)),
                        offerOneOf(items(Items.PAINTING), 1, UniformInt.of(1, 3)))));

      context.register(
            MerchantTypes.key("furnisher"),
            new MerchantType(
                  5,
                  UniformInt.of(4, 7),
                  UniformInt.of(100, 300),
                  List.of(
                        offerOneOf(itemTags.getOrThrow(ItemTags.BEDS), 4, UniformInt.of(1, 3)),
                        offerOneOf(items(Items.LANTERN), 4, UniformInt.of(2, 8)),
                        offerOneOf(
                              items(CivilizedDataMapProvider.SMALL_FLOWERS.toArray(Item[]::new)),
                              4,
                              UniformInt.of(8, 24)),
                        offerOneOf(itemTags.getOrThrow(ItemTags.WOOL_CARPETS), 3, UniformInt.of(8, 24)),
                        offerOneOf(itemTags.getOrThrow(ItemTags.CANDLES), 3, UniformInt.of(4, 16)),
                        offerOneOf(items(Items.FLOWER_POT), 3, UniformInt.of(2, 8)),
                        offerOneOf(items(Items.PAINTING, Items.ITEM_FRAME), 3, UniformInt.of(1, 4)),
                        offerOneOf(itemTags.getOrThrow(ItemTags.BANNERS), 2, UniformInt.of(1, 4)),
                        offerOneOf(items(Items.BOOKSHELF), 2, UniformInt.of(1, 4)),
                        offerOneOf(itemTags.getOrThrow(Tags.Items.GLAZED_TERRACOTTAS), 2, UniformInt.of(8, 24)),
                        offerOneOf(items(Items.ARMOR_STAND), 1, UniformInt.of(1, 2)))));

      context.register(
            MerchantTypes.key("arms_merchant"),
            new MerchantType(
                  5,
                  UniformInt.of(9, 12),
                  UniformInt.of(300, 600),
                  List.of(
                        // merchants only buy the types of items they offer, so armour is always offered as a whole set
                        offerAllOf(
                              items(
                                    Items.IRON_HELMET,
                                    Items.IRON_CHESTPLATE,
                                    Items.IRON_LEGGINGS,
                                    Items.IRON_BOOTS),
                              8,
                              UniformInt.of(1, 2)),
                        offerAllOf(
                              items(
                                    Items.LEATHER_HELMET,
                                    Items.LEATHER_CHESTPLATE,
                                    Items.LEATHER_LEGGINGS,
                                    Items.LEATHER_BOOTS),
                              4,
                              UniformInt.of(1, 2)),
                        offerOneOf(items(Items.IRON_SWORD), 10, UniformInt.of(1, 3)),
                        offerAllOf(items(Items.STONE_SWORD, Items.STONE_AXE), 3, UniformInt.of(1, 4)),
                        offerOneOf(items(Items.SHIELD), 4, UniformInt.of(1, 3)),
                        offerOneOf(items(Items.BOW), 4, UniformInt.of(1, 3)),
                        offerOneOf(items(Items.ARROW), 4, UniformInt.of(16, 48)),
                        offerOneOf(items(Items.CROSSBOW), 3, UniformInt.of(1, 2)))));

      context.register(
            MerchantTypes.key("jewel_trader"),
            new MerchantType(
                  3,
                  UniformInt.of(3, 5),
                  UniformInt.of(150, 400),
                  List.of(
                        offerOneOf(items(Items.GOLD_INGOT), 2, UniformInt.of(2, 8)),
                        offerOneOf(items(Items.REDSTONE), 2, UniformInt.of(8, 24)),
                        offerOneOf(items(Items.LAPIS_LAZULI), 2, UniformInt.of(8, 24)),
                        offerOneOf(items(Items.EMERALD), 2, UniformInt.of(1, 8)),
                        offerOneOf(items(Items.GLOWSTONE), 1, UniformInt.of(1, 24)),
                        offerOneOf(items(Items.DIAMOND), 1, ConstantInt.of(1)),
                        offerOneOf(items(Items.RAW_GOLD), 2, UniformInt.of(2, 8)),
                        offerOneOf(items(Items.COMPASS, Items.MAP), 1, UniformInt.of(1, 2)))));
   }

   private static MerchantType.Offer offerOneOf(HolderSet<Item> items, int weight, IntProvider stock) {
      return new MerchantType.Offer(MerchantType.Offer.ItemSelector.RANDOM_ONE_OF, items, weight, stock);
   }

   private static MerchantType.Offer offerAllOf(HolderSet<Item> items, int weight, IntProvider stock) {
      return new MerchantType.Offer(MerchantType.Offer.ItemSelector.ALL_OF, items, weight, stock);
   }

   private static HolderSet<Item> items(Item... items) {
      return HolderSet.direct(Item::builtInRegistryHolder, items);
   }
}
