package com.uncreated.civilized.item;

import java.util.function.Consumer;

import com.uncreated.civilized.client.BuildingDeedClientHandler;
import com.uncreated.civilized.core.building.BuildingType;
import com.uncreated.civilized.ui.style.Colors;

import lombok.Getter;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public class BuildingDeedItem extends Item {

   @Getter
   private final BuildingType buildingType;

   public BuildingDeedItem(Properties properties, BuildingType buildingType) {
      super(properties);
      this.buildingType = buildingType;
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      if (!level.isClientSide())
         return InteractionResult.PASS;

      return BuildingDeedClientHandler.use(buildingType, level, player);
   }

   @Override
   public void appendHoverText(
         ItemStack stack,
         TooltipContext context,
         TooltipDisplay display,
         Consumer<Component> tooltipComponents,
         TooltipFlag tooltipFlag) {

      String key = descriptionTranslationKey();
      if (!Language.getInstance().has(key))
         return;

      tooltipComponents.accept(Component.translatable(descriptionTranslationKey()).withColor(Colors.TEXT_LIGHT_MUTED));
   }

   private String descriptionTranslationKey() {
      return "civilized.building." + buildingType.name() + ".description";
   }
}
