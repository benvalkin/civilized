package com.uncreated.civilized.ui.menu.villager.tabs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import com.uncreated.civilized.core.building.ClientBuildingStore;
import com.uncreated.civilized.core.recruitment.Impression;
import com.uncreated.civilized.core.recruitment.ImpressionRequirement;
import com.uncreated.civilized.core.recruitment.VisitorHospitality;
import com.uncreated.civilized.core.villagerinfo.ClientVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.ui.components.IListViewBuilder;
import com.uncreated.civilized.ui.components.ScrollListView;
import com.uncreated.civilized.ui.components.widget.CompactImpressionWidget;
import com.uncreated.civilized.ui.components.widget.MoodBarWidget;
import com.uncreated.civilized.ui.components.widget.SocialDevelopmentProgressWidget;
import com.uncreated.civilized.ui.menu.villager.MoodModifierRowWidget;
import com.uncreated.civilized.ui.menu.villager.VillagerScreenContext;
import com.uncreated.civilized.ui.style.Colors;
import com.uncreated.civilized.ui.tabs.TabCoords;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;

/** Displays the villager's mood and all active mood modifiers in detail. */
public class MoodTab extends AVillagerPanelTab {

   private static final int HEADING_GAP = 6;
   private static final int PROGRESS_GAP = 4;

   private final CivilizedVillager villager;
   private final VillagerScreenContext context;
   private final MoodBarWidget moodBar;
   private final SocialDevelopmentProgressWidget socialDevelopmentProgress;
   @Nullable
   private CompactImpressionWidget impressionWidget;

   private List<ActiveMoodModifier> modifiers = List.of();
   @Nullable
   private ScrollListView<ActiveMoodModifier, MoodModifierRowWidget> modifierList;

   public MoodTab(TabCoords tabCoords, Font font, CivilizedVillager villager, VillagerScreenContext context) {
      super(tabCoords, font);
      this.villager = villager;
      this.context = context;
      int barY = getY() + PADDING + font.lineHeight + HEADING_GAP;
      int progressWidth = SocialDevelopmentProgressWidget.widgetMaxWidth(font);
      int barWidth = width - PADDING * 2 - progressWidth - PROGRESS_GAP;
      this.moodBar = new MoodBarWidget(font, getX() + PADDING, barY, barWidth, villager);
      this.socialDevelopmentProgress =
            new SocialDevelopmentProgressWidget(font, getRight() - PADDING - progressWidth, barY, villager.getInfo());
   }

   @Override
   public void refresh() {
      impressionWidget = createVisitorImpressionWidget();
      modifiers = new ArrayList<>(context.moodModifiers());
      // biggest effects first
      modifiers.sort(Comparator.comparingInt(modifier -> -Math.abs(modifier.value())));
      modifierList = createModifierList();
   }

   private @Nullable CompactImpressionWidget createVisitorImpressionWidget() {
      VillagerInfo info = villager.getInfo();
      VisitorHospitality hospitality = context.hospitality();
      UUID settlementId = info.getVisitingSettlementId();
      if (hospitality == null || settlementId == null
            || info.getNpcRole().recruitTier() == ImpressionRequirement.NOT_RECRUITABLE)
         return null;

      Impression visitorImpression =
            Impression.compute(
                  info,
                  hospitality,
                  villager.getMood().currentMoodLevel(),
                  settlementId,
                  ClientBuildingStore.INSTANCE,
                  ClientVillagerStore.INSTANCE);
      int impressionWidth = CompactImpressionWidget.widgetMaxWidth(font);
      // lined up with the text of the social development progress
      int y = moodBar.getY() + 2;
      return new CompactImpressionWidget(
            font,
            getRight() - PADDING - impressionWidth,
            y,
            impressionWidth,
            info,
            visitorImpression);
   }

   private ScrollListView<ActiveMoodModifier, MoodModifierRowWidget> createModifierList() {
      int listTop = listTop();
      return new ScrollListView<>(
            getX() + PADDING,
            listTop,
            width - PADDING * 2,
            getBottom() - PADDING - listTop,
            MoodModifierRowWidget.HEIGHT,
            new IListViewBuilder<>() {
               @Override
               public List<ActiveMoodModifier> provideModelData() {
                  return modifiers;
               }

               @Override
               public MoodModifierRowWidget buildElementWidgetFromModel(
                     int elementIndex,
                     ActiveMoodModifier modifier,
                     int elementX,
                     int elementY,
                     int elementWidth,
                     int elementHeight,
                     int elementSpacing) {
                  return new MoodModifierRowWidget(elementX, elementY, elementWidth, font, modifier);
               }
            });
   }

   private int listTop() {
      return moodBar.getBottom() + HEADING_GAP;
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      graphics.text(
            font,
            Component.translatable("menu.villager.tab.mood"),
            getX() + PADDING,
            getY() + PADDING,
            Colors.TEXT_LIGHT);

      if (modifiers.isEmpty())
         graphics.text(
               font,
               Component.translatable("menu.villager.mood.empty", villager.getInfo().getFirstName()),
               getX() + PADDING,
               listTop(),
               Colors.TEXT_LIGHT_MUTED);
      else if (modifierList != null)
         modifierList.extractRenderState(graphics, mouseX, mouseY, partialTick);

      if (impressionWidget != null)
         impressionWidget.extractRenderState(graphics, mouseX, mouseY, partialTick);
      else
         socialDevelopmentProgress.extractRenderState(graphics, mouseX, mouseY, partialTick);
      // drawn last, so that its tooltip isn't covered by the list
      moodBar.extractRenderState(graphics, mouseX, mouseY, partialTick);
   }

   @Override
   public List<? extends GuiEventListener> children() {
      if (modifiers.isEmpty() || modifierList == null)
         return List.of(moodBar);

      return List.of(moodBar, modifierList);
   }
}
