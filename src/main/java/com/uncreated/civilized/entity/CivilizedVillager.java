package com.uncreated.civilized.entity;

import static com.uncreated.civilized.entity.behaviour.CivilizedVillagerActivities.*;
import static com.uncreated.civilized.entity.behaviour.worker.CombatActivities.getCombatPackage;
import static com.uncreated.civilized.entity.behaviour.worker.WorkActivities.getWorkPackage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.defense.CombatTarget;
import com.uncreated.civilized.core.settlement.defense.ICombatCommand;
import com.uncreated.civilized.core.settlement.defense.SettlementDefenseHighCommand;
import com.uncreated.civilized.core.settlement.defense.TargetRequestResult;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlements;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.settlement.festival.Festival;
import com.uncreated.civilized.core.settlement.permission.ServerSettlementPermissionStore;
import com.uncreated.civilized.core.trading.CurrencyStock;
import com.uncreated.civilized.core.trading.TradeItem;
import com.uncreated.civilized.core.trading.TradingScreenOpener;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerNpcRole;
import com.uncreated.civilized.core.villagerinfo.VillagerNpcRoles;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.core.villagerinfo.skills.SkillEffects;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import com.uncreated.civilized.entity.behaviour.BehaviourState;
import com.uncreated.civilized.entity.behaviour.IdleBehaviourControl;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.StatefulBehaviourControl;
import com.uncreated.civilized.entity.behaviour.social.Conversation;
import com.uncreated.civilized.entity.behaviour.worker.soldier.ArrowLineOfFire;
import com.uncreated.civilized.entity.control.CivilizedVillagerLookControl;
import com.uncreated.civilized.entity.data.VillagerHunger;
import com.uncreated.civilized.entity.data.VillagerXpCollector;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;
import com.uncreated.civilized.entity.data.mood.VillagerMood;
import com.uncreated.civilized.entity.equipment.VillagerEquipment;
import com.uncreated.civilized.entity.equipment.VillagerInventoryType;
import com.uncreated.civilized.entity.pathfinding.VillagerGroundPathNavigation;
import com.uncreated.civilized.entity.sensor.CivilizedVillagerEnemySensor;
import com.uncreated.civilized.entity.stats.ClothingTextureRegistry;
import com.uncreated.civilized.entity.stats.EyeTextureRegistry;
import com.uncreated.civilized.entity.stats.HairTextureRegistry;
import com.uncreated.civilized.entity.stats.SkinTextureRegistry;
import com.uncreated.civilized.mixins.AbstractArrowAccessor;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;
import com.uncreated.civilized.ui.menu.villager.VillagerMenu;
import com.uncreated.civilized.ui.menu.villager.VillagerScreenOpener;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.network.PacketDistributor;

