package com.uncreated.civilized.entity.renderer;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.villagerinfo.VillagerOccupation;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class CivilizedVillagerRenderState extends HumanoidRenderState {

   public VillagerOccupation occupation;
   @Nullable
   public Component villagerName;
   public Component title;
   public Component currentActivity;
   public Identifier skin;
   public Identifier hair;
   public Identifier eyes;
   public Identifier clothing;
   public boolean sleepingOnFloor;
   public boolean useSlimArmsPlayerModel;
   public boolean isChild;
   public float health;
   public float maxHealth;
   public boolean tagsVisible;

    public CivilizedVillagerRenderState() {

   }
}
