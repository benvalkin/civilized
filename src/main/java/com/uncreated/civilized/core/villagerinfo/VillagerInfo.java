package com.uncreated.civilized.core.villagerinfo;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.Random;
import java.util.UUID;
import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;
import com.mojang.datafixers.util.Pair;
import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkills;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

@Getter
@Builder
public class VillagerInfo {

   public static final int MAX_SOCIAL_CLASS_LEVEL = 3;
   public static final float MAX_SOCIAL_DEVELOPMENT_POINTS = 100f;

   public static StreamCodec<FriendlyByteBuf, VillagerInfo> CODEC =
         StreamCodec.ofMember(VillagerInfo::encode, VillagerInfo::decode);

   // The stream decoder reference
   public static VillagerInfo decode(FriendlyByteBuf buffer) {
      VillagerInfoBuilder builder =
            builder().villagerId(buffer.readUUID())
                  .isDeceased(buffer.readBoolean())
                  .firstName(buffer.readUtf())
                  .lastName(buffer.readUtf())
                  .occupation(VillagerOccupations.getFromResourceLocation(buffer.readIdentifier()))
                  .settlementId(buffer.readNullable((b -> b.readUUID())))
                  .homeBuildingId(buffer.readNullable((b -> b.readUUID())))
                  .visitingSettlementId(buffer.readNullable((b -> b.readUUID())))
                  .workBuildingId(buffer.readNullable((b -> b.readUUID())))
                  .npcRole(VillagerNpcRoles.getFromResourceLocation(buffer.readIdentifier()))
                  .gender(buffer.readEnum(Gender.class))
                  .partnerId(buffer.readNullable((b -> b.readUUID())))
                  .relationshipStartDayTime(buffer.readNullable((FriendlyByteBuf::readVarLong)))
                  .isMarried(buffer.readBoolean())
                  .socialClass(buffer.readVarInt())
                  .socialDevelopmentPoints(buffer.readFloat())
                  .loadoutId(buffer.readNullable((b -> b.readUUID())))
                  .workAreaId(buffer.readNullable((b -> b.readUUID())))
                  .motherId(buffer.readNullable((b -> b.readUUID())))
                  .fatherId(buffer.readNullable((b -> b.readUUID())))
                  .birthDay(buffer.readNullable((FriendlyByteBuf::readVarLong)))
                  .lifeStage(buffer.readEnum(LifeStage.class))
                  .skills(VillagerSkills.decode(buffer))
                  .workshift(buffer.readNullable(WorkShift.STREAM_CODEC));

      return builder.build();
   }

