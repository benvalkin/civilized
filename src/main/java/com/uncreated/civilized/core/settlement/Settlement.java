package com.uncreated.civilized.core.settlement;

import static com.uncreated.civilized.CivilizedMod.CIVILIZED_MOD_ID;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.bounds.BuildingBounds;
import com.uncreated.civilized.ui.style.Colors;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

@Getter
@Builder
public class Settlement {

   private static final StreamCodec<ByteBuf, List<UUID>> CITIZEN_IDS_CODEC =
         UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list());

   // The stream decoder reference
   public static Settlement decode(FriendlyByteBuf buffer) {
      return Settlement.builder()
            .settlementId(buffer.readUUID())
            .dimension(buffer.readResourceKey(Registries.DIMENSION))
            .ownerId(buffer.readUUID())
            .displayName(buffer.readUtf())
            .citizenIds(CITIZEN_IDS_CODEC.decode(buffer))
            .settlementLevel(SettlementLevel.valueOf(buffer.readInt()))
            .bounds(SettlementBounds.decode(buffer))
            .state(SettlementState.fromNbt(Objects.requireNonNull(buffer.readNbt())))
            .build();
   }

   // The stream encoder reference
   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(settlementId);
      buffer.writeResourceKey(dimension);
      buffer.writeUUID(ownerId);
      buffer.writeUtf(displayName);
      CITIZEN_IDS_CODEC.encode(buffer, citizenIds);
      buffer.writeInt(settlementLevel.getLevel());
      bounds.encode(buffer);
      buffer.writeNbt(state.toNbt());
   }

   public static final String FIELD_SETTLEMENT_ID = "settlement_id";
   public static final String FIELD_DIMENSION = "dimension";
   public static final String FIELD_OWNER_ID = "owner_id";
   public static final String FIELD_DISPLAY_NAME = "display_name";
   public static final String FIELD_LIST_CITIZENS = "list_citizens";
   public static final String FIELD_LIST_ITEM_CITIZEN_ID = "list_item_citizen_id";
   public static final String FIELD_SETTLEMENT_LEVEL = "settlement_level";
   public static final String FIELD_ORIGIN_POS = "origin_pos";
   public static final String FIELD_LOWER_CORNER_POS = "lower_corner_pos";
   public static final String FIELD_UPPER_CORNER_POS = "upper_corner_pos";
   public static final int DISPLAY_NAME_MAX_LENGTH = 32;
   public static final String FIELD_ADDITIONAL_DATA = "additional_data";

   private UUID settlementId;
   private ResourceKey<Level> dimension;
   private UUID ownerId;
   @Setter
   private String displayName;
   @Builder.Default
   private List<UUID> citizenIds = new ArrayList<>();
   @Builder.Default
   public SettlementLevel settlementLevel = SettlementLevel.OUTPOST;
   private SettlementBounds bounds;
   @Builder.Default
   private SettlementState state = new SettlementState();

   public Settlement.Packet toPacket() {
      return new Settlement.Packet(this, StoreOperation.UPDATE);
   }

   public Settlement.Packet toPacket(StoreOperation operation) {
      return new Settlement.Packet(this, operation);
   }

   public void copyFrom(Settlement other) {
      settlementId = other.settlementId;
      dimension = other.dimension;
      ownerId = other.ownerId;
      displayName = other.displayName;
      citizenIds = other.citizenIds; // TECHDEBT: this is sus if we are saving the list reference anywhere
      settlementLevel = other.settlementLevel;
      bounds = other.bounds;
      state = other.state;
   }

   public String toStringLite() {
      return String.format("{settlementId: %s displayName: %s, pop: %s}", settlementId, displayName, citizenIds.size());
   }

   public MutableComponent displayNameTranslation() {
      return displayNameTranslation(true);
   }

   public MutableComponent displayNameTranslation(boolean colored) {
      MutableComponent str = Component.literal(displayName);
      if (colored)
         return str.withColor(Colors.SETTLEMENT_NAME);

      return str;
   }

   public MutableComponent displayNameTranslationExtended() {
      return Component.translatable("settlement.display_name_extended", displayName, settlementLevel.translation());
   }

   public record Packet(Settlement settlement, StoreOperation storeOperation) implements CustomPacketPayload {

      public static final CustomPacketPayload.Type<Settlement.Packet> SYNC_TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CIVILIZED_MOD_ID, "sync_settlement"));

      public static StreamCodec<FriendlyByteBuf, Settlement.Packet> STREAM_CODEC =
            StreamCodec.ofMember(Settlement.Packet::encode, Settlement.Packet::decode);

      public static Settlement.Packet decode(FriendlyByteBuf buffer) {
         return new Settlement.Packet(Settlement.decode(buffer), buffer.readEnum(StoreOperation.class));
      }

      public void encode(FriendlyByteBuf buffer) {
         settlement.encode(buffer);
         buffer.writeEnum(storeOperation);
      }

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return SYNC_TYPE;
      }
   }

   public static String generateRandomName() {
      return switch (new Random().nextInt(12)) {
      case 0 -> "Blizzhollow";
      case 1 -> "Chalbay";
      case 2 -> "Dustcross";
      case 3 -> "Relminster";
      case 4 -> "Geldarch";
      case 5 -> "Chimerket";
      case 6 -> "Faergamble";
      case 7 -> "Misthollow";
      case 8 -> "Faunacre";
      case 9 -> "Knightbridge";
      case 10 -> "Emberham";
      case 11 -> "Millmeadow";
      default -> "Newhaven";
      };
   }

   public void recalculateSettlementBounds(BlockPos settlementOrigin, Set<Building> buildings) {
      bounds = calculateBounds(settlementOrigin, buildings.stream().map(Building::getBounds).toList());
   }

   public static SettlementBounds calculateBounds(BlockPos settlementOrigin, Collection<BuildingBounds> buildings) {
      if (buildings.isEmpty())
         return new SettlementBounds(settlementOrigin);

      BlockPos minBuildingCorner = null;
      BlockPos maxBuildingCorner = null;
      for (BuildingBounds building : buildings) {
         if (minBuildingCorner == null)
            minBuildingCorner = building.getLowerCorner();
         else
            minBuildingCorner = min(minBuildingCorner, building.getLowerCorner());

         if (maxBuildingCorner == null)
            maxBuildingCorner = building.getUpperCorner();
         else
            maxBuildingCorner = max(maxBuildingCorner, building.getUpperCorner());
      }

      return SettlementBounds.fromBuildingCorners(settlementOrigin, minBuildingCorner, maxBuildingCorner);
   }

   private static BlockPos min(BlockPos a, BlockPos b) {
      return new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
   }

   private static BlockPos max(BlockPos a, BlockPos b) {
      return new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
   }
}
