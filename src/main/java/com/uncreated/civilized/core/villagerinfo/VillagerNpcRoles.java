package com.uncreated.civilized.core.villagerinfo;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;
import static com.uncreated.civilized.core.dialogue.controller.DialogueController.always;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.uncreated.civilized.CivilizedMod;
import com.uncreated.civilized.core.dialogue.questline.advisor.AdvisorDialogue;
import com.uncreated.civilized.core.dialogue.questline.visitor.BeggarDialogue;
import com.uncreated.civilized.core.dialogue.questline.visitor.VagrantDialogue;
import com.uncreated.civilized.core.dialogue.questline.visitor.VisitorDialogue;
import com.uncreated.civilized.core.dialogue.questline.worker.CitizenDialogue;
import com.uncreated.civilized.core.recruitment.ImpressionRequirement;
import com.uncreated.civilized.core.villagerinfo.skills.factory.HighSkillFactory;
import com.uncreated.civilized.core.villagerinfo.skills.factory.HunterSkillFactory;
import com.uncreated.civilized.core.villagerinfo.skills.factory.MediumSkillFactory;
import com.uncreated.civilized.core.villagerinfo.skills.factory.ProfessionalSoldierSkillFactory;
import com.uncreated.civilized.core.villagerinfo.skills.factory.ProspectorSkillFactory;
import com.uncreated.civilized.core.villagerinfo.skills.factory.SocialiteSkillFactory;
import com.uncreated.civilized.entity.CitizenBehaviour;
import com.uncreated.civilized.entity.MerchantVisitorBehaviour;
import com.uncreated.civilized.entity.VisitorBehaviour;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

@EventBusSubscriber(modid = CivilizedMod.CIVILIZED_MOD_ID)
public class VillagerNpcRoles {

