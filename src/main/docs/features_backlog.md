1. Beauty System
   * Very similar to rimworld
   * Villagers get a mood buff (ticked every 10 seconds) if:
     * They are near
     * Their home has a high beauty level
   * Carpets, flowers, plants, flower pots, and other decorations count towards beauty, just like rimworld
     * For example: flowers: +5, carpets: +3, leaves +1, stone bricks/polished stone: +1, non-grassy dirt/coarse dirt,
       -1
     * Items/blocks from other mods can also be supported
2. Bespoke fine/lavish meal items
   * We should add a handful of bespoke food items are relatively easy to craft with vanilla ingredients and provide 8+
     and 12+ hunger.
     * These are basically equivalent to Rimworld's Fine and Lavish meals
     * Need some ideas for what they could be. Some possible ideas:
       * Fine meals (roughly 2 different ingredients, 2-4 items total):
         * Beef Stew
         * Chicken Broth
         * Vegetable Soup
         * Pork Pie
       * Lavish (roughly 4 different ingredients, 4-6 items total)
         * Steak and Vegetables
         * Chicken Roast
         * Stuffed Roll
         * Fish Platter
   * These food items should use vanilla ingredients and fit in well with Farmer's Delight.
   * We could potentially lower the threshold for the "Ate fine meal" mood buff to 6 hunger, so that bread/cooked
     meats/baked potatoes (which need to be prepared by a baker or butcher) give a mood buff. Maybe even three levels of
     mood buff (one for each social class): fulfilling meal (+5), fine meal (+8), lavish meal (+12)
3. Church + Priest
   * Priest role needs behaviours and benefits
     * Definitely villagers should visit the church to get a long-lasting mood buff
     * Priest goes to speak at a lectern in the church in the afternoon. Any villagers in the church gain a "Good
       sermon"
4. Player command item for commanding drafted soldiers
   * You should be able to order soldiers around using a command scepter/staff item, kind of like an RTS
     * Right-click a soldier select them (shift+right-click to select multiple soldiers).
     * Right-click again on a block to order drafted soldiers to move there
       * Holding right-click and dragging orders soldiers to move into a line formation, like an RTS game
     * Right-click again on a mob to attack it
     * Left click to fall-in/follow player
     * Shift+right-click again on a drafted soldier to deselect them
     * Shift+right click in the air/on a block to bring up the battalion menu
   * Each staff item represents a single 'battalion' and persists its selected soldiers
     * Adding a soldier to a battalion removes them from any existing battalion
   * Battalion menu
     * Allows you change combat aspects
       * Attack maneuver: Charge|Hold the line
       * Attack policy: Attack on sight|Return fire|Do not engage
     * Selected soldiers list:
       * Add and remove soldiers from the battalion
     * Draft/undraft selected soldiers
     * Battalion Name: text box to change the battalion's name (immediate update)
5. NPC villages that spawn in the world
   * Uses the jigsaw structure system, same as vanilla villages
   * Probably need a mandatory "baseplate" structure, which is guaranteed to spawn and contains the town hall + town
     square
6. Diplomacy with other villages
   * TBC - depends on how NPC villages turn out
7. Trade routes to other villages
   * TBC - depends on how NPC villages turn out
8. Bandit raid event
   * Bandits spawn outside the settlement. They appear to "prepare for a while and then attack". Attacking a bandit
     first causes them to attack immediately.
   * During a raid event, civilians run and hide in their homes after seeing a raider
   * Bandits attack by making their way into the settlement all at once. Each bandit targets a random chest (may or may
     not have items). If they encounter soldiers or allied players, they will attack the soldier/player instead. Bandits
     never attack unarmed civilians, but may retaliate against any mob that attacks them.
     * If uncontested, they will fill their workInventory with entire ItemStacks taken from the chests.
     * Once every chest in the village has been looted or is empty, or when >10 minutes pass, the raid ends and the
       bandits
       retreat and despawn.
     * If the bandits take too many casualties (routed or dead), the raid retreats.
9. Children need a way to learn
   * Perhaps to start off with, they can just get a ObserveWork behaviour where during the day they go and pick a
     random skill (that has at least 1 relevant professional in the village), and they just go and follow that villager
     around while they work.
     * They have a 50% chance to go and watch a skill they've already started learning (non-zero XP)
10. Item tooltips (especially for buildings)
    * Each item added by the mod needs a tooltip explaining what it does, and it should also list any modifiers added by
      the building (e.g. "+5 visitor impression"). For buildings
      deeds, the tooltip supplier should probably live in the corresponding BuildingType (this will also make it
      reusable elsewhere)