   // The stream encoder reference
   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(villagerId);
      buffer.writeBoolean(isDeceased);
      buffer.writeUtf(firstName);
      buffer.writeUtf(lastName);
      buffer.writeIdentifier(occupation.resourceLocation());
      buffer.writeNullable(settlementId, (b, v) -> b.writeUUID(v));
      buffer.writeNullable(homeBuildingId, (b, v) -> b.writeUUID(v));
      buffer.writeNullable(visitingSettlementId, (b, v) -> b.writeUUID(v));
      buffer.writeNullable(workBuildingId, (b, v) -> b.writeUUID(v));
      buffer.writeIdentifier(npcRole.resourceLocation());
      buffer.writeEnum(gender);
      buffer.writeNullable(partnerId, (b, v) -> b.writeUUID(v));
      buffer.writeNullable(relationshipStartDayTime, FriendlyByteBuf::writeVarLong);
      buffer.writeBoolean(isMarried);
      buffer.writeVarInt(socialClass);
      buffer.writeFloat(socialDevelopmentPoints);
      buffer.writeNullable(loadoutId, (b, v) -> b.writeUUID(v));
      buffer.writeNullable(workAreaId, (b, v) -> b.writeUUID(v));
      buffer.writeNullable(motherId, (b, v) -> b.writeUUID(v));
      buffer.writeNullable(fatherId, (b, v) -> b.writeUUID(v));
      buffer.writeNullable(birthDay, FriendlyByteBuf::writeVarLong);
      buffer.writeEnum(lifeStage);
      skills.encode(buffer);
      buffer.writeNullable(workshift, WorkShift.STREAM_CODEC);
   }

   public static @NotNull VillagerInfo fromNbt(CompoundTag itemTag, HolderLookup.Provider registryAccess) {
      return builder().villagerId(itemTag.read(FIELD_VILLAGER_ID, UUIDUtil.CODEC).orElseThrow())
            .isDeceased(itemTag.getBooleanOr(FIELD_IS_DECEASED, false))
            .isMarried(itemTag.getBooleanOr(FIELD_IS_MARRIED, false))
            .firstName(itemTag.getStringOr(FIELD_FIRST_NAME, "Kurt"))
            .lastName(itemTag.getStringOr(FIELD_LAST_NAME, "Darren"))
            .occupation(
                  VillagerOccupations.getFromResourceLocation(
                        Identifier.parse(
                              itemTag.getStringOr(FIELD_VILLAGER_OCCUPATION, VillagerOccupations.UNEMPLOYED.name()))))
            .npcRole(
                  VillagerNpcRoles.getFromResourceLocation(
                        Identifier.parse(itemTag.getStringOr(FIELD_VILLAGER_NPC_ROLE, VillagerNpcRoles.NONE.name()))))
            .gender(Gender.valueOf(itemTag.getStringOr(FIELD_VILLAGER_GENDER, Gender.MALE.name())))
            .skills(VillagerSkills.fromNbt(itemTag.getCompoundOrEmpty(FIELD_SKILLS)))
            .settlementId(itemTag.read(FIELD_SETTLEMENT_ID, UUIDUtil.CODEC).orElse(null))
            .homeBuildingId(itemTag.read(FIELD_HOME_BUILDING_ID, UUIDUtil.CODEC).orElse(null))
            .visitingSettlementId(itemTag.read(FIELD_VISITING_SETTLEMENT_ID, UUIDUtil.CODEC).orElse(null))
            .workBuildingId(itemTag.read(FIELD_WORK_BUILDING_ID, UUIDUtil.CODEC).orElse(null))
            .workAreaId(itemTag.read(FIELD_WORK_AREA_ID, UUIDUtil.CODEC).orElse(null))
            .motherId(itemTag.read(FIELD_MOTHER_ID, UUIDUtil.CODEC).orElse(null))
            .fatherId(itemTag.read(FIELD_FATHER_ID, UUIDUtil.CODEC).orElse(null))
            .birthDay(itemTag.getLong(FIELD_BIRTH_DAY).orElse(null))
            .lifeStage(LifeStage.valueOf(itemTag.getStringOr(FIELD_LIFE_STAGE, LifeStage.ADULT.name())))
            .partnerId(itemTag.read(FIELD_PARTNER_ID, UUIDUtil.CODEC).orElse(null))
            .relationshipStartDayTime(itemTag.getLong(FIELD_RELATIONSHIP_START_DAY_TIME).orElse(null))
            .socialClass(itemTag.getIntOr(FIELD_SOCIAL_CLASS, 1))
            .socialDevelopmentPoints(itemTag.getFloatOr(FIELD_SOCIAL_DEVELOPMENT_POINTS, 0F))
            .loadoutId(itemTag.read(FIELD_LOADOUT_ID, UUIDUtil.CODEC).orElse(null))
            .workshift(itemTag.getCompound(FIELD_WORKSHIFT).map(WorkShift::fromNbt).orElse(null))
            .build();
   }

   public @NotNull CompoundTag toNbt(HolderLookup.Provider registryAccess) {
      CompoundTag item = new CompoundTag();
      item.store(FIELD_VILLAGER_ID, UUIDUtil.CODEC, getVillagerId());
      item.putBoolean(FIELD_IS_DECEASED, isDeceased());
      item.storeNullable(FIELD_SETTLEMENT_ID, UUIDUtil.CODEC, getSettlementId());
      item.storeNullable(FIELD_HOME_BUILDING_ID, UUIDUtil.CODEC, getHomeBuildingId());
      item.storeNullable(FIELD_VISITING_SETTLEMENT_ID, UUIDUtil.CODEC, getVisitingSettlementId());
      item.storeNullable(FIELD_WORK_BUILDING_ID, UUIDUtil.CODEC, getWorkBuildingId());
      item.storeNullable(FIELD_WORK_AREA_ID, UUIDUtil.CODEC, getWorkAreaId());
      item.putString(FIELD_FIRST_NAME, getFirstName());
      item.putString(FIELD_LAST_NAME, getLastName());
      item.putString(FIELD_VILLAGER_OCCUPATION, getOccupation().resourceLocation().toString());
      item.putString(FIELD_VILLAGER_GENDER, getGender().name());
      item.storeNullable(FIELD_PARTNER_ID, UUIDUtil.CODEC, getPartnerId());
      if (getRelationshipStartDayTime() != null)
         item.putLong(FIELD_RELATIONSHIP_START_DAY_TIME, getRelationshipStartDayTime());
      item.putBoolean(FIELD_IS_MARRIED, isMarried());

      item.putString(FIELD_VILLAGER_NPC_ROLE, getNpcRole().resourceLocation().toString());
      item.putInt(FIELD_SOCIAL_CLASS, getSocialClass());
      item.putFloat(FIELD_SOCIAL_DEVELOPMENT_POINTS, getSocialDevelopmentPoints());
      item.storeNullable(FIELD_LOADOUT_ID, UUIDUtil.CODEC, getLoadoutId());
      item.put(FIELD_SKILLS, getSkills().toNbt());
      item.storeNullable(FIELD_MOTHER_ID, UUIDUtil.CODEC, getMotherId());
      item.storeNullable(FIELD_FATHER_ID, UUIDUtil.CODEC, getFatherId());
      if (getBirthDay() != null)
         item.putLong(FIELD_BIRTH_DAY, getBirthDay());
      item.putString(FIELD_LIFE_STAGE, getLifeStage().name());
      if (getWorkshift() != null)
         item.put(FIELD_WORKSHIFT, getWorkshift().toNbt());
      return item;
   }

   public static final String FIELD_VILLAGER_ID = "villager_id";
   public static final String FIELD_IS_DECEASED = "is_deceased";
   public static final String FIELD_SETTLEMENT_ID = "settlement_id";
   public static final String FIELD_HOME_BUILDING_ID = "home_building_id";
   public static final String FIELD_VISITING_SETTLEMENT_ID = "visiting_settlement_id";
   public static final String FIELD_WORK_BUILDING_ID = "work_building_id";
   public static final String FIELD_FIRST_NAME = "first_name";
   public static final String FIELD_LAST_NAME = "last_name";
   public static final String FIELD_VILLAGER_OCCUPATION = "field_villager_occupation";
   public static final String FIELD_VILLAGER_NPC_ROLE = "npc_role";
   public static final String FIELD_VILLAGER_GENDER = "field_villager_gender";
   public static final String FIELD_PARTNER_ID = "field_spouse_id";
   public static final String FIELD_RELATIONSHIP_START_DAY_TIME = "relationship_start_day_time";
   public static final String FIELD_IS_MARRIED = "is_married";
   public static final String FIELD_SOCIAL_CLASS = "social_class";
   public static final String FIELD_SOCIAL_DEVELOPMENT_POINTS = "social_development_points";
   public static final String FIELD_LOADOUT_ID = "loadout_id";
   public static final String FIELD_WORK_AREA_ID = "work_area_id";
   public static final String FIELD_SKILLS = "skills";
   public static final String FIELD_MOTHER_ID = "mother_id";
   public static final String FIELD_FATHER_ID = "father_id";
   public static final String FIELD_BIRTH_DAY = "birth_day";
   public static final String FIELD_LIFE_STAGE = "life_stage";
   public static final String FIELD_WORKSHIFT = "workshift";
   public static final int GROW_UP_DAYS = 30;

   private UUID villagerId;
   @Setter
   private boolean isDeceased;
   @Setter
   @Builder.Default
   private String firstName = "";
   @Setter
   @Builder.Default
   private String lastName = "";
   @Setter
   @Builder.Default
   private VillagerOccupation occupation = VillagerOccupations.UNEMPLOYED;
   @Setter
   @Builder.Default
   private VillagerNpcRole npcRole = VillagerNpcRoles.NONE;
   @Setter
   private @Nullable UUID settlementId;
   @Setter
   private @Nullable UUID homeBuildingId;
   @Setter
   private @Nullable UUID visitingSettlementId;
   @Setter
   private @Nullable UUID workBuildingId;
   private Gender gender;
   private @Nullable UUID partnerId;
   private @Nullable Long relationshipStartDayTime;
   @Setter
   private boolean isMarried;
   @Builder.Default
   private int socialClass = 1;
   @Builder.Default
   private float socialDevelopmentPoints = 0;
   @Setter
   private @Nullable UUID loadoutId;
   @Setter
   private @Nullable UUID workAreaId;
   @Setter
   @Builder.Default
   private VillagerSkills skills = VillagerSkills.allZero();
   private @Nullable UUID motherId;
   private @Nullable UUID fatherId;
   @Setter
   private @Nullable Long birthDay;
   @Setter
   @Builder.Default
   private LifeStage lifeStage = LifeStage.ADULT;
   @Setter
   private @Nullable WorkShift workshift;

   public long lifetimeSeed() {
      return villagerId.getMostSignificantBits();
   }

   public RandomSource perLifetimeRandom() {
      return RandomSource.create(lifetimeSeed());
   }

   public RandomSource perLifetimeRandom(int consume) {
      RandomSource random = perLifetimeRandom();
      random.consumeCount(consume);
      return random;
   }

   public boolean hasName() {
      return !firstName.isEmpty() && !lastName.isEmpty();
   }

   public void setSocialClass(int socialClass) {
      this.socialClass = Math.clamp(socialClass, 1, MAX_SOCIAL_CLASS_LEVEL);
   }

   public void setSocialDevelopmentPoints(float points) {
      this.socialDevelopmentPoints = Math.clamp(points, 0f, MAX_SOCIAL_DEVELOPMENT_POINTS);
   }

   public void startRelationship(UUID partnerId, long dayTime) {
      this.partnerId = partnerId;
      this.relationshipStartDayTime = dayTime;
      this.isMarried = false;
   }

   public void endRelationship() {
      partnerId = null;
      relationshipStartDayTime = null;
      isMarried = false;
   }

   public boolean isTaken() {
      return partnerId != null;
   }

   public boolean isHomemaker() {
      return isTaken() && occupation.is(VillagerOccupations.UNEMPLOYED);
   }

   public boolean isPartnerOf(VillagerInfo other) {
      if (partnerId == null)
         return false;

      return partnerId.equals(other.villagerId) && villagerId.equals(other.partnerId);
   }

   /** Only for newborns: a villager's parents never change once they're born. */
   public void setParents(UUID motherId, UUID fatherId) {
      this.motherId = motherId;
      this.fatherId = fatherId;
   }

   public List<UUID> getParentIds() {
      List<UUID> parentIds = new ArrayList<>(2);
      if (motherId != null)
         parentIds.add(motherId);
      if (fatherId != null)
         parentIds.add(fatherId);
      return parentIds;
   }

   public boolean isChildOf(VillagerInfo other) {
      return other.villagerId.equals(motherId) || other.villagerId.equals(fatherId);
   }

   public boolean isSiblingOf(VillagerInfo other) {
      if (villagerId.equals(other.villagerId))
         return false;

      for (UUID parentId : getParentIds()) {
         if (other.getParentIds().contains(parentId))
            return true;
      }
      return false;
   }

   /**
    * Whether they're close family who'd live together: partners, parents and children, siblings, and step-parents and
    * step-children.
    */
   public boolean isCloseFamilyOf(VillagerInfo other) {
      if (isPartnerOf(other) || isChildOf(other) || other.isChildOf(this) || isSiblingOf(other))
         return true;

      // a parent's new partner, or a partner's children
      boolean isStepChild = other.partnerId != null && getParentIds().contains(other.partnerId);
      boolean isStepParent = partnerId != null && other.getParentIds().contains(partnerId);
      return isStepChild || isStepParent;
   }

   public OptionalLong getAgeInDays(long dayTime) {
      if (birthDay == null)
         return OptionalLong.empty();

      return OptionalLong.of(dayTime / 24000 - birthDay);
   }

   public boolean isChild() {
      return lifeStage == LifeStage.CHILD;
   }

   public boolean isOldEnoughToGrowUp(long dayTime) {
      OptionalLong age = getAgeInDays(dayTime);
      return isChild() && age.isPresent() && age.getAsLong() >= GROW_UP_DAYS;
   }

   public String getFullName() {

      if (!hasName()) {
         return "Unnamed Villager";
      }

      return firstName + " " + lastName;
   }

   public Component getFullNameComponent() {
      if (!hasName())
         return Component.empty();

      return Component.literal(getFullName());
   }

   public Component getTitleTranslation() {
      if (getNpcRole().is(VillagerNpcRoles.CITIZEN)) {
         if (isChild())
            return getChildTranslation();
         if (isHomemaker())
            return getHomeMakerTranslation();

         return getOccupation().translation();
      }

      return getNpcRole().translation(gender);
   }

   public Component getChildTranslation() {
      return Component.translatable("menu.building.occupants.job.child." + gender.toString().toLowerCase());
   }

   public Component getHomeMakerTranslation() {
      return Component.translatable("menu.building.occupants.job.homemaker." + gender.toString().toLowerCase());
   }

   public static Component getSocialClassTranslation(int socialClass) {
      return Component.translatable("villager.social_class.default." + socialClass);
   }

   public Component getSocialClassTitleTranslation() {
      return Component
            .translatable("villager.social_class.default." + socialClass + "." + gender.toString().toLowerCase());
   }

   public @Nullable UUID getOwnOrHostSettlementId() {
      if (getSettlementId() != null)
         return getSettlementId();

      return getVisitingSettlementId();
   }

   public static List<String> PLACEHOLDER_FIRST_NAMES_MALE =
         List.of(
               "Alaric",
               "Atlas",
               "Bishop",
               "Bram",
               "Cassian",
               "Corvin",
               "Dax",
               "Dorian",
               "Enzo",
               "Ezra",
               "Finn",
               "Flint",
               "Griff",
               "Hale",
               "Idris",
               "Jace",
               "Jett",
               "Kael",
               "Kellan",
               "Leif",
               "Lucan",
               "Magnus",
               "Milo",
               "Nash",
               "Orin",
               "Osric",
               "Quill",
               "Rhett",
               "Ronan",
               "Rook",
               "Silas",
               "Soren",
               "Stellan",
               "Thane",
               "Tobin",
               "Tycho",
               "Ulric",
               "Wilder",
               "Yorick",
               "Zane");
   public static List<String> PLACEHOLDER_FIRST_NAMES_FEMALE =
         List.of(
               "Astrid",
               "Briar",
               "Calla",
               "Dahlia",
               "Echo",
               "Elara",
               "Faye",
               "Freya",
               "Greta",
               "Hazel",
               "Ines",
               "Isolde",
               "Ivy",
               "Juno",
               "Kira",
               "Luna",
               "Lyra",
               "Maeve",
               "Marlowe",
               "Nova",
               "Nyx",
               "Odette",
               "Petra",
               "Piper",
               "Quinn",
               "Raven",
               "Rhea",
               "Sable",
               "Saskia",
               "Seren",
               "Skye",
               "Tamsin",
               "Thea",
               "Valka",
               "Vesper",
               "Willa",
               "Wren",
               "Xanthe",
               "Yara",
               "Zara");
   public static List<String> PLACEHOLDER_LAST_NAMES =
         List.of(
               "Ashveil",
               "Blackwood",
               "Calloway",
               "Cinder",
               "Crowe",
               "Drake",
               "Draven",
               "Emberly",
               "Fairwind",
               "Frostholm",
               "Graves",
               "Grimshaw",
               "Hawke",
               "Hollow",
               "Holt",
               "Ironwood",
               "Ishida",
               "Kane",
               "Kestrel",
               "Locke",
               "Mercer",
               "Moonfall",
               "Navarro",
               "Okoro",
               "Petrov",
               "Ravenhill",
               "Redfern",
               "Reyes",
               "Rourke",
               "Slate",
               "Steele",
               "Sterling",
               "Stonefield",
               "Stroud",
               "Thorne",
               "Vale",
               "Vance",
               "Voss",
               "Winterborn",
               "Wolfe");

   public static Pair<String, String> generateRandomName(Gender gender) {
      return switch (gender) {
      case MALE -> Pair.of(
            PLACEHOLDER_FIRST_NAMES_MALE.get(new Random().nextInt(PLACEHOLDER_FIRST_NAMES_MALE.size())),
            PLACEHOLDER_LAST_NAMES.get(new Random().nextInt(PLACEHOLDER_LAST_NAMES.size())));
      case FEMALE -> Pair.of(
            PLACEHOLDER_FIRST_NAMES_FEMALE.get(new Random().nextInt(PLACEHOLDER_FIRST_NAMES_FEMALE.size())),
            PLACEHOLDER_LAST_NAMES.get(new Random().nextInt(PLACEHOLDER_LAST_NAMES.size())));
      };
   }

   public Packet toPacket() {
      return new Packet(this, StoreOperation.UPDATE);
   }

   public Packet toPacket(StoreOperation operation) {
      return new Packet(this, operation);
   }

   public void copyFrom(VillagerInfo other) {
      isDeceased = other.isDeceased;
      firstName = other.firstName;
      lastName = other.lastName;
      occupation = other.occupation;
      settlementId = other.settlementId;
      homeBuildingId = other.homeBuildingId;
      visitingSettlementId = other.visitingSettlementId;
      workBuildingId = other.workBuildingId;
      npcRole = other.npcRole;
      gender = other.gender;
      partnerId = other.partnerId;
      relationshipStartDayTime = other.relationshipStartDayTime;
      isMarried = other.isMarried;
      socialClass = other.socialClass;
      socialDevelopmentPoints = other.socialDevelopmentPoints;
      loadoutId = other.loadoutId;
      workAreaId = other.workAreaId;
      skills = other.skills;
      motherId = other.motherId;
      fatherId = other.fatherId;
      birthDay = other.birthDay;
      lifeStage = other.lifeStage;
      workshift = other.workshift;
   }

   @Override
   public boolean equals(Object object) {
      if (object == null || getClass() != object.getClass())
         return false;
      VillagerInfo villagerInfo = (VillagerInfo) object;
      return Objects.equals(villagerId, villagerInfo.villagerId);
   }

   @Override
   public int hashCode() {
      return Objects.hashCode(villagerId);
   }

   public String toStringLite() {
      return String.format(
            "{name: %s %s - occupation: %s, villagerId: %s settlementId: %s}",
            firstName,
            lastName,
            villagerId,
            settlementId,
            occupation);
   }

   public boolean isOccupantOf(Building building) {
      return building.getBuildingId().equals(homeBuildingId);
   }

   public boolean isCapableOf(VillagerOccupation occupation) {
      if (occupation.is(VillagerOccupations.SOLDIER))
         return skills.isCapableOf(VillagerSkill.MELEE) || skills.isCapableOf(VillagerSkill.SHOOTING);

      VillagerSkill relevantSkill = occupation.relevantSkill();
      return relevantSkill == null || skills.isCapableOf(relevantSkill);
   }

   public boolean isAssignedWorkerOf(Building building) {
      return building.getBuildingId().equals(workBuildingId) || building.getBuildingId().equals(workAreaId);
   }

   public record Packet(VillagerInfo villager, StoreOperation storeOperation) implements CustomPacketPayload {

      public static final Type<Packet> SYNC_TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "sync_villagerinfo"));

      public static StreamCodec<FriendlyByteBuf, Packet> STREAM_CODEC =
            StreamCodec.ofMember(Packet::encode, Packet::decode);

      public static Packet decode(FriendlyByteBuf buffer) {
         return new Packet(VillagerInfo.decode(buffer), buffer.readEnum(StoreOperation.class));
      }

      public void encode(FriendlyByteBuf buffer) {
         villager.encode(buffer);
         buffer.writeEnum(storeOperation);
      }

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return SYNC_TYPE;
      }
   }
}
