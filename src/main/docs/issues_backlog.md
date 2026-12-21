### High priority

1. Visitors need a way to eat.
   * Perhaps they can buy food from food vendors? This relies on food vendors retaining some food, which they do not
     currently. Maybe they can purchase food from the storehouse?
2. We should remove stone and wood BuildingRequirements, and just have space requirements instead
3. Ranchers do not milk cows yet. We need to add the work task.
4. Traders need to be able to buy and sell more items, especially the type of items that the village produces
5. Trade Menu: The selling items menu can be confusing. Dragging items onto slots should not be supported. Instead, you
   should always click the slot to buy or sell.
   * Clicking on a buy slot buys 1 or more items and adds them to your carried stack, if possible (as it works
     currently).
     * If the player cannot afford to purchase even just one item from a particular slot, the slot should be greyed
       out.
   * Clicking on a sell stack should sell one or more matching items from your inventory, if any are available.
     * If the player has no matching items in their inventory, the slow should be greyed out.
6. Building bounds for remaining worksites (mine, quarry, fishing site, crop farm)
   * It would make sense for these worksites to have fixed bounds. We need to think about the best way to support
     possibly auto-calculated bounds for Fishing Sites, Mines, and Crop Farms. Possibly we can still use the enclosed
     pen check (not for Fishing Sites)?
7. Mood debuff when hurt
   * Hurt mood modifier condition:
     * If health between 15 and 19
       * add memory "Hurt: -5"
     * If health between 7 and 14
       * add memory "Injured: -12"
     * If health between 1 and 6
       * add memory "Severely injured: -20"
   * We might also want to change villager health regeneration to work just like the player (full hunger/saturation
     based) so that injury mood debuffs last longer
8. Town Hall UI Tax Rate tab
   * arrow selector buttons that change the tax rate for each social class
     * defaults:
       * commoners pay no tax (tax is completely opt-in until you get patricians)
       * patricians pay moderate tax
       * nobleman pay moderate tax
9. "Building Level X" UI tooltip
   * They should show the breakdown of what benefits the building level gives (e.g. +10 visitor impression, +50%
     experience gain)
   * We'll probably need a dedicated widget for this. The entire breakdown tooltip should be built from a
     `Supplier<Tooltip>` field added to BuildingRequirement
10. Merge in soldier patrols from the separate git branch

### Medium Priority

1. Villager Screen should display the villager's social status somewhere
2. Toasts: The achievement-like toasts are a little bulky to look at, especially for less important notifications - e.g.
   returning visitors, visitors ready to join, etc. We may need a lighter-weight toast of some kind, I was thinking
   maybe a top-left white text message + audio cue (we could have different audio cues for different things), kind of
   like Rimworld
3. Food vendors should import food for residents to eat (or possibly maintain)
4. Standardize movement speed
   * we need to standardize (i.e. introduce constants for) movement speeds.
     * stroll
     * walk
     * jog
     * sprint
5. Enhance tavern mood buff
   * It should trigger when the villager is standing in a tavern (not just when they go to visit it) and is Idle
   * It should scale with tavern building upgrade
   * Should work the same way for Church and Garden
6. Town Hall - change settlement name text box

### Low priority

1. Patch sapling growth so that they don't grow if a villager is too close (to prevent leaves growing over and trapping
   the lumberjack)
2. Notification for merchants