@Log4j2
public class CivilizedVillager extends AgeableMob
      implements InventoryCarrier, IEntityWithComplexSpawn, RangedAttackMob {

   private final Logger LOGGER = LogUtils.getLogger();

   public static final String FIELD_VILLAGER_ID = "villager_id";
   public static final String FIELD_ROUTED = "routed";
   /** Gives us everything saved for a villager as a tag, as most of our data is still read from one. */
   private static final MapCodec<CompoundTag> ALL_SAVE_DATA = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);
   /** Undrafted villagers keep fleeing until their attacker is dead or at least this far away. */
   private static final double SAFE_DISTANCE_FROM_ATTACKER = 32;

   @Getter
   private UUID villagerId;

   @Getter
   private VillagerInfo info;

   @Getter
   private VillagerHunger hunger;

   @Getter
   private final VillagerMood mood;

   @Getter
   private final VillagerXpCollector skillTraining;

   @Getter
   @Setter
   private WorkShift workShift;

   @Getter
   private VillagerRoleBehaviour roleBehaviour;
   /** The role {@link #roleBehaviour} belongs to. */
   private VillagerNpcRole role;

   /**
    * Each activity's {@link StatefulBehaviourControl}, for the activities that have one. Other villagers use the idle
    * one to invite this villager into conversations.
    */
   private final Map<Activity, StatefulBehaviourControl<?>> behaviourControls = new HashMap<>();

   public boolean tryJoinConversation(Conversation conversation) {
      if (!isAlive() || isSleeping())
         return false;

      // whichever activity the villager is doing, e.g. idling or attending a festival, as long as it's free to talk
      StatefulBehaviourControl<?> idleBehaviourControl = getCurrentBehaviourControl().orElse(null);
      if (idleBehaviourControl == null || !idleBehaviourControl.isRunningIdleTask())
         return false;

      BehaviourState conversationBehaviourState = conversation.getConversationBehaviourState();

      if (!idleBehaviourControl.hasTask(conversationBehaviourState))
         return false;

      boolean alreadyTalking =
            getBrain().getMemory(AIRegistry.MM_CONVERSATION.get()).filter(c -> !c.isEnded()).isPresent();
      if (alreadyTalking || !conversation.join(this))
         return false;

      getBrain().setMemory(AIRegistry.MM_CONVERSATION.get(), conversation);
      idleBehaviourControl.queueImmediately(conversationBehaviourState);
      return true;
   }

   private final SimpleContainer workInputInventory = new SimpleContainer(8);
   private final SimpleContainer workOutputInventory = new SimpleContainer(8);
   private final SimpleContainer logisticsInventory = new SimpleContainer(8);
   @Getter
   private final VillagerEquipment equipment = new VillagerEquipment(this);

   @Getter
   private final RandomSource arbitraryRandom;

   public CivilizedVillager(EntityType<? extends AgeableMob> entityType, Level level) {
      super(entityType, level);
      this.lookControl = new CivilizedVillagerLookControl(this);
      ((VillagerGroundPathNavigation) this.getNavigation()).setCanOpenDoors(true);
      this.getNavigation().setCanFloat(true);
      this.getNavigation().setRequiredPathLength(48.0F);
      // this.setCanPickUpLoot(true);
      this.arbitraryRandom = RandomSource.create();
      this.setPersistenceRequired(); // prevent auto-despawning
      this.hunger = new VillagerHunger(this);
      this.mood = new VillagerMood(this);
      this.skillTraining = new VillagerXpCollector(this);
      this.workShift = WorkShift.UNEMPLOYED;
      // above 1 always drops equipment intact, not only when killed by a player
      for (EquipmentSlot slot : EquipmentSlot.VALUES)
         this.setDropChance(slot, 2.0F);
   }

   public void initBrandNewVillager() {
      info = ServerVillagerStore.INSTANCE.createNewVillager(this);
      ServerVillagerStore.INSTANCE.replicateChange(info, StoreOperation.ADD_OR_OVERWRITE);
      ServerVillagerStore.INSTANCE.setDirty();
      villagerId = info.getVillagerId();
   }

   /**
    * Whether this villager carries on a villager that already exists, even though it wasn't loaded from disk.
    * Typically, this occurs when the villager changes dimension, e.g. walks through a nether portal. The villager is
    * copied into a brand new entity, save data and all, which joins the new level as if it were brand new.
    */
   public boolean continuesExistingVillager() {
      if (villagerId == null || ServerVillagerStore.INSTANCE.find(villagerId).isEmpty())
         return false;

      // a copy of a villager that's still around, e.g. one summoned with its save data, is a new villager. The one
      // that changed dimension has already been removed by now
      return LoadedVillagers.find(villagerId).filter(other -> other != this && !other.isRemoved()).isEmpty();
   }

   /**
    * Makes this entity carry on a villager whose info is already in the store, rather than becoming a brand new one.
    * Must be called before the entity joins the level.
    */
   public void continueVillager(UUID villagerId) {
      this.villagerId = villagerId;
   }

   public void initVillagerFromSave() {

      Optional<VillagerInfo> fromSave = ServerVillagerStore.INSTANCE.find(villagerId);
      if (fromSave.isEmpty()) {
         LOGGER.error("Encountered villager entity with no recorded VillagerInfo. This entity will be deleted.");
         info = ServerVillagerStore.INSTANCE.createNewVillager(this);
         depart();
         return;
      }

      info = fromSave.get();
   }

   public void changeNpcRole(VillagerNpcRole role) {
      info.setNpcRole(role);
      // a visitor that joins the settlement is no longer visiting it
      if (role.is(VillagerNpcRoles.CITIZEN))
         info.setVisitingSettlementId(null);
      ensureRoleBehaviourMatchesRole();
   }

   private void ensureRoleBehaviourMatchesRole() {
      if (roleBehaviour != null && role.is(info.getNpcRole()))
         return;

      role = info.getNpcRole();
      roleBehaviour = role.createRoleBehaviour().apply(this);
   }

   @Nullable // gets around `roleBehaviour` being null when saved data is read
   private CompoundTag pendingRoleBehaviourSaveTag;

   public void serverFinalizeSpawn() {

      ensureRoleBehaviourMatchesRole();
      if (pendingRoleBehaviourSaveTag != null) {
         roleBehaviour.readAdditionalSaveData(pendingRoleBehaviourSaveTag);
         pendingRoleBehaviourSaveTag = null;
      }

      updateIsBaby();
      refreshBrain((ServerLevel) level());

      if (routedOnLoad) {
         routedOnLoad = false;
         rout();
      }
   }

   public RandomSource perLifetimeRandom() {
      return info.perLifetimeRandom();
   }

   public RandomSource perLifetimeRandom(int consumeCount) {
      return info.perLifetimeRandom(consumeCount);
   }

   @Override
   public void addAdditionalSaveData(ValueOutput output) {
      super.addAdditionalSaveData(output);

      CompoundTag compound = new CompoundTag();
      compound.store(FIELD_VILLAGER_ID, UUIDUtil.CODEC, villagerId);
      compound.putBoolean(FIELD_ROUTED, isRouted());
      CompoundTag roleBehaviourTag = new CompoundTag();
      roleBehaviour.addAdditionalSaveData(roleBehaviourTag);
      compound.put(VillagerRoleBehaviour.FIELD_ROLE_BEHAVIOUR_STATE, roleBehaviourTag);
      hunger.save(compound);
      mood.save(compound);
      equipment.save(compound, this.registryAccess());
      output.store(compound);
      writeInventoryToTag(output);
   }

   @Override
   protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
      // we clear the shownInMainHandItem (and thus the current main hand item) on death if it's equippedto prevent it
      // from dropping.
      // This is the defining characteristic that makes shownInMainHand actually behave like a fake display item
      equipment.stopShowingInMainHand();
      super.dropCustomDeathLoot(level, damageSource, recentlyHit);
   }

   @Override
   public void readAdditionalSaveData(ValueInput input) {
      super.readAdditionalSaveData(input);
      CompoundTag compound = input.read(ALL_SAVE_DATA).orElseGet(CompoundTag::new);

      // when spawning a new villager, readAdditionalSaveData will still run, but the NBT data won't have our fields
      // yet, so we need to check
      if (compound.contains(FIELD_VILLAGER_ID)) {
         villagerId = compound.read(FIELD_VILLAGER_ID, UUIDUtil.CODEC).orElseThrow();
      }

      // the brain's activities aren't set up yet, so routing is restored once it is (see serverFinalizeSpawn)
      routedOnLoad = compound.getBooleanOr(FIELD_ROUTED, false);
      if (compound.contains(VillagerRoleBehaviour.FIELD_ROLE_BEHAVIOUR_STATE))
         pendingRoleBehaviourSaveTag = compound.getCompoundOrEmpty(VillagerRoleBehaviour.FIELD_ROLE_BEHAVIOUR_STATE);
      hunger.load(compound);
      mood.load(compound);

      readInventoryFromTag(input);

      equipment.load(compound, this.registryAccess());
   }

   @Override
   public void writeSpawnData(RegistryFriendlyByteBuf buf) {
      info.encode(buf);
      CompoundTag roleBehaviourTag = new CompoundTag();
      roleBehaviour.addAdditionalSaveData(roleBehaviourTag);
      buf.writeNbt(roleBehaviourTag);
   }

   @Override
   public void readInventoryFromTag(ValueInput input) {
      input.list("Inventory", ItemStack.CODEC).ifPresent(workOutputInventory::fromItemList);
      input.list("WorkInput", ItemStack.CODEC).ifPresent(workInputInventory::fromItemList);
      input.list("Logistics", ItemStack.CODEC).ifPresent(logisticsInventory::fromItemList);
   }

   @Override
   public void writeInventoryToTag(ValueOutput output) {
      workOutputInventory.storeAsItemList(output.list("Inventory", ItemStack.CODEC));
      workInputInventory.storeAsItemList(output.list("WorkInput", ItemStack.CODEC));
      logisticsInventory.storeAsItemList(output.list("Logistics", ItemStack.CODEC));
   }

   @Getter
   private Identifier skin = SkinTextureRegistry.FALLBACK;
   @Getter
   private Identifier hair = SkinTextureRegistry.FALLBACK;
   @Getter
   private Identifier eyes = EyeTextureRegistry.FALLBACK;
   @Getter
   private Identifier clothing = ClothingTextureRegistry.FALLBACK;

   @Override
   public void readSpawnData(RegistryFriendlyByteBuf buf) {
      info = ClientVillagerStore.INSTANCE.addFromServer(VillagerInfo.decode(buf));
      ensureRoleBehaviourMatchesRole();
      CompoundTag roleBehaviourTag = buf.readNbt();
      if (roleBehaviourTag != null)
         roleBehaviour.readAdditionalSaveData(roleBehaviourTag);
      ClientVillagerStore.INSTANCE.addFromServer(info);
      villagerId = info.getVillagerId();
      updateSkin();
      updateClothing();
   }

   public void updateSkin() {
      skin = SkinTextureRegistry.getRandomSkin(perLifetimeRandom(1), "default", info.getGender()).getValue();
      eyes = EyeTextureRegistry.getRandomEyes(perLifetimeRandom(2), "default", info.getGender()).getValue();
      hair = HairTextureRegistry.getRandomSkin(perLifetimeRandom(3), "default", info.getGender()).getValue();
   }

   public void updateClothing() {
      // the occupation's clothing sets take over from the role's, e.g. a worker dresses for its job
      List<String> clothingSets = info.getOccupation().clothingSets();
      if (clothingSets.isEmpty())
         clothingSets = info.getNpcRole().clothingSets();

      clothing =
            ClothingTextureRegistry.getRandomClothingTexture(
                  perLifetimeRandom(4),
                  ClothingTextureRegistry.DEFAULT_CULTURE,
                  clothingSets,
                  info.getGender());
   }

   @Override
   public @NotNull SimpleContainer getInventory() {
      return workOutputInventory;
   }

   public @NotNull SimpleContainer getWorkInputInventory() {
      return workInputInventory;
   }

   public @NotNull SimpleContainer getWorkOutputInventory() {
      return workOutputInventory;
   }

   public @NotNull SimpleContainer getLogisticsInventory() {
      return logisticsInventory;
   }

   public @NotNull SimpleContainer getInventory(VillagerInventoryType inventoryType) {
      return switch (inventoryType) {
      case WORK_TASK -> workInputInventory;
      case WORK_OUTPUT -> workOutputInventory;
      case LOGISTICS -> logisticsInventory;
      };
   }

   @Override
   public @Nullable AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
      return null;
   }

   @Override
   public HumanoidArm getMainArm() {
      return this.isLeftHanded() ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
   }

   @Override
   public InteractionResult mobInteract(Player player, InteractionHand hand) {

      if (isSleeping())
         return InteractionResult.FAIL;

      if (isSpeakingToPlayer()) {
         if (player instanceof ServerPlayer serverPlayer) {
            Player speakingTo = getBrain().getMemory(AIRegistry.MM_DIALOGUE_TARGET.get()).orElse(null);
            if (speakingTo != null && speakingTo != player) {
               serverPlayer.sendOverlayMessage(
                     Component.translatable("message.villager.speaking_to_other_player", getInfo().getFirstName()));
            }
         }
         return InteractionResult.FAIL;
      }

      if (roleBehaviour instanceof IMerchantBehaviour merchantBehaviour) {
         if (player instanceof ServerPlayer serverPlayer) {
            List<TradeItem> tradeItems = merchantBehaviour.getTradeItems();
            CurrencyStock availableCurrency = merchantBehaviour.getAvailableCurrency();
            TradingScreenOpener.open(serverPlayer, this, tradeItems, availableCurrency);

            this.goSpeakToPlayer(player);
         }

         return InteractionResult.SUCCESS;
      }

      if (player instanceof ServerPlayer serverPlayer)
         VillagerScreenOpener.open(serverPlayer, this, hand);
      return InteractionResult.SUCCESS;
   }

   @Override
   protected PathNavigation createNavigation(Level level) {
      return new VillagerGroundPathNavigation(this, level);
   }

   @Override
   public Brain<CivilizedVillager> getBrain() {
      return (Brain<CivilizedVillager>) super.getBrain();
   }

   /**
    * Any memory that a villager's behaviours use must be listed here, unless one of the sensors provides it. Setting an
    * unlisted memory silently does nothing, and reading one throws an exception.
    */
   private static Brain.Provider<CivilizedVillager> brainProvider() {
      return Brain.provider(
            List.of(
                  AIRegistry.MM_CROP_FIELD_CENTER.get(),
                  AIRegistry.MM_VILLAGER_WORKTIME_OCCUPATION.get(),
                  AIRegistry.MM_DIALOGUE_TARGET.get(),
                  AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(),
                  AIRegistry.MM_DROP_OFF_ITEMS_INSTRUCTION.get(),
                  AIRegistry.MM_CONVERSATION.get(),
                  AIRegistry.MM_LINGERING_AT_BUILDING.get(),
                  MemoryModuleType.JOB_SITE,
                  MemoryModuleType.HOME,
                  MemoryModuleType.PATH,
                  MemoryModuleType.WALK_TARGET,
                  MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
                  MemoryModuleType.LOOK_TARGET,
                  MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                  MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                  MemoryModuleType.NEAREST_PLAYERS,
                  MemoryModuleType.NEAREST_VISIBLE_PLAYER,
                  MemoryModuleType.DOORS_TO_CLOSE,
                  MemoryModuleType.HURT_BY,
                  MemoryModuleType.HURT_BY_ENTITY,
                  MemoryModuleType.INTERACTION_TARGET),
            List.of(
                  SensorType.NEAREST_LIVING_ENTITIES,
                  SensorType.NEAREST_PLAYERS,
                  SensorType.NEAREST_ITEMS,
                  SensorType.NEAREST_BED,
                  SensorType.HURT_BY,
                  AIRegistry.CIVILIZED_VILLAGER_SENSOR.get()),
            // activities depend on the villager's info, so they're added later by registerBrainGoals
            villager -> List.of());
   }

   // TECHDEBT: since this is called in constructor, registerBrainGoals cannot be called here because it depends on
   // villagerInfo. Not sure if this a problem
   @Override
   protected Brain<CivilizedVillager> makeBrain(Brain.Packed savedMemories) {
      return brainProvider().makeBrain(this, savedMemories);
   }

   private void registerBrainGoals(Brain<CivilizedVillager> brain) {
      behaviourControls.clear();

      brain.addActivity(Activity.CORE, getCorePackage(0.33f), Set.of(), Set.of());
      if (!info.getOccupation().is(VillagerOccupations.UNEMPLOYED)) {
         brain.addActivity(
               Activity.WORK,
               registerStatefulControls(Activity.WORK, getWorkPackage(info.getOccupation())),
               Set.of(Pair.of(AIRegistry.MM_VILLAGER_WORKTIME_OCCUPATION.get(), MemoryStatus.VALUE_PRESENT)),
               Set.of());

         if (info.getOccupation().is(VillagerOccupations.SOLDIER)) {
            brain.addActivity(
                  AIRegistry.A_DRAFTED.get(),
                  registerStatefulControls(AIRegistry.A_DRAFTED.get(), getCombatPackage()),
                  Set.of(),
                  Set.of());
         }
      }
      brain.addActivity(
            Activity.REST,
            getRestPackage(0.4F),
            Set.of(Pair.of(MemoryModuleType.HOME, MemoryStatus.VALUE_PRESENT)),
            Set.of());
      brain.addActivity(
            AIRegistry.A_SPEAK_TO_PLAYER.get(),
            getSpeakToPlayerPackage(),
            Set.of(Pair.of(AIRegistry.MM_DIALOGUE_TARGET.get(), MemoryStatus.VALUE_PRESENT)),
            Set.of(AIRegistry.MM_DIALOGUE_TARGET.get()));
      brain.addActivity(Activity.PANIC, getPanicPackage(0.7f), Set.of(), Set.of());
      brain.addActivity(
            AIRegistry.A_STRIKE.get(),
            registerStatefulControls(AIRegistry.A_STRIKE.get(), getStrikePackage(createStrikeBehaviourControl(0.25f))),
            Set.of(),
            Set.of());
      IdleBehaviourControl festivalBehaviourControl;
      if (info.getNpcRole().is(VillagerNpcRoles.SUITOR))
         festivalBehaviourControl = createFestivalVisitorBehaviourControl(0.25f);
      else
         festivalBehaviourControl = createFestivalBehaviourControl(0.25f);
      brain.addActivity(
            AIRegistry.A_ATTENDING_FESTIVAL.get(),
            registerStatefulControls(AIRegistry.A_ATTENDING_FESTIVAL.get(), getIdlePackage(festivalBehaviourControl)),
            Set.of(),
            Set.of());
      brain.addActivity(
            AIRegistry.A_ATTENDING_CHURCH.get(),
            registerStatefulControls(
                  AIRegistry.A_ATTENDING_CHURCH.get(),
                  getChurchPackage(createChurchBehaviourControl(0.25f))),
            Set.of(),
            Set.of());
      IdleBehaviourControl idleBehaviourControl;
      if (info.getNpcRole().is(VillagerNpcRoles.SUITOR))
         idleBehaviourControl = createStandardVisitorBehaviourControl(0.25f);
      else
         idleBehaviourControl = createIdleBehaviourControl(0.25f);
      // a villager whose idle time ends (e.g. it's time to work) drops out of any conversation it was invited to, which
      // its partner notices, and stops lingering at whichever building it was visiting
      brain.addActivity(
            Activity.IDLE,
            registerStatefulControls(Activity.IDLE, getIdlePackage(idleBehaviourControl)),
            Set.of(),
            Set.of(AIRegistry.MM_CONVERSATION.get(), AIRegistry.MM_LINGERING_AT_BUILDING.get()));

      brain.setCoreActivities(ImmutableSet.of(Activity.CORE));
      brain.setDefaultActivity(Activity.IDLE);
      brain.setActiveActivityIfPossible(Activity.IDLE);
   }

   private void updateActivityDescription() {
      Component activityDescription;
      Optional<StatefulBehaviourControl<?>> stateful = getCurrentBehaviourControl();
      if (stateful.isPresent()) {
         activityDescription = stateful.get().currentBehaviourDescription();
      } else {
         Optional<Activity> activeNonCoreActivity = brain.getActiveNonCoreActivity();
         activityDescription =
               activeNonCoreActivity.map(
                     activity -> Component
                           .translatableWithFallback("villager.activity." + activity.getName() + ".description", ""))
                     .orElseGet(Component::empty);
      }

      Component currentDescription = getEntityData().get(ACTIVITY_DESCRIPTION);
      if (!currentDescription.equals(activityDescription)) {
         // description is synced to the client
         getEntityData().set(ACTIVITY_DESCRIPTION, activityDescription);
      }
   }

   private <L extends List<? extends Pair<Integer, ?>>> L registerStatefulControls(Activity activity, L behaviours) {
      for (Pair<Integer, ?> behaviour : behaviours) {
         if (behaviour.getSecond() instanceof StatefulBehaviourControl<?> control)
            behaviourControls.put(activity, control);
      }
      return behaviours;
   }

   /**
    * The behavior control of the villager's current activity, if the current activity uses a
    * {@link StatefulBehaviourControl}.
    */
   public Optional<StatefulBehaviourControl<?>> getCurrentBehaviourControl() {
      return getBrain().getActiveNonCoreActivity().map(behaviourControls::get);
   }

   public static final EntityDataAccessor<Byte> FLOOR_SLEEPING_DIRECTION =
         SynchedEntityData.defineId(CivilizedVillager.class, EntityDataSerializers.BYTE);
   private static final byte NOT_SLEEPING_ON_FLOOR = -1;

   public boolean isSleepingOnFloor() {
      return getFloorSleepingDirection() != null;
   }

   public @Nullable Direction getFloorSleepingDirection() {
      byte direction = getEntityData().get(FLOOR_SLEEPING_DIRECTION);
      return direction == NOT_SLEEPING_ON_FLOOR ? null : Direction.from2DDataValue(direction);
   }

   /**
    * @param pos
    *           where the villager's head lies
    * @param headDirection
    *           the direction from the villager's feet to its head, so its body takes up {@code pos} and the block
    *           behind it, just like a bed
    */
   public void sleepOnFloor(BlockPos pos, Direction headDirection) {
      getEntityData().set(FLOOR_SLEEPING_DIRECTION, (byte) headDirection.get2DDataValue());
      startSleeping(pos);
      // startSleeping raises the villager up to where a mattress would be
      setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
   }

   @Override
   public void stopSleeping() {
      if (isSleepingOnFloor() && !level().isClientSide())
         getMood().addMemory(MoodModifiers.Memory.SLEPT_ON_GROUND);

      super.stopSleeping();
      getEntityData().set(FLOOR_SLEEPING_DIRECTION, NOT_SLEEPING_ON_FLOOR);
   }

   public void refreshBrain(ServerLevel serverLevel) {
      boolean wasRouted = isRouted();

      Brain<CivilizedVillager> oldBrain = this.getBrain();
      oldBrain.stopAll(serverLevel, this);
      this.brain = copyWithoutBehaviours(oldBrain);
      this.registerBrainGoals(this.getBrain());

      // registering the goals resets the brain to its default activity, so routing has to be restored
      if (wasRouted)
         rout();
   }

   /**
    * Vanilla's {@link Brain#pack} only keeps memories that can be saved to disk, so the villager would forget its
    * occupation, conversation, hauling instructions and so on.
    */
   private Brain<CivilizedVillager> copyWithoutBehaviours(Brain<CivilizedVillager> oldBrain) {
      // TODO: as of 26.1 we should probably start migrating to persistent memories. This will also allow us to use
      // Bran.pack() for refreshing the brain
      Brain<CivilizedVillager> newBrain = makeBrain(Brain.Packed.EMPTY);
      oldBrain.forEach(new Brain.Visitor() {
         @Override
         public <U> void acceptEmpty(MemoryModuleType<U> type) {
         }

         @Override
         public <U> void accept(MemoryModuleType<U> type, U value) {
            newBrain.setMemory(type, value);
         }

         @Override
         public <U> void accept(MemoryModuleType<U> type, U value, long timeToLive) {
            newBrain.setMemoryWithExpiry(type, value, timeToLive);
         }
      });
      return newBrain;
   }

   @Override
   public void aiStep() {
      super.aiStep();
      if (!level().isClientSide())
         updateIsBaby();
   }

   private void updateIsBaby() {
      setBaby(info.isChild());
   }

   @Override
   protected void customServerAiStep(ServerLevel serverLevel) {

      ensureRoleBehaviourMatchesRole();
      roleBehaviour.serverTick(serverLevel, serverLevel.getGameTime());
      if (isRemoved())
         return;

      updateActivity(serverLevel.getOverworldClockTime(), serverLevel.getGameTime());
      hunger.serverTickHunger(serverLevel.getGameTime());
      mood.serverTickMood(serverLevel.getGameTime(), serverLevel.getOverworldClockTime());
      skillTraining.serverTick(serverLevel, serverLevel.getGameTime());

      reportNearbyHostiles();
      ProfilerFiller profilerFiller = Profiler.get();
      profilerFiller.push("civilizedVillagerBrain");
      this.getBrain().tick(serverLevel, this);
      profilerFiller.pop();
      stopAbandonedTravel(serverLevel.getGameTime());

      if ((serverLevel.getGameTime() + getId()) % ACTIVITY_DESCRIPTION_UPDATE_INTERVAL == 0)
         updateActivityDescription();

      super.customServerAiStep(serverLevel);
   }

   /** The journey the villager is currently walking, which keeps the navigation to itself while it's being used. */
   @Nullable
   private MediumDistanceTravelTask activeTravel;

   public void setActiveTravel(MediumDistanceTravelTask travel) {
      if (activeTravel == travel)
         return;

      if (activeTravel != null)
         activeTravel.abandon();
      activeTravel = travel;
   }

   public void clearActiveTravel(MediumDistanceTravelTask travel) {
      if (activeTravel == travel)
         activeTravel = null;
   }

   /**
    * Stops the villager walking a journey that the behaviour using it no longer drives, e.g. because the behaviour
    * stopped. Otherwise the villager would carry on following its path.
    */
   private void stopAbandonedTravel(long gameTime) {
      if (activeTravel == null || !activeTravel.isAbandoned(gameTime))
         return;

      activeTravel.abandon();
      activeTravel = null;
   }

   public static final EntityDataAccessor<Integer> HUNGER =
         SynchedEntityData.defineId(CivilizedVillager.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> SATURATION =
         SynchedEntityData.defineId(CivilizedVillager.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Long> HUNGRY_START_TIME =
         SynchedEntityData.defineId(CivilizedVillager.class, EntityDataSerializers.LONG);

   public static final EntityDataAccessor<Integer> CURRENT_MOOD =
         SynchedEntityData.defineId(CivilizedVillager.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> TARGET_MOOD =
         SynchedEntityData.defineId(CivilizedVillager.class, EntityDataSerializers.INT);

   public void addWorkExhaustion(float times) {
      float toAdd = VillagerHunger.EXHAUSTION_PER_WORK_UNIT * times;
      hunger.addExhaustion(toAdd);
   }

   @Override
   public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
      return isFriendlyFire(source) || super.isInvulnerableTo(level, source);
   }

   private boolean isFriendlyFire(DamageSource source) {
      UUID settlementId = info.getOwnOrHostSettlementId();
      // also covers projectiles (their damage is credited to whoever fired them)
      if (settlementId == null || !(source.getEntity() instanceof Player player))
         return false;

      return ServerSettlementPermissionStore.INSTANCE.find(settlementId)
            .map(permissions -> permissions.hasCitizenshipPermission(player.getUUID()))
            .orElse(false);
   }

   @Override
   public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
      boolean hurt = super.hurtServer(level, source, amount);
      if (hurt) {
         if (source.getEntity() instanceof LivingEntity attacker) {
            getBrain().setMemory(MemoryModuleType.HURT_BY_ENTITY, attacker);
            if (CivilizedVillagerEnemySensor.isHostile(attacker))
               reportHostile(attacker);
         }

         if (!isRouted() && shouldRout())
            rout();
         // else if (source.getEntity() instanceof LivingEntity livingEntity
         // && CivilizedVillagerEnemySensor.isHostile(livingEntity)) {
         // setTarget(livingEntity);
         // }
      }
      return hurt;
   }

   @Override
   protected void hurtArmor(DamageSource source, float damage) {
      // mobs' armour doesn't wear down by default, so this does the same as Player
      doHurtEquipment(source, damage, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);
   }

   @Override
   protected void hurtHelmet(DamageSource source, float damage) {
      doHurtEquipment(source, damage, EquipmentSlot.HEAD);
   }

   @Override
   public boolean doHurtTarget(ServerLevel level, Entity target) {
      boolean hurt = super.doHurtTarget(level, target);
      // mobs' weapons don't wear down by default
      if (hurt && target instanceof LivingEntity livingTarget)
         getMainHandItem().postHurtEnemy(livingTarget, this);

      return hurt;
   }

   @Override
   public void onEquippedItemBroken(ItemStack brokenItem, EquipmentSlot slot) {
      super.onEquippedItemBroken(brokenItem, slot);
      equipment.markUnequipped(slot);
   }

   private void reportNearbyHostiles() {
      Optional<LivingEntity> nearestHostile = getBrain().getMemory(MemoryModuleType.NEAREST_HOSTILE);
      if (nearestHostile.isEmpty())
         return;

      if (!nearestHostile.get().isAlive())
         return;

      reportHostile(nearestHostile.get());
   }

   private void reportHostile(LivingEntity hostile) {
      Optional<LoadedSettlement> loadedSettlement = LoadedSettlements.checkLoaded(info.getSettlementId());
      if (loadedSettlement.isEmpty())
         return;

      boolean isVillagerInsideSettlement = loadedSettlement.get().getSettlement().getBounds().contains(position());
      if (!isVillagerInsideSettlement)
         return;

      SettlementDefenseHighCommand defenseHighCommand = loadedSettlement.get().getBehaviour().getDefenseHighCommand();
      defenseHighCommand.reportHostile(this, hostile);
   }

   private long lastScheduleUpdate = 0;

   public void updateActivity(long dayTime, long gameTime) {
      if (gameTime < this.lastScheduleUpdate)
         return;

      this.lastScheduleUpdate = gameTime + 20;
      int todayTime = (int) (dayTime % 24000L);

      if (getBrain().isActive(AIRegistry.A_DRAFTED.get()) || getBrain().isActive(AIRegistry.A_SPEAK_TO_PLAYER.get())
            || isRouted())
         return;

      // comes before striking, since the villagers most in need of counselling are usually on strike
      if (CitizenBehaviour.tryGet(this).flatMap(CitizenBehaviour::findAttendedChurch).isPresent()) {
         getBrain().setActiveActivityIfPossible(AIRegistry.A_ATTENDING_CHURCH.get());
         return;
      }

      boolean isRestTime = workShift.isRestTime(todayTime);
      // striking villagers still go to bed at night, but will not do anything else
      if (!isRestTime && shouldStrike()) {
         getBrain().setActiveActivityIfPossible(AIRegistry.A_STRIKE.get());
         return;
      }

      // festivals can run late, so they keep villagers up past their bedtime
      // TECHDEBT: this method is also running an unnecessary DB query every tick for every villager. It's less bad
      // because it's an O(1) settlement map query, but it should be also be fixed in the future
      boolean activeFestival =
            Festival.currentPhaseFor(info, ServerSettlementsStore.INSTANCE, dayTime) == Festival.Phase.CELEBRATING;
      if (activeFestival) {
         getBrain().setActiveActivityIfPossible(AIRegistry.A_ATTENDING_FESTIVAL.get());
         return;
      }

      if (workShift.isWorkTime(todayTime)) {
         getBrain().setActiveActivityIfPossible(Activity.WORK);
      } else if (isRestTime) {
         getBrain().setActiveActivityIfPossible(Activity.REST);
      } else {
         getBrain().setActiveActivityIfPossible(Activity.IDLE);
      }
   }

   public boolean shouldStrike() {
      return info.getSettlementId() != null && !info.getOccupation().is(VillagerOccupations.UNEMPLOYED)
            && mood.isUnhappyEnoughToStrike();
   }

   public boolean isOnStrike() {
      return getBrain().isActive(AIRegistry.A_STRIKE.get());
   }

   public boolean isAttendingFestival() {
      return getBrain().isActive(AIRegistry.A_ATTENDING_FESTIVAL.get());
   }

   public boolean isAttendingChurchEvent() {
      return getBrain().isActive(AIRegistry.A_ATTENDING_CHURCH.get());
   }

   public boolean isSpeakingToPlayer() {
      return getBrain().isActive(AIRegistry.A_SPEAK_TO_PLAYER.get());
   }

   /** Sends a packet to every player who has this villager's screen open. */
   public void sendPacketToInteractingPlayers(CustomPacketPayload packet) {
      if (!(level() instanceof ServerLevel serverLevel))
         return;

      for (ServerPlayer player : serverLevel.players()) {
         if (player.containerMenu instanceof VillagerMenu menu && menu.getVillager() == this)
            PacketDistributor.sendToPlayer(player, packet);
      }
   }

   public void goSpeakToPlayer(Player player) {
      if (isRouted())
         return;

      getBrain().setMemory(AIRegistry.MM_DIALOGUE_TARGET.get(), player);
      getBrain().setActiveActivityIfPossible(AIRegistry.A_SPEAK_TO_PLAYER.get());
   }

   public void stopSpeakingToPlayer() {
      getBrain().eraseMemory(AIRegistry.MM_DIALOGUE_TARGET.get());
      brain.setActiveActivityIfPossible(Activity.IDLE);
   }

   // The generic type must match the one of the second parameter below.
   private static final int ACTIVITY_DESCRIPTION_UPDATE_INTERVAL = 10;

   public static final EntityDataAccessor<Component> ACTIVITY_DESCRIPTION =
         SynchedEntityData.defineId(
               // The class of the entity.
               CivilizedVillager.class,
               // The entity data accessor type.
               EntityDataSerializers.COMPONENT);

   @Override
   protected void defineSynchedData(SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(SATURATION, 0);
      builder.define(HUNGER, 20);
      builder.define(HUNGRY_START_TIME, -1L);
      builder.define(CURRENT_MOOD, VillagerMood.STARTING_MOOD);
      builder.define(TARGET_MOOD, VillagerMood.STARTING_MOOD);
      builder.define(ACTIVITY_DESCRIPTION, Component.empty());
      builder.define(FLOOR_SLEEPING_DIRECTION, NOT_SLEEPING_ON_FLOOR);
   }

   private static final float CHILD_SCALE = 0.6F;

   /** Called on whoever gets the kill credit, including the shooter of a killing arrow. */
   @Override
   public void awardKillScore(Entity killed, DamageSource damageSource) {
      super.awardKillScore(killed, damageSource);
      if (killed instanceof Enemy)
         skillTraining.gainKillXp();
   }

   @Override
   public float getAgeScale() {
      return isBaby() ? CHILD_SCALE : 1.0F;
   }

   @Override
   protected void updateWalkAnimation(float distanceMoved) {
      // The default vanilla implementation of this method plays the walking animation 3x faster for babies, which is
      // too quick for villager children as they have much longer legs than vanilla baby mobs.
      // We revert this behaviour by overriding this method.
      float animationSpeed = Math.min(distanceMoved * 4.0F, 1.0F);
      walkAnimation.update(animationSpeed, 0.4F, 1.0F / getAgeScale());
   }

   @Nullable
   private ICombatCommand combatCommand;

   public void draft(ICombatCommand combatCommand) {

      if (this.combatCommand != combatCommand) {
         // event maybe
      }

      this.combatCommand = combatCommand;
      // If this villager is currently routed, they should continue to stay routed until their combat
      // command allows them.
      if (isRouted() && combatCommand.shouldRout(this))
         return;

      getBrain().setActiveActivityIfPossible(AIRegistry.A_DRAFTED.get());
   }

   public void undraft() {
      if (combatCommand == null) {
         // event maybe
      }

      combatCommand = null;
      if (!isRouted())
         getBrain().setActiveActivityIfPossible(Activity.IDLE);
   }

   public boolean isDrafted() {
      return combatCommand != null;
   }

   public @Nullable ICombatCommand getCombatCommand() {
      return combatCommand;
   }

   /** Used wherever the game mentions this villager by name, e.g. in death messages. */
   @Override
   protected Component getTypeName() {
      if (info == null || !info.hasName())
         return super.getTypeName();

      return Component.literal(info.getFullName());
   }

   public void depart() {
      ServerVillagerStore.INSTANCE.removeVillager(info, false);
      discard();
   }

   private boolean routedOnLoad;

   public boolean isRouted() {
      return getBrain().isActive(Activity.PANIC);
   }

   public void rout() {
      getBrain().setActiveActivityIfPossible(Activity.PANIC);
   }

   /**
    * Leaves the panic activity. Drafted villagers go back to fighting, while others go idle until their schedule picks
    * their next activity.
    */
   public void unrout() {
      if (isDrafted())
         getBrain().setActiveActivityIfPossible(AIRegistry.A_DRAFTED.get());
      else
         getBrain().setActiveActivityIfPossible(Activity.IDLE);
   }

   public boolean shouldRout() {
      if (!isDrafted()) {
         // undrafted villagers rout as soon as they are attacked
         LivingEntity attacker = getLastHurtByMob();
         return attacker != null && attacker.isAlive();
      }

      // drafted villagers ask their command if they should rout
      return combatCommand.shouldRout(this);
   }

   public boolean shouldUnrout() {
      if (!isDrafted()) {
         // undrafted villagers stay routed until their attacker is no longer a threat
         Optional<LivingEntity> attacker = getBrain().getMemory(MemoryModuleType.HURT_BY_ENTITY);
         return attacker.isEmpty() || !attacker.get().isAlive()
               || distanceTo(attacker.get()) > SAFE_DISTANCE_FROM_ATTACKER;
      }

      // drafted villagers ask their command if they should unrout
      return combatCommand.shouldUnrout(this);
   }

   private int combatTargetPriority = Integer.MAX_VALUE;

   public TargetRequestResult requestTargetFromCommand() {
      if (combatCommand == null) {
         if (getTarget() != null)
            setTarget(null);
         combatTargetPriority = Integer.MAX_VALUE;
         return TargetRequestResult.NO_TARGET;
      }

      Optional<CombatTarget> combatTarget = combatCommand.requestTargetForCombatant(this);
      if (combatTarget.isPresent()) {
         LivingEntity oldTarget = getTarget();
         if (combatTarget.get().priority() < combatTargetPriority || oldTarget == null || !oldTarget.isAlive()) {
            combatTargetPriority = combatTarget.get().priority();
            setTarget(combatTarget.get().entity());
         }

         if (oldTarget != getTarget())
            return TargetRequestResult.ACQUIRED_NEW_TARGET;

         return TargetRequestResult.REACQUIRED_SAME_TARGET;
      }

      if ((getTarget() != null && getTarget().isAlive()) || getTarget() != null)
         setTarget(null);
      combatTargetPriority = Integer.MAX_VALUE;
      return TargetRequestResult.NO_TARGET;
   }

   public ItemStack findMeleeWeapon() {
      return new ItemStack(Items.IRON_SWORD);
      // return weaponInventory.getItems()
      // .stream()
      // .filter(i -> i.has(DataComponents.TOOL))
      // .findFirst()
      // .orElse(ItemStack.EMPTY);
   }

   public ItemStack findBow() {

      return new ItemStack(Items.BOW);
      // return weaponInventory.getItems()
      // .stream()
      // .filter(i -> i.getItem() instanceof BowItem)
      // .findFirst()
      // .orElse(ItemStack.EMPTY);
   }

   public static final float ARROW_VELOCITY = 1.6F;
   private static final float ARROW_INACCURACY = 3.0F;

   @Override
   public ItemStack getProjectile(ItemStack weapon) {
      if (!(weapon.getItem() instanceof ProjectileWeaponItem weaponItem))
         return CommonHooks.getProjectile(this, weapon, ItemStack.EMPTY);

      // need to make this method return a non-empty ItemStack, otherwise fired projectiles throw an exception when the
      // game saves due to attempting save an empty item
      return CommonHooks.getProjectile(this, weapon, new ItemStack(Items.ARROW));
   }

   @Override
   public void performRangedAttack(LivingEntity target, float velocity) {
      if (!(level() instanceof ServerLevel serverLevel))
         return;

      InteractionHand weaponHand = ProjectileUtil.getWeaponHoldingHand(this, item -> item instanceof BowItem);
      ItemStack weapon = getItemInHand(weaponHand);
      ItemStack projectile = getProjectile(weapon);
      AbstractArrow arrow = ProjectileUtil.getMobArrow(this, projectile, velocity, weapon);
      if (weapon.getItem() instanceof ProjectileWeaponItem weaponItem)
         arrow = weaponItem.customArrow(arrow, projectile, weapon);

      // a skilled archer's arrows hit harder and stray less
      int shootingLevel = info.getSkills().getLevel(VillagerSkill.SHOOTING);
      double baseDamage = ((AbstractArrowAccessor) arrow).civilized$getBaseDamage();
      arrow.setBaseDamage(baseDamage * SkillEffects.getArrowDamageMultiplier(shootingLevel));
      float inaccuracy = ARROW_INACCURACY * SkillEffects.getArrowInaccuracyMultiplier(shootingLevel);

      Vec3 aim = ArrowLineOfFire.aimAt(arrow.position(), target, ARROW_VELOCITY);
      Projectile
            .spawnProjectileUsingShoot(arrow, serverLevel, projectile, aim.x, aim.y, aim.z, ARROW_VELOCITY, inaccuracy);
      playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F / (getRandom().nextFloat() * 0.4F + 0.8F));

      weapon.hurtAndBreak(1, this, weaponHand.asEquipmentSlot());
      addWorkExhaustion(1);
   }

   @Override
   protected AABB getAttackBoundingBox(double reach) {
      AABB aabb = super.getAttackBoundingBox(reach);
      return aabb.inflate(0.5F, (double) 0.0F, 0.5F);
   }

   @Override
   public String toString() {
      if (info == null)
         return super.toString();

      return String.format(
            "%s \"%s %s\" %s - %s",
            info.getOccupation(),
            info.getFirstName(),
            info.getLastName(),
            info.getNpcRole(),
            super.toString());
   }

   public void swingMainHand() {
      // this method was mainly added to support easier MC version backports
      swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
   }

   public void damageMainHandTool() {
      getMainHandItem().hurtAndBreak(1, this, EquipmentSlot.MAINHAND);
   }
}
