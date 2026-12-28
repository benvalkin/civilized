package com.uncreated.civilized.ui.menu.building.worksite.animalfarm.tabs;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.uncreated.civilized.core.building.state.animalfarm.CowFarmState;
import com.uncreated.civilized.networking.packets.SetMilkBucketLimit;
import com.uncreated.civilized.ui.components.SlotFrameRenderer;
import com.uncreated.civilized.ui.components.widget.ItemQuantitySelectorWidget;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ATab;
import com.uncreated.civilized.ui.tabs.ITabHost;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class CowFarmInfoTab extends AnimalFarmInfoTab {

   private final ItemQuantitySelectorWidget milkBucketLimit;

   public CowFarmInfoTab(
         ITabHost tabHost,
         Font font,
         BuildingScreenContext context,
         Function<ITabHost, ATab> createAnimalFoodTab) {
      super(tabHost, font, context, createAnimalFoodTab);

      CowFarmState cowFarmState = (CowFarmState) context.building().getState();
      milkBucketLimit =
            new ItemQuantitySelectorWidget(
                  getX() + width / 2 + 1,
                  getBottom() - 58,
                  new ItemStack(Items.MILK_BUCKET),
                  cowFarmState.getMilkBucketLimit(),
                  newLimit -> ClientPacketDistributor
                        .sendToServer(new SetMilkBucketLimit(context.building().getBuildingId(), newLimit)))
                  .allowZeroQuantity();
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);

      graphics.text(
            font,
            Component.translatable("menu.building.worksite.cow_farm.milk_bucket_limit.heading"),
            getX() + width / 2,
            getBottom() - 70,
            Colors.MENU_TEXT_DARK,
            false);

      SlotFrameRenderer.render(graphics, milkBucketLimit.getX(), milkBucketLimit.getY());
      milkBucketLimit.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      List<GuiEventListener> children = new ArrayList<>(super.children());
      children.add(milkBucketLimit);
      return children;
   }
}
