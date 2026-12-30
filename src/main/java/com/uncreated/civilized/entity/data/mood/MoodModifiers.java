package com.uncreated.civilized.entity.data.mood;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.ArrayList;
import java.util.List;

import com.uncreated.civilized.CivilizedMod;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.ChildMoodBuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.ExpectationsMoodBuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.HomeBeautyMoodBuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.HomeLevelMoodBuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.HomelessMoodDebuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.HungryMoodDebuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.InjuredMoodDebuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.PartnerMoodBuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.UnemployedMoodDebuff;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.AteMealMemoryFactory;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.AttendedSermonMemoryFactory;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.CounselledMemoryFactory;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.IAutoStartMemory;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.SimpleMoodMemoryFactory;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.SurroundingsMemoryFactory;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.VisitedChurchMemoryFactory;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.VisitedTavernMemoryFactory;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

@EventBusSubscriber(modid = CivilizedMod.CIVILIZED_MOD_ID)
public class MoodModifiers {

   public static Identifier createResourceKey(String modifierKey) {
      return Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, modifierKey);
   }

   @SubscribeEvent
   private static void registerRegistries(NewRegistryEvent event) {
      event.register(Conditional.REGISTRY);
   }

   @SubscribeEvent
   private static void registerModifiers(RegisterEvent event) {
      event.register(
            Conditional.REGISTRY_KEY,
            registry -> Conditional.ALL
                  .forEach(modifier -> registry.register(createResourceKey(modifier.key()), modifier)));
   }

   public static class Conditional {
      public static final ResourceKey<Registry<ConditionalMoodModifier>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(createResourceKey("conditional_mood_modifiers"));
      public static final Registry<ConditionalMoodModifier> REGISTRY = new RegistryBuilder<>(REGISTRY_KEY).create();

      private static final List<ConditionalMoodModifier> ALL = new ArrayList<>();

      private static ConditionalMoodModifier register(ConditionalMoodModifier modifier) {
         ALL.add(modifier);
         return modifier;
      }

      public static final ConditionalMoodModifier HUNGRY = register(new HungryMoodDebuff());
      public static final ConditionalMoodModifier INJURED = register(new InjuredMoodDebuff());
      public static final ConditionalMoodModifier UNEMPLOYED = register(new UnemployedMoodDebuff());
      public static final ConditionalMoodModifier PARTNER = register(new PartnerMoodBuff());
      public static final ConditionalMoodModifier CHILD = register(new ChildMoodBuff());
      public static final ConditionalMoodModifier HOMELESS = register(new HomelessMoodDebuff());
      public static final ConditionalMoodModifier HOME_LEVEL = register(new HomeLevelMoodBuff());
      public static final ConditionalMoodModifier HOME_BEAUTY = register(new HomeBeautyMoodBuff());
      public static final ConditionalMoodModifier EXPECTATIONS = register(new ExpectationsMoodBuff());
   }

   /**
    * The kinds of memories villagers can have. These only create memories, and a villager's active memories are saved
    * in full, so nothing here needs to be registered.
    */
   public static class Memory {
      public static final AteMealMemoryFactory ATE_MEAL = new AteMealMemoryFactory();
      public static final SimpleMoodMemoryFactory VISITED_TOWN =
            new SimpleMoodMemoryFactory(
                  "visited_town",
                  new CreateMemoryParams(
                        3,
                        0.5f,
                        Component.translatable("villager.mood.modifier.visited_town"),
                        Component.translatable("villager.mood.modifier.visited_town.description")));
      public static final VisitedTavernMemoryFactory ENJOYED_TAVERN = new VisitedTavernMemoryFactory();
      public static final MemoryMoodModifierFactory ENTERTAINED_BY_TAVERN_KEEPER =
            new MemoryMoodModifierFactory("entertained_by_tavern_keeper");
      public static final VisitedChurchMemoryFactory VISITED_CHURCH = new VisitedChurchMemoryFactory();
      public static final AttendedSermonMemoryFactory ATTENDED_SERMON = new AttendedSermonMemoryFactory();
      public static final CounselledMemoryFactory COUNSELLED = new CounselledMemoryFactory();
      public static final SimpleMoodMemoryFactory GOT_MARRIED =
            new SimpleMoodMemoryFactory(
                  "got_married",
                  new CreateMemoryParams(
                        10,
                        8,
                        Component.translatable("villager.mood.modifier.got_married"),
                        Component.translatable("villager.mood.modifier.got_married.description")));
      public static final SimpleMoodMemoryFactory ATTENDED_WEDDING =
            new SimpleMoodMemoryFactory(
                  "attended_wedding",
                  new CreateMemoryParams(
                        7,
                        3,
                        Component.translatable("villager.mood.modifier.attended_wedding"),
                        Component.translatable("villager.mood.modifier.attended_wedding.description")));
      public static final SimpleMoodMemoryFactory ATTENDED_FESTIVAL =
            new SimpleMoodMemoryFactory(
                  "attended_festival",
                  new CreateMemoryParams(
                        12,
                        3,
                        Component.translatable("villager.mood.modifier.attended_festival"),
                        Component.translatable("villager.mood.modifier.attended_festival.description")));
      public static final SurroundingsMemoryFactory SURROUNDINGS = new SurroundingsMemoryFactory();
      public static final MemoryMoodModifierFactory PAID_TAXES = new MemoryMoodModifierFactory("paid_taxes");
      public static final SimpleMoodMemoryFactory RECEIVED_CHARITY =
            new SimpleMoodMemoryFactory(
                  "received_charity",
                  new CreateMemoryParams(
                        10,
                        1,
                        Component.translatable("villager.mood.modifier.received_charity"),
                        Component.translatable("villager.mood.modifier.received_charity.description")));
      public static final SimpleMoodMemoryFactory SLEPT_ON_GROUND =
            new SimpleMoodMemoryFactory(
                  "slept_on_ground",
                  new CreateMemoryParams(
                        -8,
                        1,
                        Component.translatable("villager.mood.modifier.slept_on_ground"),
                        Component.translatable("villager.mood.modifier.slept_on_ground.description")));

      /** Memories that start by themselves automatically, checked on an interval loop. */
      public static final List<IAutoStartMemory> INTERVAL_CHECK_MEMORIES =
            List.of(ENJOYED_TAVERN, VISITED_CHURCH, SURROUNDINGS);
   }
}
