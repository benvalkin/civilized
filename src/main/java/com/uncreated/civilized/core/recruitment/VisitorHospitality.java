package com.uncreated.civilized.core.recruitment;

import java.util.Optional;

import lombok.Getter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

@Getter
public class VisitorHospitality {

   public static final StreamCodec<FriendlyByteBuf, VisitorHospitality> STREAM_CODEC =
         StreamCodec.ofMember(VisitorHospitality::encode, VisitorHospitality::decode);

   public static final StreamCodec<FriendlyByteBuf, VisitorHospitality> NULLABLE_STREAM_CODEC =
         VisitorHospitality.STREAM_CODEC.apply(ByteBufCodecs::optional)
               .map(optional -> optional.orElse(null), Optional::ofNullable);

   public static final float DAILY_CAP = 10;
   public static final int WELCOME_BONUS = 3;
   public static final int GIFT_BONUS = 5;
   public static final int FESTIVAL_BONUS = 10;

   private static final String FIELD_POINTS = "points";
   private static final String FIELD_GAINED_TODAY = "gained_today";
   private static final String FIELD_GAINED_DURING_VISIT = "gained_during_visit";
   private static final String FIELD_DAY = "day";
   private static final String FIELD_WELCOMED = "welcomed";
   private static final String FIELD_RECEIVED_GIFT = "received_gift";

   private float points;
   private float gainedToday;
   private float gainedDuringVisit;
   private long day;
   private boolean welcomed;
   /** Whether they've been given food, coins etc. this visit, depending on what they ask for */
   private boolean receivedGift;

   public int getWholePoints() {
      return (int) points;
   }

   /**
    * Adds accumulated hospitality points to this visitor. This overload respects and counts toward the daily
    * hospitality limit.
    */
   public void award(float amount, long today) {
      if (today != day) {
         day = today;
         gainedToday = 0;
      }

      float gained = Math.min(amount, DAILY_CAP - gainedToday);
      if (gained <= 0)
         return;

      points += gained;
      gainedToday += gained;
      gainedDuringVisit += gained;
   }

   /** Overload for {@link #award} that disregards and does not count towards the daily hospitality limit. */
   public void awardUncapped(float amount) {
      points += amount; // todo: I think we should increment gainedToday here but just not the daily limit
      gainedDuringVisit += amount;
   }

   public void restorePoints(float points) {
      this.points = points;
   }

   public void resetPerVisitPoints() {
      this.gainedDuringVisit = 0;
      this.gainedToday = 0;
   }

   /** @return false if they had already been welcomed this visit */
   public boolean welcome(float amount) {
      if (welcomed)
         return false;

      welcomed = true;
      awardUncapped(amount);
      return true;
   }

   /** @return false if they had already received a gift this visit */
   public boolean receiveGift(float amount) {
      if (receivedGift)
         return false; // todo: I think we should rather use a quest flag to keep track of gifts

      receivedGift = true;
      awardUncapped(amount);
      return true;
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeFloat(points);
      buffer.writeFloat(gainedToday);
      buffer.writeFloat(gainedDuringVisit);
      buffer.writeVarLong(day);
      buffer.writeBoolean(welcomed);
      buffer.writeBoolean(receivedGift);
   }

   public static VisitorHospitality decode(FriendlyByteBuf buffer) {
      VisitorHospitality hospitality = new VisitorHospitality();
      hospitality.points = buffer.readFloat();
      hospitality.gainedToday = buffer.readFloat();
      hospitality.gainedDuringVisit = buffer.readFloat();
      hospitality.day = buffer.readVarLong();
      hospitality.welcomed = buffer.readBoolean();
      hospitality.receivedGift = buffer.readBoolean();
      return hospitality;
   }

   /** Updates the client's copy in place, since the dialogue already holds a reference to it. */
   public void copyFrom(VisitorHospitality other) {
      points = other.points;
      gainedToday = other.gainedToday;
      gainedDuringVisit = other.gainedDuringVisit;
      day = other.day;
      welcomed = other.welcomed;
      receivedGift = other.receivedGift;
   }

   public CompoundTag toNbt() {
      CompoundTag tag = new CompoundTag();
      tag.putFloat(FIELD_POINTS, points);
      tag.putFloat(FIELD_GAINED_TODAY, gainedToday);
      tag.putFloat(FIELD_GAINED_DURING_VISIT, gainedDuringVisit);
      tag.putLong(FIELD_DAY, day);
      tag.putBoolean(FIELD_WELCOMED, welcomed);
      tag.putBoolean(FIELD_RECEIVED_GIFT, receivedGift);
      return tag;
   }

   public static VisitorHospitality fromNbt(CompoundTag tag) {
      VisitorHospitality hospitality = new VisitorHospitality();
      hospitality.points = tag.getFloatOr(FIELD_POINTS, 0F);
      hospitality.gainedToday = tag.getFloatOr(FIELD_GAINED_TODAY, 0F);
      hospitality.gainedDuringVisit = tag.getFloatOr(FIELD_GAINED_DURING_VISIT, 0F);
      hospitality.day = tag.getLongOr(FIELD_DAY, 0L);
      hospitality.welcomed = tag.getBooleanOr(FIELD_WELCOMED, false);
      hospitality.receivedGift = tag.getBooleanOr(FIELD_RECEIVED_GIFT, false);
      return hospitality;
   }
}
