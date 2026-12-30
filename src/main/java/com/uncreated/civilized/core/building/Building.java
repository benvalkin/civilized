package com.uncreated.civilized.core.building;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.bounds.BuildingBounds;
import com.uncreated.civilized.core.building.state.BuildingState;
import com.uncreated.civilized.ui.style.Colors;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;

@Getter
@Builder(builderMethodName = "builder")
public class Building {

   public static StreamCodec<RegistryFriendlyByteBuf, Building> CODEC =
         StreamCodec.ofMember(Building::encode, Building::decode);

   private static final StreamCodec<ByteBuf, List<UUID>> OCCUPANT_IDS_CODEC =
         UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list());

   public static Building decode(RegistryFriendlyByteBuf buffer) {
      Building result =
            Building.builder()
                  .registryAccess(buffer.registryAccess())
                  .dimension(buffer.readResourceKey(Registries.DIMENSION))
                  .buildingId(buffer.readUUID())
                  .settlementId(buffer.readUUID())
                  .placerId(buffer.readUUID())
                  .buildingType(BuildingTypes.getFromResourceLocation(buffer.readIdentifier()))
                  .bounds(BuildingBounds.decode(buffer))
                  .occupantIds(OCCUPANT_IDS_CODEC.decode(buffer))
                  .upgradeLevel(buffer.readVarInt())
                  .lastKnownBeauty(buffer.readNullable(FriendlyByteBuf::readFloat))
                  .build();

      result.state.applyNbt(buffer.readNbt(), buffer.registryAccess());
      return result;
   }

   // The stream encoder reference
   public void encode(RegistryFriendlyByteBuf buffer) {
      buffer.writeResourceKey(dimension);
      buffer.writeUUID(buildingId);
      buffer.writeUUID(settlementId);
      buffer.writeUUID(placerId);
      buffer.writeIdentifier(buildingType.resourceLocation());
      bounds.encode(buffer);
      OCCUPANT_IDS_CODEC.encode(buffer, occupantIds);
      buffer.writeVarInt(upgradeLevel);
      buffer.writeNullable(lastKnownBeauty, FriendlyByteBuf::writeFloat);
      buffer.writeNbt(state.toNbt(buffer.registryAccess()));
   }

   public static final String FIELD_DIMENSION = "dimension";
   public static final String FIELD_BUILDING_ID = "instance_uuid";
   public static final String FIELD_SETTLEMENT_ID = "settlement_id";
   public static final String FIELD_PLACER_ID = "placer_id";
   public static final String FIELD_BUILDING_TYPE = "building_type";
   public static final String FIELD_LIST_OCCUPANTS = "field_list_occupants";
   public static final String FIELD_LIST_ITEM_OCCUPANT_ID = "field_list_item_occupant_id";
   public static final String FIELD_CENTER_POS = "center_pos";
   public static final String FIELD_LOWER_CORNER_POS = "lower_corner_pos";
   public static final String FIELD_UPPER_CORNER_POS = "upper_corner_pos";
   public static final String FIELD_BEHAVIOUR_DATA = "behaviour_data";
   public static final String FIELD_UPGRADE_LEVEL = "upgrade_level";
   public static final String FIELD_LAST_KNOWN_BEAUTY = "last_known_beauty";

   public static final int FIRST_UPGRADE_LEVEL = 1;

   private HolderLookup.Provider registryAccess;
   private ResourceKey<Level> dimension;
   private UUID buildingId;
   private UUID settlementId;
   private UUID placerId;
   private BuildingType buildingType;
   /** Only changed through {@link BuildingStore#changeBounds}, which keeps the store's chunk index up to date. */
   @Setter(AccessLevel.PACKAGE)
   private BuildingBounds bounds;
   @Builder.Default
   private List<UUID> occupantIds = new ArrayList<>();
   @Setter
   @Builder.Default
   private int upgradeLevel = FIRST_UPGRADE_LEVEL;
   private BuildingState state;
   @Setter
   private @Nullable BlockPos primarySignPos;
   @Setter
   private @Nullable Float lastKnownBeauty;

   public Packet toPacket() {
      return new Packet(this, StoreOperation.UPDATE);
   }

   public Packet toPacket(StoreOperation operation) {
      return new Packet(this, operation);
   }

   public void copyFrom(Building other) {
      dimension = other.dimension;
      buildingId = other.buildingId;
      settlementId = other.settlementId;
      placerId = other.placerId;
      buildingType = other.buildingType;
      bounds = other.bounds;
      occupantIds = other.occupantIds; // BAD IMPLEMENTATION: this is sus if we are saving the list reference anywhere
      upgradeLevel = other.upgradeLevel;
      lastKnownBeauty = other.lastKnownBeauty;
      state.applyNbt(other.state.toNbt(registryAccess), registryAccess);
   }

   public BlockPos getBlockPos() {
      return bounds.getCenter();
   }

   public @Nullable SignBlockEntity getPrimarySign(Level level) {
      if (primarySignPos == null)
         return null;

      if (level.getBlockEntity(primarySignPos) instanceof SignBlockEntity signBlockEntity)
         return signBlockEntity;

      return null;
   }

   public int getMaxWorkers() {
      return buildingType.getMaxWorkers().apply(this);
   }

   @Override
   public String toString() {
      return String.format(
            "%s: %s [lvl: %s occupants: %s dimension: %s blockPos: %s]",
            buildingType,
            buildingId.toString().substring(0, 6),
            upgradeLevel,
            occupantIds.size(),
            dimension,
            getBlockPos());
   }

   // custom builder to set required fields so that the user doesn't have to
   public static BuildingBuilder builder() {
      return new CustomBuildingBuilder();
   }

   public static class CustomBuildingBuilder extends BuildingBuilder {

      @Override
      public Building build() {
         var building = super.build();
         if (building.state == null) {
            building.state = building.getBuildingType().createState().apply(building);
         }

         // TECHDEBT: someone could still try to use builder#behaviour() to set the behaviour, and this will override
         // their change and leave them confused.
         return building;
      }
   }

   public record Packet(Building building, StoreOperation storeOperation) implements CustomPacketPayload {

      public static final CustomPacketPayload.Type<Packet> SYNC_TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "sync_building"));

      public static StreamCodec<RegistryFriendlyByteBuf, Packet> STREAM_CODEC =
            StreamCodec.ofMember(Packet::encode, Packet::decode);

      public static Packet decode(RegistryFriendlyByteBuf buffer) {
         return new Packet(Building.decode(buffer), buffer.readEnum(StoreOperation.class));
      }

      public void encode(RegistryFriendlyByteBuf buffer) {
         building.encode(buffer);
         buffer.writeEnum(storeOperation);
      }

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return SYNC_TYPE;
      }
   }

   @Override
   public boolean equals(Object object) {
      if (object == null || getClass() != object.getClass())
         return false;
      Building building = (Building) object;
      return Objects.equals(buildingId, building.buildingId);
   }

   @Override
   public int hashCode() {
      return Objects.hashCode(buildingId);
   }

   public static Component upgradeLevelTranslationFull(int level) {
      return Component.translatable("building.upgrade_level." + level).withColor(Colors.BUILDING_UPGRADE_LEVEL);
   }

   public static Component upgradeLevelTranslation(int level) {
      return Component.literal(String.valueOf(level)).withColor(Colors.BUILDING_UPGRADE_LEVEL);
   }
}
