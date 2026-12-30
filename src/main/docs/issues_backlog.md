### Critical

### High priority

1. Roof with trapdoor fails enclosed space requirement (shows when viewing the establish building screen)
3. I didn't see a notification or chat message when a visitor/citizen started dating
4. Townhouse sign does not display resident count
5. Farmer does not seem to be tilling soil
6. When delivering goods to a building, villagers sometimes seem to pathfind away from where their destination building

### Medium Priority

4. Standardize movement speed
   * we need to standardize (i.e. introduce constants for) movement speeds.
     * stroll
     * walk
     * jog
     * sprint
9. Villager nametag icon notifications
   * Villagers should display icons in their nametag (much like they do with hearts and hunger icons) when they are in a
     certain state.
   * Missing tools notifications
     * Clicking on them
     * Could potentially replace toast notifications for missing tools, and would be way less noisy. It might even mean
       we don't need to convert to a lighter toast widget
   * Happiness icons
     * Smiley face icon when happy, agitated and unhappy face icons too
11. Farmers do not harvest and replant block crops yet (Melons, Pumpkins, Cocoa Beans, Sugar Cane)
13. Export Controls
    * i) survival, the storehouse is not intuitively a that the player builds at the start of their colony - usually
      they'll build several worker buildings first. We should make it so that certain buildings (e.g. baker) can look
      inside other buildings to find ingredients and tools. E.g.: Baker can take wheat from the Farmer's chests, Miner
      can take tools from the Toolsmith's chest
    * ii) this also means that we might want to rethink if buildings should always export all buildings in their chests.
      It would be better if they actually don't by default, and you can tell them which items to export via a menu.
      * There would a 'Storehouse' tab in the building menu with the following be buttons saying:
        * Keep everything
        * Take everything
        * Take matching items: <ingredient filter list, with adjustable amounts>
        * Keep matching items: <ingredient filter list>
      * This feature would solve the current problem of villagers exporting the tools that they just imported, and also
        allow bakers and butchers to become useful early-game food vendors (currently they would be unable to because
        their stock is always empty because they export everything).
14. DB syncing: Finally fix clients being able to push changes that completely overwrite the server's
    * Clients should not be able to do this. We should use dedicated packets instead. Clients should not be able to sync
      anything to the server. Only the server should be able to sync to clients.
15. Residence Info Tab should display lastKnownBeauty
    * This issue is kind of blocked by issue 14, since lastKnownInfo is highly senstive to being overwritten by the
      client

### Low priority
