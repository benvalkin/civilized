package com.uncreated.civilized.entity.data;

import org.jetbrains.annotations.Nullable;
import com.uncreated.civilized.entity.CivilizedVillager;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.phys.Vec3;

@Accessors(fluent = true)
public class VillagerHunger {
   public static final int EXHAUSTION_PER_FOOD_POINT = 4;
   public static final float WALK_DISTANCE_PER_EXHAUSTION_STEP = 2F;
   public static final float EXHAUSTION_PER_WALKING_STEP = 0.1f;
   public static final int HUNGRY_THRESHOLD = 15;
   public static final int VERY_HUNGRY_THRESHOLD = 10;
   public static final int MAX_HUNGER = 20;
   public static final float EXHAUSTION_PER_WORK_UNIT = 0.4f;
   /** Healing works the same way as the player's, see {@link net.minecraft.world.food.FoodData#tick} */
   private static final int SATURATED_HEAL_INTERVAL_TICKS = 10;
   private static final float SATURATION_PER_HEALTH = 6;
   private static final int HEAL_HUNGER_THRESHOLD = 18;
   private static final int HEAL_INTERVAL_TICKS = 80;
   private static final float EXHAUSTION_PER_HEAL = 6;

   private static final String FIELD_HUNGER = "hunger";
   private static final String FIELD_SATURATION = "saturation";
   private static final String FIELD_EXHAUSTION = "exhaustion";
   private static final String FIELD_HUNGRY_START_TIME = "hungry_start_time";
   private static final String FIELD_TICKS_SPENT_STARVING = "ticks_spent_starving";
   private final CivilizedVillager villager;
   @Nullable
   private Vec3 lastPos;
   @Getter
   @Setter
   private float exhaustion;
   /** Only counts while the villager is loaded. Server-side only. */
   @Getter
   private int ticksSpentStarving;
   private int ticksSinceHeal;

   public VillagerHunger(CivilizedVillager villager) {
      this.villager = villager;
   }

   public int saturation() {
      return villager.getEntityData().get(CivilizedVillager.SATURATION);
   }

   public int hunger() {
      return villager.getEntityData().get(CivilizedVillager.HUNGER);
   }

   public boolean isHungry() {
      return hunger() <= HUNGRY_THRESHOLD;
   }

   public boolean shouldEat() {
      return isHungry() || (isInjured() && hunger() < MAX_HUNGER);
   }

   private boolean isInjured() {
      return villager.getHealth() < villager.getMaxHealth();
   }

   public boolean isVeryHungry() {
      return hunger() <= VERY_HUNGRY_THRESHOLD;
   }

   public boolean isStarving() {
      return hunger() <= 0;
   }

   public long timeSpentHungry() {
      long hungryStartTime = villager.getEntityData().get(CivilizedVillager.HUNGRY_START_TIME);
      if (hungryStartTime == -1)
         return 0;
      return villager.level().getGameTime() - hungryStartTime;
   }

   public int daysSpentHungry() {
      return (int) (timeSpentHungry() / 24000);
   }

   public void save(CompoundTag tag) {
      tag.putInt(FIELD_HUNGER, hunger());
      tag.putInt(FIELD_SATURATION, saturation());
      tag.putFloat(FIELD_EXHAUSTION, exhaustion);
      tag.putLong(FIELD_HUNGRY_START_TIME, villager.getEntityData().get(CivilizedVillager.HUNGRY_START_TIME));
      tag.putInt(FIELD_TICKS_SPENT_STARVING, ticksSpentStarving);
   }

   public void load(CompoundTag tag) {
      if (!tag.contains(FIELD_HUNGER))
         return;

      villager.getEntityData().set(CivilizedVillager.HUNGER, tag.getIntOr(FIELD_HUNGER, 0));
      villager.getEntityData().set(CivilizedVillager.SATURATION, tag.getIntOr(FIELD_SATURATION, 0));
      exhaustion = tag.getFloatOr(FIELD_EXHAUSTION, 0F);
      villager.getEntityData().set(CivilizedVillager.HUNGRY_START_TIME, tag.getLongOr(FIELD_HUNGRY_START_TIME, 0L));
      ticksSpentStarving = tag.getIntOr(FIELD_TICKS_SPENT_STARVING, 0);
   }