   private static final ResourceKey<Registry<VillagerNpcRole>> NPC_ROLES_KEY =
         ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, "villager_npc_roles"));
   private static final Registry<VillagerNpcRole> NPC_ROLES_INTERNAL = new RegistryBuilder<>(NPC_ROLES_KEY).create();

   public static final DeferredRegister<VillagerNpcRole> NPC_ROLES =
         DeferredRegister.create(NPC_ROLES_INTERNAL, CIVILIZED_MOD_ID);

   private static final List<VillagerNpcRole> ALL = new ArrayList<>();

   private static VillagerNpcRole declare(VillagerNpcRole role) {
      ALL.add(role);
      return role;
   }

   public static List<VillagerNpcRole> all() {
      return Collections.unmodifiableList(ALL);
   }

   public static ResourceLocation createResourceKey(String roleName) {
      return ResourceLocation.fromNamespaceAndPath(CIVILIZED_MOD_ID, roleName);
   }

   /** Falls back to {@link #NONE} for roles that no longer exist, e.g. ones a removed addon registered. */
   public static VillagerNpcRole getFromResourceLocation(ResourceLocation resourceLocation) {
      return Objects.requireNonNullElse(NPC_ROLES.getRegistry().get().getValue(resourceLocation), NONE);
   }

   @SubscribeEvent
   private static void registerRegistry(NewRegistryEvent event) {
      event.register(NPC_ROLES_INTERNAL);
   }

   @SubscribeEvent
   private static void registerTypes(RegisterEvent event) {
      event.register(NPC_ROLES_KEY, registry -> ALL.forEach(role -> registry.register(role.resourceLocation(), role)));
   }

   public static final String CLOTHING_SET_PEASANT = "peasant";
   public static final String CLOTHING_SET_PATRICIAN = "patrician";
   public static final String CLOTHING_SET_NOBLEMAN = "nobleman";
   public static final String CLOTHING_SET_LABOURER = "labourer";

   public static final VillagerNpcRole NONE = declare(VillagerNpcRole.builder(createResourceKey("none")).build());
   // settlement members
   public static final VillagerNpcRole CITIZEN =
         declare(
               VillagerNpcRole.builder(createResourceKey("citizen"))
                     .createRoleBehaviour(CitizenBehaviour::new)
                     .dialogue(always(CitizenDialogue.SCRIPT))
                     .build());
   public static final VillagerNpcRole ADVISOR =
         declare(
               VillagerNpcRole.builder(createResourceKey("advisor"))
                     .clothingSets(List.of("patrician"))
                     .dialogue(always(AdvisorDialogue.SCRIPT))
                     .build());
   // visitors
   public static final VillagerNpcRole TRAVELLER =
         declare(
               VillagerNpcRole.builder(createResourceKey("traveller"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .skillFactory(MediumSkillFactory::new)
                     .dialogue(always(VisitorDialogue.TRAVELLER))
                     .recruitTier(ImpressionRequirement.MID)
                     .build());
   public static final VillagerNpcRole SUITOR =
         declare(
               VillagerNpcRole.builder(createResourceKey("suitor"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .skillFactory(SocialiteSkillFactory::new)
                     .dialogue(always(VisitorDialogue.SUITOR))
                     .recruitTier(ImpressionRequirement.MID)
                     .genderedTitle(true)
                     .build());
   public static final VillagerNpcRole JOURNEYMAN =
         declare(
               VillagerNpcRole.builder(createResourceKey("journeyman"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .skillFactory(HighSkillFactory::new)
                     .dialogue(always(VisitorDialogue.JOURNEYMAN))
                     .recruitTier(ImpressionRequirement.HIGH)
                     .build());
   public static final VillagerNpcRole VETERAN =
         declare(
               VillagerNpcRole.builder(createResourceKey("veteran"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .skillFactory(ProfessionalSoldierSkillFactory::new)
                     .dialogue(always(VisitorDialogue.VETERAN))
                     .recruitTier(ImpressionRequirement.MID)
                     .build());
   public static final VillagerNpcRole PROSPECTOR =
         declare(
               VillagerNpcRole.builder(createResourceKey("prospector"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .skillFactory(ProspectorSkillFactory::new)
                     .dialogue(always(VisitorDialogue.PROSPECTOR))
                     .recruitTier(ImpressionRequirement.MID)
                     .build());
   public static final VillagerNpcRole HUNTER =
         declare(
               VillagerNpcRole.builder(createResourceKey("hunter"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .skillFactory(HunterSkillFactory::new)
                     .dialogue(always(VisitorDialogue.HUNTER))
                     .recruitTier(ImpressionRequirement.MID)
                     .build());
   public static final VillagerNpcRole WEALTHY_TRAVELLER =
         declare(
               VillagerNpcRole.builder(createResourceKey("wealthy_traveller"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .clothingSets(List.of(CLOTHING_SET_PATRICIAN))
                     .startingSocialClass(2)
                     .skillFactory(MediumSkillFactory::new)
                     .dialogue(always(VisitorDialogue.WEALTHY_TRAVELLER))
                     .recruitTier(ImpressionRequirement.HIGH)
                     .genderedTitle(true)
                     .build());
   public static final VillagerNpcRole ENVOY =
         declare(
               VillagerNpcRole.builder(createResourceKey("envoy"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .clothingSets(List.of(CLOTHING_SET_PATRICIAN))
                     .startingSocialClass(2)
                     .skillFactory(SocialiteSkillFactory::new)
                     .dialogue(always(VisitorDialogue.ENVOY))
                     .recruitTier(ImpressionRequirement.HIGH)
                     .build());
   public static final VillagerNpcRole VAGRANT =
         declare(
               VillagerNpcRole.builder(createResourceKey("vagrant"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .dialogue(always(VagrantDialogue.SCRIPT))
                     .recruitTier(ImpressionRequirement.LOW)
                     .build());
   public static final VillagerNpcRole BEGGAR =
         declare(
               VillagerNpcRole.builder(createResourceKey("beggar"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .dialogue(always(BeggarDialogue.SCRIPT))
                     .recruitTier(ImpressionRequirement.LOW)
                     .build());
   public static final VillagerNpcRole SCOUNDREL =
         declare(
               VillagerNpcRole.builder(createResourceKey("scoundrel"))
                     .createRoleBehaviour(VisitorBehaviour::new)
                     .build());
   public static final VillagerNpcRole THIEF =
         declare(
               VillagerNpcRole.builder(createResourceKey("thief")).createRoleBehaviour(VisitorBehaviour::new).build());
   public static final VillagerNpcRole MERCHANT =
         declare(
               VillagerNpcRole.builder(createResourceKey("merchant"))
                     .clothingSets(List.of(CLOTHING_SET_PATRICIAN, CLOTHING_SET_PEASANT))
                     .createRoleBehaviour(MerchantVisitorBehaviour::new)
                     .build());
   public static final VillagerNpcRole BANDIT =
         declare(
               VillagerNpcRole.builder(createResourceKey("bandit")).createRoleBehaviour(VisitorBehaviour::new).build());
}
