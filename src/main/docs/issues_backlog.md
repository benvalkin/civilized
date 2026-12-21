### High priority

1. Visitors need a way to eat.
   * Perhaps they can buy food from food vendors? This relies on food vendors retaining some food, which they do not
     currently. Maybe they can purchase food from the storehouse?
4. Traders need to be able to buy and sell more items, especially the type of items that the village produces
6. Building bounds for remaining worksites (mine, quarry, fishing site, crop farm)
   * It would make sense for these worksites to have fixed bounds. We need to think about the best way to support
     possibly auto-calculated bounds for Fishing Sites, Mines, and Crop Farms. Possibly we can still use the enclosed
     pen check (not for Fishing Sites)?
7. "Building Level X" UI tooltip
   * They should show the breakdown of what benefits the building level gives (e.g. +10 visitor impression, +50%
     experience gain)
   * We'll probably need a dedicated widget for this. The entire breakdown tooltip should be built from a
     `Supplier<Tooltip>` field added to BuildingRequirement
8. Merge in soldier patrols from the separate git branch
9. No crafting recipes for items, making survival play impossible
10. Having children should no longer depend on building level. Instead, it should depend on happiness - only Content or Happy parents
    should be able to have children

### Medium Priority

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
7. Merchant visitors become scheduled settlement events instead of random visitors
   * I think this means we should also add a SettlementEventScheduler class that behaves like rimworld. It's able to
     schedule events every few days at a carefully controlled interval. Event scheduling will be important for raids
     later on.

### Low priority

1. Patch sapling growth so that they don't grow if a villager is too close (to prevent leaves growing over and trapping
   the lumberjack)