   public void eat(FoodProperties food) {
      int hunger = Math.min(hunger() + food.nutrition(), MAX_HUNGER);
      int saturation = Math.min(saturation() + Math.round(food.saturation()), hunger);

      villager.getEntityData().set(CivilizedVillager.HUNGER, hunger);
      villager.getEntityData().set(CivilizedVillager.SATURATION, saturation);
   }

   public void addExhaustion(float exhaustionToAdd) {
      this.exhaustion += exhaustionToAdd;
   }

   public void serverTickHunger(long gameTime) {

      tickHealing();

      int hunger = villager.getEntityData().get(CivilizedVillager.HUNGER);
      int saturation = villager.getEntityData().get(CivilizedVillager.SATURATION);
      long hungryStartTime = villager.getEntityData().get(CivilizedVillager.HUNGRY_START_TIME);
      int oldhunger = hunger;
      int oldsaturation = saturation;

      if (lastPos == null)
         lastPos = villager.position();

      if (lastPos.distanceToSqr(villager.position()) >= WALK_DISTANCE_PER_EXHAUSTION_STEP
            * WALK_DISTANCE_PER_EXHAUSTION_STEP) {
         // POTENTIALLY BAD IMPLEMENTATION: this path also fires when the villager is nudged/teleported.
         lastPos = villager.position();
         exhaustion += EXHAUSTION_PER_WALKING_STEP;
      }

      if (exhaustion >= EXHAUSTION_PER_FOOD_POINT) {
         exhaustion = exhaustion - EXHAUSTION_PER_FOOD_POINT;

         // only decrease either saturation or hunger
         if (saturation > 0)
            saturation = saturation - 1;
         else
            hunger = Math.max(hunger - 1, 0);
      }

      if (isHungry()) {
         // POTENTIALLY BAD IMPLEMENTATION: game time different approach does not account for when the villager is
         // unloaded
         if (hungryStartTime == -1)
            villager.getEntityData().set(CivilizedVillager.HUNGRY_START_TIME, gameTime);
      } else if (hungryStartTime != -1) {
         villager.getEntityData().set(CivilizedVillager.HUNGRY_START_TIME, -1L);
      }

      ticksSpentStarving = hunger <= 0 ? ticksSpentStarving + 1 : 0;

      if (saturation != oldsaturation)
         villager.getEntityData().set(CivilizedVillager.SATURATION, saturation);
      if (hunger != oldhunger)
         villager.getEntityData().set(CivilizedVillager.HUNGER, hunger);
   }

   private void tickHealing() {
      // this method is mostly copy-pasted from vanilla player hunger-based healing

      boolean canHeal = villager.isAlive() && isInjured();
      /*
       * && villager.level() instanceof ServerLevel level &&
       * level.getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION);
       */
      if (!canHeal || hunger() < HEAL_HUNGER_THRESHOLD) {
         ticksSinceHeal = 0;
         return;
      }

      ticksSinceHeal++;
      if (hunger() >= MAX_HUNGER && saturation() > 0) {
         if (ticksSinceHeal < SATURATED_HEAL_INTERVAL_TICKS)
            return;

         float saturationUsed = Math.min(saturation(), SATURATION_PER_HEALTH);
         villager.heal(saturationUsed / SATURATION_PER_HEALTH);
         exhaustion += saturationUsed;
      } else {
         if (ticksSinceHeal < HEAL_INTERVAL_TICKS)
            return;

         villager.heal(1);
         exhaustion += EXHAUSTION_PER_HEAL;
      }
      ticksSinceHeal = 0;
   }
}
