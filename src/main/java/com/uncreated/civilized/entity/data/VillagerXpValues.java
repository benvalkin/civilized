package com.uncreated.civilized.entity.data;

import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;

public class VillagerXpValues {
   private VillagerXpValues() {

   }

   // soldier
   public static final int XP_PER_HIT = 15;
   public static final int XP_PER_KILL = 80;
   public static final int GUARD_DUTY_XP_PER_DAY = 60;
   public static final float GUARD_DUTY_XP_PER_TICK =
         GUARD_DUTY_XP_PER_DAY / (float) WorkShift.STANDARD_WORKSHIFT_DURATION_TICKS;

   // social
   public static final int XP_PER_FLIRT = 100;
   public static final int XP_PER_HOSTED_CONVERSATION = 80;

   // miner/stonecutter
    public static final int XP_MINE_STONE = 15;
    public static final int XP_MINE_ORE = 30;
    // lumberjack
    public static final int XP_CHOP_WOOD = 15;
    // farmer
    public static final int XP_HARVEST_CROP = 30;
    public static final int XP_REPLANT_CROP_OR_SAPLING = 30;
    // beekeeper
    public static final int XP_HARVEST_HONEY = 60;
    // rancher
    public static final int XP_BREED_ANIMALS = 50;
    public static final int XP_SHEAR_SHEEP = 20;
    public static final int XP_MILK_COW = 20;
    public static final int XP_SLAUGHTER_ANIMAL = 20;
    // fisherman
    public static final int XP_FISH = 50;
    // artisan
    public static final int XP_CRAFT_ITEM = 30;
    public static final int XP_SMELT_ITEM = 30;
    public static final int XP_SMITH_TOOL = 100;
}
