package com.uncreated.civilized.entity.data.mood;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.ArrayList;
import java.util.List;

import com.uncreated.civilized.CivilizedMod;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.ChildMoodBuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.ExpectationsMoodBuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.HomeLevelMoodBuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.HomelessMoodDebuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.HungryMoodDebuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.InjuredMoodDebuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.PartnerMoodBuff;
import com.uncreated.civilized.entity.data.mood.modifiers.conditional.UnemployedMoodDebuff;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.IIntervalCheckMemory;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.VisitedChurchFactoryMemory;
import com.uncreated.civilized.entity.data.mood.modifiers.memory.VisitedTavernFactoryMemory;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

@EventBusSubscriber(modid = CivilizedMod.CIVILIZED_MOD_ID)
public class MoodModifiers {

   public static ResourceLocation createResourceKey(String modifierKey) {
      return ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, modifierKey);
   }

   @SubscribeEvent
   private static void registerRegistries(NewRegistryEvent event) {
      event.register(Conditional.REGISTRY);
      event.register(Memory.REGISTRY);
   }

   @SubscribeEvent
   private static void registerModifiers(RegisterEvent event) {
      event.register(
            Conditional.REGISTRY_KEY,
            registry -> Conditional.ALL
                  .forEach(modifier -> registry.register(createResourceKey(modifier.key()), modifier)));
      event.register(
            Memory.REGISTRY_KEY,
            registry -> Memory.ALL.forEach(memory -> registry.register(createResourceKey(memory.key()), memory)));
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
      public static final ConditionalMoodModifier EXPECTATIONS = register(new ExpectationsMoodBuff());
   }

   public static class Memory {
      public static final ResourceKey<Registry<MemoryMoodModifierFactory>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(createResourceKey("memory_mood_modifiers"));
      public static final Registry<MemoryMoodModifierFactory> REGISTRY = new RegistryBuilder<>(REGISTRY_KEY).create();

      private static final List<MemoryMoodModifierFactory> ALL = new ArrayList<>();

      public static final List<IIntervalCheckMemory> INTERVAL_CHECK_MEMORIES = new ArrayList<>();

      private static <T extends MemoryMoodModifierFactory> T register(T memory) {
         ALL.add(memory);

         if (memory instanceof IIntervalCheckMemory intervalCheckMemory)
            INTERVAL_CHECK_MEMORIES.add(intervalCheckMemory);

         return memory;
      }

      public static final MemoryMoodModifierFactory FINE_MEAL =
            register(
                  new MemoryMoodModifierFactory(
                        "fine_meal",
                        5,
                        Component.translatable("villager.mood.modifier.fine_meal"),
                        Component.translatable("villager.mood.modifier.fine_meal.description"),
                        0.5f));
      public static final MemoryMoodModifierFactory LAVISH_MEAL =
            register(
                  new MemoryMoodModifierFactory(
                        "lavish_meal",
                        12,
                        Component.translatable("villager.mood.modifier.lavish_meal"),
                        Component.translatable("villager.mood.modifier.lavish_meal.description"),
                        0.5f));
      public static final MemoryMoodModifierFactory VISITED_TOWN =
            register(
                  new MemoryMoodModifierFactory(
                        "visited_town",
                        3,
                        Component.translatable("villager.mood.modifier.visited_town"),
                        Component.translatable("villager.mood.modifier.visited_town.description"),
                        0.5f));
      public static final VisitedTavernFactoryMemory ENJOYED_TAVERN =
            register(
                  new VisitedTavernFactoryMemory(
                        "enjoyed_tavern",
                        8,
                        Component.translatable("villager.mood.modifier.enjoyed_tavern.decent"),
                        Component.translatable("villager.mood.modifier.enjoyed_tavern.decent.description"),
                        0.5f));

      public static final MemoryMoodModifierFactory ENTERTAINED_BY_TAVERN_KEEPER =
            register(
                  new MemoryMoodModifierFactory(
                        "entertained_by_tavern_keeper",
                        5,
                        Component.translatable("villager.mood.modifier.entertained_by_tavern_keeper"),
                        Component.translatable("villager.mood.modifier.entertained_by_tavern_keeper.description"),
                        0.5f));
      public static final VisitedChurchFactoryMemory VISITED_CHURCH =
            register(
                  new VisitedChurchFactoryMemory(
                        "visited_church",
                        5,
                        Component.translatable("villager.mood.modifier.visited_church"),
                        Component.translatable("villager.mood.modifier.visited_church.description"),
                        1));
      public static final MemoryMoodModifierFactory ATTENDED_FESTIVAL =
            register(
                  new MemoryMoodModifierFactory(
                        "attended_festival",
                        12,
                        Component.translatable("villager.mood.modifier.attended_festival"),
                        Component.translatable("villager.mood.modifier.attended_festival.description"),
                        3));
      public static final MemoryMoodModifierFactory PAID_TAXES =
            register(
                  new MemoryMoodModifierFactory(
                        "paid_taxes",
                        -6,
                        Component.translatable("villager.mood.modifier.paid_taxes.moderate"),
                        Component.translatable("villager.mood.modifier.paid_taxes.moderate.description"),
                        5));
      public static final MemoryMoodModifierFactory RECEIVED_CHARITY =
            register(
                  new MemoryMoodModifierFactory(
                        "received_charity",
                        10,
                        Component.translatable("villager.mood.modifier.received_charity"),
                        Component.translatable("villager.mood.modifier.received_charity.description"),
                        1));
      public static final MemoryMoodModifierFactory SLEPT_ON_GROUND =
            register(
                  new MemoryMoodModifierFactory(
                        "slept_on_ground",
                        -8,
                        Component.translatable("villager.mood.modifier.slept_on_ground"),
                        Component.translatable("villager.mood.modifier.slept_on_ground.description"),
                        1));
   }
}
