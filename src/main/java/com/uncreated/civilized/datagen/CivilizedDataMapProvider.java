package com.uncreated.civilized.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.uncreated.civilized.core.beauty.BeautyValue;
import com.uncreated.civilized.core.trading.MarketValue;
import com.uncreated.civilized.neoforge.registration.DataMapRegistry;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.BlockFamilies;
import net.minecraft.data.BlockFamily;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;

public class CivilizedDataMapProvider extends DataMapProvider {

   /** The minecraft:small_flowers tag also has rare flowers like the wither rose, so common ones are listed here. */
   static final List<Item> SMALL_FLOWERS =
         List.of(
               Items.DANDELION,
               Items.POPPY,
               Items.BLUE_ORCHID,
               Items.ALLIUM,
               Items.AZURE_BLUET,
               Items.RED_TULIP,
               Items.ORANGE_TULIP,
               Items.WHITE_TULIP,
               Items.PINK_TULIP,
               Items.OXEYE_DAISY,
               Items.CORNFLOWER,
               Items.LILY_OF_THE_VALLEY);

   /** Unlike the living ones, dead corals have no tag. */
   private static final List<Block> DEAD_CORALS =
         List.of(
               Blocks.DEAD_TUBE_CORAL,
               Blocks.DEAD_BRAIN_CORAL,
               Blocks.DEAD_BUBBLE_CORAL,
               Blocks.DEAD_FIRE_CORAL,
               Blocks.DEAD_HORN_CORAL,
               Blocks.DEAD_TUBE_CORAL_FAN,
               Blocks.DEAD_BRAIN_CORAL_FAN,
               Blocks.DEAD_BUBBLE_CORAL_FAN,
               Blocks.DEAD_FIRE_CORAL_FAN,
               Blocks.DEAD_HORN_CORAL_FAN,
               Blocks.DEAD_TUBE_CORAL_WALL_FAN,
               Blocks.DEAD_BRAIN_CORAL_WALL_FAN,
               Blocks.DEAD_BUBBLE_CORAL_WALL_FAN,
               Blocks.DEAD_FIRE_CORAL_WALL_FAN,
               Blocks.DEAD_HORN_CORAL_WALL_FAN);

