package com.uncreated.civilized.ui.menu.building.residence.tabs;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;
import com.uncreated.civilized.core.beauty.BeautyLevel;
import com.uncreated.civilized.core.settlement.ClientSettlementsStore;
import com.uncreated.civilized.core.settlement.tax.TaxRate;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.Gender;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.ui.components.widget.SocialDevelopmentProgressWidget;
import com.uncreated.civilized.ui.components.widget.TaxBreakdownWidget;
import com.uncreated.civilized.ui.context.BuildingScreenContext;
import com.uncreated.civilized.ui.menu.building.ABuildingScreenTab;
import com.uncreated.civilized.ui.menu.building.IBuildingInfoTab;
import com.uncreated.civilized.ui.menu.building.widgets.BuildingLevelWidget;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.ITabHost;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;

public class ResidenceInfoTab extends ABuildingScreenTab implements IBuildingInfoTab {

   private static final int TOP = 20;
   private static final int LINE_HEIGHT = 12;

   private Set<VillagerInfo> occupants = Set.of();
   @Nullable
   private VillagerInfo householdRepresentative;
   @Nullable
   private SocialDevelopmentProgressWidget socialDevelopmentProgress;
   @Nullable
   private TaxBreakdownWidget taxBreakdown;

   private BuildingLevelWidget buildingLevelWidget;

   public ResidenceInfoTab(ITabHost tabHost, Font font, BuildingScreenContext context) {
      super(tabHost, font, Component.translatable("menu.building.info.tab.heading"), context);
      refresh();
   }

   @Override
   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);

      int y = getY() + TOP;
      boolean isFamilyHome = context.building().getBuildingType().isFamilyResidence();

      if (isFamilyHome && householdRepresentative != null) {
         drawLine(
               graphics,
               Component.translatable("menu.building.residence.household", householdRepresentative.getLastName()),
               y);
         y += LINE_HEIGHT;
      }

      drawLine(graphics, Component.translatable("menu.building.residence.residents.count", occupants.size()), y);
      y += LINE_HEIGHT;

      Float lastKnownBeauty = context.building().getLastKnownBeauty();
      if (lastKnownBeauty != null) {
         BeautyLevel beautyLevel = BeautyLevel.fromBeautyValue(lastKnownBeauty);
         drawLine(graphics, Component.translatable("menu.building.residence.beauty", beautyLevel.translation()), y);
         y += LINE_HEIGHT;
      }

      if (isFamilyHome && householdRepresentative != null) {
         Component className =
               VillagerInfo.getSocialClassTranslation(householdRepresentative.getSocialClass())
                     .copy()
                     .withColor(Colors.SOCIAL_CLASS);
         drawLine(graphics, Component.translatable("menu.building.residence.social_class", className), y);
         y += LINE_HEIGHT;

         if (socialDevelopmentProgress != null) {
            drawLine(graphics, socialDevelopmentLabel(), y);
            socialDevelopmentProgress.setY(y - 2);
            socialDevelopmentProgress.extractRenderState(graphics, mouseX, mouseY, partialTicks);
            y += LINE_HEIGHT;
         }

         if (taxBreakdown != null) {
            taxBreakdown.setY(y);
            taxBreakdown.extractRenderState(graphics, mouseX, mouseY, partialTicks);
         }
      }

      buildingLevelWidget.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   private void drawLine(GuiGraphicsExtractor graphics, Component text, int y) {
      graphics.text(font, text, getX(), y, Colors.MENU_TEXT_DARK, false);
   }

   private static Component socialDevelopmentLabel() {
      return Component.translatable("menu.building.residence.social_development_progress");
   }

   @Override
   public List<? extends GuiEventListener> children() {
      return List.of();
   }

   @Override
   public void refresh() {
      this.occupants = ClientVillagerStore.INSTANCE.getOccupants(context.building().getBuildingId());
      // recreated in case the building was upgraded
      buildingLevelWidget =
            new BuildingLevelWidget(font, getX(), getBottom() - 13, "menu.building.info.level", context.building());

      householdRepresentative =
            occupants.stream()
                  .filter(v -> !v.isChild())
                  .min(Comparator.comparingInt((VillagerInfo v) -> v.getGender() == Gender.MALE ? 0 : 1))
                  .orElse(null);

      boolean isFamilyHome = context.building().getBuildingType().isFamilyResidence();
      if (isFamilyHome && householdRepresentative != null
            && householdRepresentative.getSocialClass() < VillagerInfo.MAX_SOCIAL_CLASS_LEVEL) {
         socialDevelopmentProgress = createSocialDevelopmentProgressWidget();
      } else
         socialDevelopmentProgress = null;

      if (isFamilyHome && householdRepresentative != null)
         taxBreakdown = createTaxBreakdownWidget(householdRepresentative.getSocialClass());
      else
         taxBreakdown = null;
   }

   private SocialDevelopmentProgressWidget createSocialDevelopmentProgressWidget() {
      // widget is positioned after the label text "Next class progress:"
      int x = getX() + font.width(socialDevelopmentLabel()) + font.width(" ");
      return new SocialDevelopmentProgressWidget(font, x, getY(), householdRepresentative).lightMode();
   }

   private TaxBreakdownWidget createTaxBreakdownWidget(int socialClass) {
      TaxRate taxRate =
            ClientSettlementsStore.INSTANCE.find(context.building().getSettlementId())
                  .map(settlement -> settlement.getState().getTaxRate(socialClass))
                  .orElse(TaxRate.MODERATE);
      return new TaxBreakdownWidget(font, getX(), getY(), occupants, taxRate).lightMode();
   }
}
