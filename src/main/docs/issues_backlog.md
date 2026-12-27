### Critical

### High priority

* Farmer missing hoe notification may not be showing
* Farmers do no till farmland yet
* Farmers seem to not be replanting new seeds
* Bounds worksites should have a button in the info tab to Visualize Bounds for 30 seconds
* Farmers do not harvest and replant block crops yet (Melons, Pumpkins, Cocoa Beans, Sugar Cane)

### Medium Priority

2. Toasts: The achievement-like toasts are a little bulky to look at, especially for less important notifications - e.g.
   returning visitors, visitors ready to join, etc. We may need a lighter-weight toast of some kind, I was thinking
   maybe a top-left white text message + audio cue (we could have different audio cues for different things), kind of
   like Rimworld
4. Standardize movement speed
   * we need to standardize (i.e. introduce constants for) movement speeds.
     * stroll
     * walk
     * jog
     * sprint
7. Merchant visitors become scheduled settlement events instead of random visitors
   * I think this means we should also add a SettlementEventScheduler class that behaves like rimworld. It's able to
     schedule events every few days at a carefully controlled interval. Event scheduling will be important for raids
     later on.
8. Warning toasts for: missing worksites, missing animals, missing work blocks (crafting tables, furnaces beehives, etc)
9. Villager nametag icon notifications
   * Villagers should display icons in their nametag (much like they do with hearts and hunger icons) when they are in a
     certain state.
   * Missing tools notifications
     * Clicking on them
     * Could potentially replace toast notifications for missing tools, and would be way less noisy. It might even mean
       we don't need to convert to a lighter toast widget
   * Happiness icons
     * Smiley face icon when happy, agitated and unhappy face icons too
10. Toast message if another player is talking to a villager

### Low priority