   public CivilizedDataMapProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
      super(packOutput, lookupProvider);
   }

   @Override
   protected void gather(HolderLookup.Provider provider) {
      gatherMarketValues();
      gatherBeautyValues();
   }

   private void gatherMarketValues() {
      MarketValueBuilder values = new MarketValueBuilder(builder(DataMapRegistry.MARKET_VALUE));

      // building materials
      values.add(Items.COBBLESTONE, 1, 4);
      values.add(Items.STONE, 1, 2);
      values.add(ItemTags.LOGS, 2);
      values.add(ItemTags.PLANKS, 1, 2);
      values.add(Items.STICK, 1, 4);
      values.add(Items.GLASS, 1);
      values.add(Items.BRICKS, 1);
      values.add(ItemTags.WOOL, 1);
      values.add(Items.TORCH, 1, 2);
      values.add(Items.STONE_BRICKS, 1, 2);
      values.add(Items.POLISHED_ANDESITE, 1, 2);
      values.add(Items.POLISHED_DIORITE, 1, 2);
      values.add(Items.POLISHED_GRANITE, 1, 2);
      values.add(Items.CHISELED_STONE_BRICKS, 1, 2);
      values.add(Items.MOSSY_STONE_BRICKS, 1);
      values.add(Items.MOSSY_COBBLESTONE, 1, 2);
      values.add(Items.SMOOTH_STONE, 1);
      values.add(Items.ANDESITE, 1, 4);
      values.add(Items.DIORITE, 1, 4);
      values.add(Items.GRANITE, 1, 4);
      values.add(Items.DEEPSLATE, 1, 2);
      values.add(Items.COBBLED_DEEPSLATE, 1, 4);
      values.add(Items.POLISHED_DEEPSLATE, 1, 2);
      values.add(Items.DEEPSLATE_BRICKS, 1, 2);
      values.add(Items.DEEPSLATE_TILES, 1, 2);
      values.add(Items.GRAVEL, 1, 4);
      values.add(Items.CLAY_BALL, 1, 3);
      values.add(Items.SAND, 1, 2);
      values.add(Items.SANDSTONE, 2);
      values.add(Items.CUT_SANDSTONE, 2);
      values.add(Items.SMOOTH_SANDSTONE, 3);
      values.add(Items.RED_SAND, 1, 2);
      values.add(Items.RED_SANDSTONE, 2);
      values.add(Items.CUT_RED_SANDSTONE, 2);
      values.add(Items.SMOOTH_RED_SANDSTONE, 3);
      values.add(ItemTags.TERRACOTTA, 2);
      values.add(Tags.Items.GLAZED_TERRACOTTAS, 3);
      values.add(Tags.Items.CONCRETES, 1);
      values.add(Items.GLASS_PANE, 1, 2);
      for (DyeColor colour : DyeColor.values())
         values.add(stainedGlass(colour), 3, 2);
      values.add(ItemTags.WOODEN_STAIRS, 1);
      values.add(ItemTags.WOODEN_SLABS, 1, 3);
      values.add(ItemTags.WOODEN_FENCES, 1);
      values.add(ItemTags.FENCE_GATES, 3);
      values.add(ItemTags.WOODEN_DOORS, 1);
      values.add(ItemTags.WOODEN_TRAPDOORS, 2);
      values.add(Items.LADDER, 1);
      values.add(Items.IRON_BARS, 6);
      values.add(Items.IRON_CHAIN, 18);
      values.add(Items.QUARTZ_BLOCK, 14);
      values.add(Items.QUARTZ_BRICKS, 14);
      values.add(Items.QUARTZ_PILLAR, 14);
      values.add(Items.OBSIDIAN, 8);

      // plants and decoration
      for (Item flower : SMALL_FLOWERS)
         values.add(flower, 1);
      values.add(Items.SUNFLOWER, 2);
      values.add(Items.LILAC, 2);
      values.add(Items.ROSE_BUSH, 2);
      values.add(Items.PEONY, 2);
      values.add(ItemTags.SAPLINGS, 1);
      values.add(ItemTags.LEAVES, 1, 2);
      values.add(Items.VINE, 1, 2);
      values.add(Items.MOSS_BLOCK, 1);
      values.add(Items.CACTUS, 1);
      values.add(Items.BAMBOO, 1, 4);
      values.add(Items.CRAFTING_TABLE, 3);
      values.add(Items.FURNACE, 3);
      values.add(ItemTags.BEDS, 6);
      values.add(ItemTags.BANNERS, 8);
      values.add(Items.LANTERN, 13);
      values.add(Items.CAMPFIRE, 11);
      values.add(Items.ITEM_FRAME, 12);
      values.add(Items.ARMOR_STAND, 3);
      values.add(Items.BOOKSHELF, 50);

      // crops and food
      values.add(Items.WHEAT, 1);
      values.add(Items.BREAD, 4);
      values.add(Items.CARROT, 2, 3);
      values.add(Items.POTATO, 2, 3);
      values.add(Items.BAKED_POTATO, 2);
      values.add(Items.BEETROOT, 2, 3);
      values.add(Items.APPLE, 2);
      values.add(Items.SUGAR_CANE, 3, 2);
      values.add(Items.EGG, 1);
      values.add(Items.BEEF, 4);
      values.add(Items.COOKED_BEEF, 8);
      values.add(Items.PORKCHOP, 4);
      values.add(Items.COOKED_PORKCHOP, 8);
      values.add(Items.CHICKEN, 2);
      values.add(Items.COOKED_CHICKEN, 4);
      values.add(Items.MUTTON, 2);
      values.add(Items.MUTTON, 2);
      values.add(Items.COOKED_MUTTON, 4);
      values.add(Items.RABBIT, 2);
      values.add(Items.COOKED_RABBIT, 4);
      values.add(Items.RABBIT_STEW, 10);
      values.add(Items.COD, 3);
      values.add(Items.COOKED_COD, 6);
      values.add(Items.SALMON, 4);
      values.add(Items.COOKED_SALMON, 8);
      values.add(Items.HONEY_BOTTLE, 10);
      values.add(Items.TROPICAL_FISH, 5);
      values.add(Items.PUMPKIN, 3);
      values.add(Items.PUMPKIN_PIE, 8);
      values.add(Items.MELON, 3);
      values.add(Items.MELON_SLICE, 1, 3);
      values.add(Items.COOKIE, 1);
      values.add(Items.CAKE, 20);
      values.add(Items.SWEET_BERRIES, 1, 2);
      values.add(Items.RED_MUSHROOM, 1);
      values.add(Items.BROWN_MUSHROOM, 1);
      values.add(Items.MUSHROOM_STEW, 4);
      values.add(Items.BEETROOT_SOUP, 6);
      values.add(Items.KELP, 1, 3);
      values.add(Items.DRIED_KELP, 1, 2);
      values.add(Items.COCOA_BEANS, 2);
      values.add(Items.GOLDEN_APPLE, 240);
      values.add(Items.HAY_BLOCK, 10);
      values.add(Items.WHEAT_SEEDS, 1, 4);
      values.add(Items.BEETROOT_SEEDS, 1, 4);
      values.add(Items.PUMPKIN_SEEDS, 1, 4);
      values.add(Items.MELON_SEEDS, 1, 4);

      // animal products
      values.add(Items.LEATHER, 8);
      values.add(Items.RABBIT_HIDE, 10);
      values.add(Items.RABBIT_FOOT, 24);
      values.add(Items.STRING, 1);
      values.add(Items.FEATHER, 1);
      values.add(Items.HONEYCOMB, 4);
      values.add(Items.BONE, 2);
      values.add(Items.BONE_MEAL, 1);
      values.add(Items.INK_SAC, 2);
      values.add(Items.MILK_BUCKET, 48);

      // crafted goods
      values.add(Items.PAPER, 3, 2);
      values.add(Items.BOOK, 14);
      values.add(Items.SUGAR, 3, 2);
      values.add(Tags.Items.DYES, 1);
      values.add(ItemTags.WOOL_CARPETS, 1);
      values.add(ItemTags.CANDLES, 6);
      values.add(Items.PAINTING, 5);
      values.add(Items.FLOWER_POT, 2);
      values.add(Items.CHEST, 5);
      values.add(Items.BARREL, 5);
      values.add(Items.COMPASS, 60);
      values.add(Items.MAP, 70);
      values.add(Items.CLOCK, 120);
      values.add(Items.WRITABLE_BOOK, 22);
      values.add(Items.BOWL, 1, 2);
      values.add(Items.BUCKET, 45);
      values.add(Items.LEAD, 6);
      values.add(Items.NAME_TAG, 40);
      values.add(Items.SADDLE, 60);

      // tools and weapons. Metal and leather gear is worth about 25% more than its materials
      values.add(Items.STONE_SWORD, 1);
      values.add(Items.STONE_PICKAXE, 2);
      values.add(Items.STONE_AXE, 2);
      values.add(Items.STONE_SHOVEL, 1);
      values.add(Items.STONE_HOE, 1);
      values.add(Items.IRON_SWORD, 30);
      values.add(Items.IRON_PICKAXE, 45);
      values.add(Items.IRON_AXE, 45);
      values.add(Items.IRON_SHOVEL, 15);
      values.add(Items.IRON_HOE, 30);
      values.add(Items.GOLDEN_SWORD, 60);
      values.add(Items.GOLDEN_PICKAXE, 90);
      values.add(Items.GOLDEN_AXE, 90);
      values.add(Items.GOLDEN_SHOVEL, 30);
      values.add(Items.GOLDEN_HOE, 60);
      values.add(Items.DIAMOND_SWORD, 400);
      values.add(Items.DIAMOND_PICKAXE, 600);
      values.add(Items.DIAMOND_AXE, 600);
      values.add(Items.DIAMOND_SHOVEL, 200);
      values.add(Items.DIAMOND_HOE, 400);
      values.add(Items.SHEARS, 30);
      values.add(Items.FISHING_ROD, 4);
      values.add(Items.BOW, 6);
      values.add(Items.CROSSBOW, 27);
      values.add(Items.ARROW, 1);
      values.add(Items.SHIELD, 20);

      // armour
      values.add(Items.LEATHER_HELMET, 50);
      values.add(Items.LEATHER_CHESTPLATE, 80);
      values.add(Items.LEATHER_LEGGINGS, 70);
      values.add(Items.LEATHER_BOOTS, 40);
      values.add(Items.IRON_HELMET, 75);
      values.add(Items.IRON_CHESTPLATE, 120);
      values.add(Items.IRON_LEGGINGS, 105);
      values.add(Items.IRON_BOOTS, 60);
      values.add(Items.GOLDEN_HELMET, 150);
      values.add(Items.GOLDEN_CHESTPLATE, 240);
      values.add(Items.GOLDEN_LEGGINGS, 210);
      values.add(Items.GOLDEN_BOOTS, 120);
      values.add(Items.DIAMOND_HELMET, 1000);
      values.add(Items.DIAMOND_CHESTPLATE, 1600);
      values.add(Items.DIAMOND_LEGGINGS, 1400);
      values.add(Items.DIAMOND_BOOTS, 800);

      // fuel, ores and gems
      values.add(Items.COAL, 2);
      values.add(Items.CHARCOAL, 2);
      values.add(Items.FLINT, 1);
      values.add(Items.RAW_COPPER, 1);
      values.add(Items.RAW_IRON, 8);
      values.add(Items.RAW_GOLD, 16);
      values.add(Items.COPPER_INGOT, 2);
      values.add(Items.IRON_NUGGET, 4, 3);
      values.add(Items.IRON_INGOT, 12);
      values.add(Items.GOLD_INGOT, 24);
      values.add(Items.REDSTONE, 1);
      values.add(Items.LAPIS_LAZULI, 2);
      values.add(Items.EMERALD, 60);
      values.add(Items.DIAMOND, 160);
      values.add(Items.QUARTZ, 3);
      values.add(Items.AMETHYST_SHARD, 4);

      // brewing. No merchant should stock the ones that players have to progress to find (e.g. in the nether)
      values.add(Items.GLOWSTONE, 3);
      values.add(Items.NETHER_WART, 5);
      values.add(Items.BLAZE_ROD, 70);
      values.add(Items.BLAZE_POWDER, 35);
      values.add(Items.SLIME_BALL, 5);
      values.add(Items.MAGMA_CREAM, 45);
      values.add(Items.GLOWSTONE_DUST, 1);
      values.add(Items.SOUL_SAND, 1);
      values.add(Items.GLASS_BOTTLE, 1);
      values.add(Items.SPIDER_EYE, 4);
      values.add(Items.FERMENTED_SPIDER_EYE, 8);
      values.add(Items.GUNPOWDER, 5);
      values.add(Items.PUFFERFISH, 8);
      values.add(Items.PHANTOM_MEMBRANE, 20);
      values.add(Items.GOLDEN_CARROT, 28);
      values.add(Items.GLISTERING_MELON_SLICE, 28);
      values.add(Items.GHAST_TEAR, 60);
      values.add(Items.BREWING_STAND, 90);
      values.add(Items.CAULDRON, 105);
   }

   /**
    * Blocks that aren't listed here have no effect on beauty. A block's own value replaces the one from its tag.
    * <p>
    * The last number caps how much each type of block can contribute, so that variety beats lots of the same block.
    */
   private void gatherBeautyValues() {
      BeautyValueBuilder values = new BeautyValueBuilder(builder(DataMapRegistry.BEAUTY_VALUE));

      // flowers and plants. Tall flowers count twice, since they're made out of two blocks
      values.add(Blocks.SPORE_BLOSSOM, 10, 20);
      values.add(BlockTags.SMALL_FLOWERS, 6, 18);
      values.add(Blocks.WITHER_ROSE, 0);
      values.add(BlockTags.FLOWER_POTS, 6, 18);
      values.add(Blocks.FLOWER_POT, 2, 6);
      values.add(Blocks.POTTED_DEAD_BUSH, 0);
      values.add(Blocks.POTTED_WITHER_ROSE, 0);
      values.add(Tags.Blocks.FLOWERS_TALL, 4, 24);
      values.add(Blocks.PINK_PETALS, 4, 16);
      values.add(Blocks.WILDFLOWERS, 4, 16);
      values.add(Blocks.FLOWERING_AZALEA, 4, 16);
      values.add(Blocks.LILY_PAD, 3, 12);
      values.add(BlockTags.SAPLINGS, 1, 5);
      values.add(Blocks.BUSH, 1, 5);
      values.add(Blocks.FIREFLY_BUSH, 1, 5);
      values.add(Blocks.VINE, 0.5f, 5);
      values.add(BlockTags.MOSS_BLOCKS, 0.3f, 5);
      values.add(BlockTags.LEAVES, 0.1f, 5);
      values.add(Blocks.CHERRY_LEAVES, 0.3f, 10);
      values.add(Blocks.FLOWERING_AZALEA_LEAVES, 0.3f, 10);
      values.add(Blocks.CACTUS_FLOWER, 4, 12);
      values.add(BlockTags.CORALS, 3, 12);
      values.add(BlockTags.WALL_CORALS, 3, 12);
      values.add(Blocks.BIG_DRIPLEAF, 2, 8);
      values.add(Blocks.SMALL_DRIPLEAF, 2, 8);
      values.add(Blocks.SEA_PICKLE, 2, 8);
      values.add(BlockTags.CAVE_VINES, 1, 5);
      values.add(BlockTags.BEEHIVES, 1, 5);
      values.add(Blocks.RED_MUSHROOM, 1, 5);
      values.add(Blocks.BROWN_MUSHROOM, 1, 5);
      values.add(Blocks.SHELF_MUSHROOM, 1, 5);
      values.add(Blocks.SWEET_BERRY_BUSH, 1, 5);
      values.add(Blocks.FERN, 0.5f, 5);
      values.add(Blocks.LARGE_FERN, 0.5f, 5);
      values.add(Blocks.MOSS_CARPET, 0.5f, 5);
      values.add(Blocks.PALE_MOSS_CARPET, 0.5f, 5);
      values.add(Blocks.PALE_HANGING_MOSS, 0.5f, 5);
      values.add(Blocks.GLOW_LICHEN, 0.5f, 5);
      values.add(Blocks.WEEPING_VINES, 0.5f, 5);
      values.add(Blocks.WEEPING_VINES_PLANT, 0.5f, 5);
      values.add(Blocks.TWISTING_VINES, 0.5f, 5);
      values.add(Blocks.TWISTING_VINES_PLANT, 0.5f, 5);
      values.add(Blocks.PUMPKIN, 0.5f, 5);
      values.add(Blocks.CARVED_PUMPKIN, 0.5f, 5);
      values.add(Blocks.MELON, 0.5f, 5);
      values.add(Blocks.LEAF_LITTER, 0.2f, 4);
      values.add(Blocks.SUGAR_CANE, 0.2f, 4);
      values.add(Blocks.BAMBOO, 0.2f, 4);
      // low, so that ponds and fountains count without making every village by a river beautiful
      values.add(Blocks.WATER, 0.2f, 8);

      // decoration and furniture. Beds are made out of two blocks as well
      Blocks.COPPER_GOLEM_STATUE.forEach(statue -> values.add(statue, 12, 24));
      values.add(BlockTags.BANNERS, 6, 18);
      values.add(Blocks.DECORATED_POT, 6, 18);
      values.add(Blocks.AMETHYST_CLUSTER, 6, 18);
      values.add(BlockTags.LANTERNS, 4, 16);
      values.add(BlockTags.CANDLES, 4, 16);
      values.add(Tags.Blocks.BOOKSHELVES, 4, 20);
      values.add(Blocks.CHISELED_BOOKSHELF, 4, 20);
      values.add(BlockTags.CAMPFIRES, 4, 8);
      values.add(Blocks.JUKEBOX, 6, 6);
      values.add(BlockTags.WOOL_CARPETS, 1, 15);
      values.add(BlockTags.BEDS, 1, 8);
      values.add(Blocks.DRAGON_EGG, 20, 20);
      values.add(Blocks.BEACON, 15, 15);
      values.add(Blocks.ENCHANTING_TABLE, 10, 10);
      values.add(Blocks.CONDUIT, 10, 10);
      values.add(Blocks.DRAGON_HEAD, 10, 10);
      values.add(Blocks.DRAGON_WALL_HEAD, 10, 10);
      values.add(Blocks.BELL, 8, 8);
      values.add(Blocks.SNIFFER_EGG, 6, 6);
      values.add(Blocks.CAKE, 4, 8);
      values.add(BlockTags.CANDLE_CAKES, 4, 8);
      values.add(Blocks.LECTERN, 4, 8);
      values.add(Blocks.ENDER_CHEST, 4, 8);
      values.add(Blocks.HEAVY_CORE, 4, 8);
      values.add(BlockTags.WOODEN_SHELVES, 3, 12);
      values.add(Blocks.LOOM, 2, 4);
      values.add(Blocks.CARTOGRAPHY_TABLE, 2, 4);
      values.add(Blocks.BREWING_STAND, 2, 4);
      values.add(Blocks.WATER_CAULDRON, 2, 4);

      // lights
      values.add(Blocks.SEA_LANTERN, 3, 12);
      values.add(Blocks.OCHRE_FROGLIGHT, 3, 12);
      values.add(Blocks.VERDANT_FROGLIGHT, 3, 12);
      values.add(Blocks.PEARLESCENT_FROGLIGHT, 3, 12);
      values.add(Blocks.SHROOMLIGHT, 3, 12);
      values.add(Blocks.END_ROD, 3, 12);
      values.add(Blocks.JACK_O_LANTERN, 3, 12);
      values.add(Blocks.GLOWSTONE, 2, 8);
      values.add(Blocks.REDSTONE_LAMP, 2, 8);
      Blocks.COPPER_BULB.forEach(bulb -> values.add(bulb, 2, 8));

      // valuable blocks
      values.add(Blocks.NETHERITE_BLOCK, 12, 24);
      values.add(Blocks.DIAMOND_BLOCK, 7.5f, 22);
      values.add(Blocks.EMERALD_BLOCK, 6, 18);
      values.add(Blocks.GOLD_BLOCK, 4.5f, 13);
      values.add(Blocks.LAPIS_BLOCK, 3, 12);
      values.add(Blocks.SMALL_AMETHYST_BUD, 2, 8);
      values.add(Blocks.MEDIUM_AMETHYST_BUD, 2, 8);
      values.add(Blocks.LARGE_AMETHYST_BUD, 2, 8);

      // building materials are worth very little, because there are so many of them around
      values.add(Tags.Blocks.GLAZED_TERRACOTTAS, 1, 10);
      values.add(BlockTags.TERRACOTTA, 0.1f, 5);
      values.add(BlockTags.CONCRETE, 0.1f, 5);
      values.add(Tags.Blocks.GLASS_BLOCKS, 0.1f, 5);
      values.add(Tags.Blocks.GLASS_PANES, 0.1f, 5);
      Blocks.STAINED_GLASS.forEach(glass -> values.add(glass, 0.3f, 5));
      Blocks.STAINED_GLASS_PANE.forEach(pane -> values.add(pane, 0.3f, 5));
      values.add(BlockFamilies.QUARTZ, 0.3f, 5);
      values.add(BlockFamilies.SMOOTH_QUARTZ, 0.3f, 5);
      values.add(BlockFamilies.BRICKS, 0.1f, 5);
      values.add(BlockFamilies.STONE_BRICK, 0.1f, 5);
      values.add(BlockFamilies.MOSSY_STONE_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.DEEPSLATE_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.TUFF_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.POLISHED_ANDESITE, 0.1f, 5);
      values.add(BlockFamilies.POLISHED_DIORITE, 0.1f, 5);
      values.add(BlockFamilies.POLISHED_GRANITE, 0.1f, 5);
      values.add(BlockFamilies.POLISHED_DEEPSLATE, 0.1f, 5);
      values.add(BlockFamilies.POLISHED_TUFF, 0.1f, 5);
      values.add(BlockFamilies.POLISHED_BLACKSTONE, 0.1f, 5);
      values.add(Blocks.CHISELED_SANDSTONE, 0.1f, 5);
      values.add(Blocks.CHISELED_RED_SANDSTONE, 0.1f, 5);
      values.add(Blocks.CHISELED_DEEPSLATE, 0.1f, 5);
      values.add(Blocks.CHISELED_TUFF, 0.1f, 5);
      values.add(Blocks.AMETHYST_BLOCK, 0.5f, 5);
      values.add(BlockTags.BARS, 0.5f, 5);
      values.add(BlockTags.CHAINS, 0.5f, 5);
      values.add(BlockFamilies.PRISMARINE, 0.3f, 5);
      values.add(BlockFamilies.PRISMARINE_BRICKS, 0.3f, 5);
      values.add(BlockFamilies.DARK_PRISMARINE, 0.3f, 5);
      values.add(BlockFamilies.PURPUR, 0.3f, 5);
      values.add(BlockFamilies.CUT_SANDSTONE, 0.1f, 5);
      values.add(BlockFamilies.SMOOTH_SANDSTONE, 0.1f, 5);
      values.add(BlockFamilies.CUT_RED_SANDSTONE, 0.1f, 5);
      values.add(BlockFamilies.SMOOTH_RED_SANDSTONE, 0.1f, 5);
      values.add(BlockFamilies.MUD_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.RESIN_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.NETHER_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.RED_NETHER_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.END_STONE_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.SULFUR_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.CINNABAR_BRICKS, 0.1f, 5);
      values.add(BlockFamilies.DEEPSLATE_TILES, 0.1f, 5);
      Blocks.CUT_COPPER.forEach(copper -> values.add(copper, 0.1f, 5));
      Blocks.CUT_COPPER_STAIRS.forEach(copper -> values.add(copper, 0.1f, 5));
      Blocks.CUT_COPPER_SLAB.forEach(copper -> values.add(copper, 0.1f, 5));
      values.add(Blocks.CALCITE, 0.1f, 5);

      // ugly
      values.add(Blocks.DIRT, -1, 20);
      values.add(Blocks.COARSE_DIRT, -1, 20);
      values.add(Blocks.MUD, -1, 20);
      values.add(Blocks.SCAFFOLDING, -1, 20);
      values.add(Blocks.ROOTED_DIRT, -1, 20);
      values.add(Blocks.BONE_BLOCK, -1, 20);
      for (Block coral : DEAD_CORALS)
         values.add(coral, -1, 20);
      values.add(Blocks.NETHERRACK, -2, 30);
      values.add(Blocks.SOUL_SAND, -2, 30);
      values.add(Blocks.SOUL_SOIL, -2, 30);
      values.add(Blocks.DEAD_BUSH, -2, 30);
      values.add(Blocks.LAVA, -2, 30);
      values.add(Blocks.MAGMA_BLOCK, -2, 30);
      values.add(Blocks.POTENT_SULFUR, -2, 30);
      values.add(Blocks.COBWEB, -5, 40);
      values.add(Blocks.TNT, -5, 40);
      values.add(Blocks.SCULK, -5, 40);
      values.add(Blocks.SCULK_VEIN, -5, 40);
      values.add(Blocks.SCULK_CATALYST, -5, 40);
      values.add(Blocks.SCULK_SHRIEKER, -5, 40);
      values.add(Blocks.SCULK_SENSOR, -5, 40);
      values.add(Blocks.CALIBRATED_SCULK_SENSOR, -5, 40);
      values.add(Blocks.SKELETON_SKULL, -5, 40);
      values.add(Blocks.SKELETON_WALL_SKULL, -5, 40);
      values.add(Blocks.WITHER_SKELETON_SKULL, -5, 40);
      values.add(Blocks.WITHER_SKELETON_WALL_SKULL, -5, 40);
      values.add(Blocks.ZOMBIE_HEAD, -5, 40);
      values.add(Blocks.ZOMBIE_WALL_HEAD, -5, 40);
      values.add(Blocks.CREEPER_HEAD, -5, 40);
      values.add(Blocks.CREEPER_WALL_HEAD, -5, 40);
      values.add(Blocks.PIGLIN_HEAD, -5, 40);
      values.add(Blocks.PIGLIN_WALL_HEAD, -5, 40);
      values.add(Blocks.SPAWNER, -5, 40);
      values.add(BlockTags.FIRE, -5, 40);
   }

   private static Item stainedGlass(DyeColor colour) {
      return BuiltInRegistries.ITEM
            .getValue(Identifier.withDefaultNamespace(colour.getSerializedName() + "_stained_glass"));
   }

   private record BeautyValueBuilder(Builder<BeautyValue, Block> builder) {

      private static final List<BlockFamily.Variant> FAMILY_VARIANTS =
            List.of(
                  BlockFamily.Variant.STAIRS,
                  BlockFamily.Variant.SLAB,
                  BlockFamily.Variant.WALL,
                  BlockFamily.Variant.PILLAR,
                  BlockFamily.Variant.BRICKS,
                  BlockFamily.Variant.CHISELED,
                  BlockFamily.Variant.CRACKED);

      void add(Block block, float value) {
         add(block, value, BeautyValue.UNCAPPED);
      }

      void add(Block block, float value, int maxContribution) {
         builder.add(block.builtInRegistryHolder(), new BeautyValue(value, maxContribution), false);
      }

      void add(TagKey<Block> tag, float value) {
         add(tag, value, BeautyValue.UNCAPPED);
      }

      void add(TagKey<Block> tag, float value, int maxContribution) {
         builder.add(tag, new BeautyValue(value, maxContribution), false);
      }

      void add(BlockFamily family, float value) {
         add(family, value, BeautyValue.UNCAPPED);
      }

      /** Adds the family's main block, and its stairs, slabs and so on. */
      void add(BlockFamily family, float value, int maxContribution) {
         add(family.getBaseBlock(), value, maxContribution);

         for (BlockFamily.Variant variant : FAMILY_VARIANTS) {
            Block block = family.get(variant);
            if (block != null)
               add(block, value, maxContribution);
         }
      }
   }

   private record MarketValueBuilder(Builder<MarketValue, Item> builder) {

      void add(Item item, int value) {
         add(item, value, 1);
      }

      void add(Item item, int value, int per) {
         builder.add(item.builtInRegistryHolder(), MarketValue.of(value, per), false);
      }

      void add(TagKey<Item> tag, int value) {
         add(tag, value, 1);
      }

      void add(TagKey<Item> tag, int value, int per) {
         builder.add(tag, MarketValue.of(value, per), false);
      }
   }
}
