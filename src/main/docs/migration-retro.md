## MC version migration 1.21.4 -> 26.3, 26 Dec 2026

### Impact

Compile errors resolved by each section are shown below. The total number of compile errors before any changes were made
was 1,510 errors across 318 files.

| Section                                    | Errors resolved | Errors left | Files changed |
|--------------------------------------------|-----------------|-------------|---------------|
| Java code renames and conversions (script) | 1,117           | 393         | 266           |
| Arm swinging                               | 19              | 374         | 17            |
| Block centres                              | 7               | 367         | 6             |
| Menu drawing order                         | 16              | 351         | 5             |
| Mouse clicks and key presses               | 37              | 314         | 21            |
| Container screens                          | 14              | 300         | 4             |
| `CycleButton` api change                   | 3               | 297         | 3             |
| Moved registry entries                     | 24              | 273         | 6             |
| Saving and loading items                   | 26              | 247         | 8             |
| Recipes, fuel and item names               | 20              | 227         | 9             |
| Player inventory                           | 5               | 222         | 1             |
| Tool classes                               | 8               | 214         | 4             |
| Villager save files                        | 5               | 209         | 5             |
| Other save files                           | 13              | 196         | 9             |
| Weighted lists and NeoForge classes        | 37              | 159         | 9             |
| Villager schedules                         | 10              | 149         | 4             |
| Recipe and merchant generation             | 6               | 143         | 2             |
| Villager rendering                         | 41              | 102         | 6             |
| Building outlines and drag tool            | 12              | 90          | 2             |
| Small one-offs                             | 15              | 75          | 15            |
| Packets                                    | 10              | 65          | 6             |
| Villager pathfinding                       | 6               | 59          | 1             |
| Building signs                             | 12              | 47          | 3             |
| Villager brain                             | 19              | 28          | 2             |
| Villager age and attack reach              | 3               | 25          | 1             |
| Buttons and small screen fixes             | 10              | 15          | 5             |
| Multi-line text widgets                    | 15              | 0           | 3             |

### Java Code Renames and Conversions

Done with a script, 266 files changed. Took the compile errors from 1,510 to 393. Counts are approximate. "Since" refers
to the Minecraft version that made the change, according to
the [NeoForge migration guides](https://github.com/neoforged/.github/tree/main/primers).

#### Simple Renames and moved classes

| Before                                                                                                | Now                                                                      | Uses       | Since          |
|-------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------|------------|----------------|
| `ResourceLocation` (also `ResourceLocationArgument`, `readResourceLocation`, `writeResourceLocation`) | `Identifier` (`IdentifierArgument`, `readIdentifier`, `writeIdentifier`) | 397        | 1.21.11        |
| `key.location()`                                                                                      | `key.identifier()`                                                       | 4          | 1.21.11        |
| `FarmBlock`                                                                                           | `FarmlandBlock`                                                          | 2 files    | 26.1           |
| `Util`, `RenderType`, `AbstractArrow`, `Cow`, `Sheep`, `Pig`, `Bee`, `Chicken`, `RegistryCodecs`      | Same names in new packages, so only the imports change                   | 22 imports | Mostly 1.21.11 |

#### Java API conversions - Drawing and screens

Screens used to draw straight away, but are now deferred. They describe what should be drawn and the game draws it
later (hence why "render" became "extract").

| Before                                                  | Now                                                          | Uses      | Since                     |
|---------------------------------------------------------|--------------------------------------------------------------|-----------|---------------------------|
| `GuiGraphics`                                           | `GuiGraphicsExtractor`                                       | 201       | 26.1                      |
| `drawString`, `drawCenteredString`, `drawWordWrap`      | `text`, `centeredText`, `textWithWordWrap`                   | 98        | 26.1                      |
| `renderItem`, `renderFakeItem`, `renderItemDecorations` | `item`, `fakeItem`, `itemDecorations`                        | 12        | 26.1                      |
| `renderTooltip`, `renderComponentTooltip`               | `setTooltipForNextFrame`, `setComponentTooltipForNextFrame`  | 13        | Not clear from the guides |
| `renderWidget`                                          | `extractWidgetRenderState`, or `extractContents` for buttons | 88        | 26.1                      |
| `render`, `renderLabels`, `renderBackground`            | `extractRenderState`, `extractLabels`, `extractBackground`   | about 100 | 26.1                      |
| `RenderType::guiTextured`                               | `RenderPipelines.GUI_TEXTURED`                               | 22        | 1.21.6                    |
| `minecraft.setScreen(x)`, `minecraft.screen`            | `minecraft.gui.setScreen(x)`, `minecraft.gui.screen()`       | 22        | 26.2                      |

#### Java API conversions - Saved data

Reading an NBT value now forces you to decide what happens if the value is missing. The defaults used here (0, false,
empty text) are what
the old methods returned anyway.

| Before                                           | Now                                               | Uses | Since  |
|--------------------------------------------------|---------------------------------------------------|------|--------|
| `tag.getInt(key)`, `getString`, `getLong`...     | `tag.getIntOr(key, 0)`, `getStringOr(key, "")`... | 80   | 1.21.5 |
| `tag.getCompound(key)`, `tag.getList(key, type)` | `getCompoundOrEmpty(key)`, `getListOrEmpty(key)`  | 35   | 1.21.5 |
| `tag.putUUID(key, id)`                           | `tag.store(key, UUIDUtil.CODEC, id)`              | 26   | 1.21.5 |
| `tag.getUUID(key)`                               | `tag.read(key, UUIDUtil.CODEC).orElseThrow()`     | 26   | 1.21.5 |
| `tag.hasUUID(key)`, `tag.contains(key, type)`    | `tag.contains(key)`                               | 17   | 1.21.5 |
| `tag.getAllKeys()`                               | `tag.keySet()`                                    | 1    | 1.21.5 |

#### Java API conversions - Levels, players and packets

| Before                                     | Now                                                  | Uses | Since                                   |
|--------------------------------------------|------------------------------------------------------|------|-----------------------------------------|
| `level.getDayTime()`                       | `level.getOverworldClockTime()`                      | 31   | 26.1                                    |
| `level.isClientSide`                       | `level.isClientSide()`                               | 15   | 1.21.9                                  |
| `player.serverLevel()`                     | `player.level()`                                     | 9    | 1.21.6                                  |
| `player.server`                            | `player.level().getServer()`                         | 7    | 1.21.6                                  |
| `player.displayClientMessage(text, true)`  | `player.sendOverlayMessage(text)` (above the hotbar) | 17   | 26.1                                    |
| `player.displayClientMessage(text, false)` | `player.sendSystemMessage(text)` (in chat)           | 12   | 26.1                                    |
| `PacketDistributor.sendToServer(...)`      | `ClientPacketDistributor.sendToServer(...)`          | 35   | A NeoForge change, so not in the guides |
| `source.hasPermission(2)`                  | `Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)` | 10   | 1.21.11                                 |
| `new ChunkPos(blockPos)`                   | `ChunkPos.containing(blockPos)`                      | 6    | 26.1                                    |
| `blockState.getTags()`                     | `blockState.tags()`                                  | 6    | 26.1                                    |

#### Behavioral differences among renamed files

The following items refer to changed behaviour which could potentially have mechanical consequences in-game:

1. `tag.contains(key)` only checks that the key exists, not that it holds the right type of value. That only matters if
   a save is damaged.
2. `getOverworldClockTime()` always gives the Overworld's time, and the guide says it isn't an exact match for
   `getDayTime()`.
3. Tooltips are now set for the next frame instead of being drawn straight away, so any that overlap other things are
   worth checking.

### Arm swinging

Since 26.3, `swing` needs a `SwingAnimation` instead of a boolean. To make MC version backportts to pre-26.3, all
ordinary villager main hand swings now go through `CivilizedVillager.swingMainHand()`, so only that method needs
changing for a backport. Two exceptions:

* `MeleeAttackTarget` now uses the new vanilla entity method `swingForAttack`, which plays the held weapon's specific
  attack animation.
* `updateSwingTime()` was removed from `CivilizedVillager.aiStep()`, as Minecraft now does this itself. Older versions
  still need it.

### Block centres

26.2 removed `BlockPos.getCenter()` and `getBottomCenter()`. Use `Vec3.atCenterOf(pos)` and `Vec3.atBottomCenterOf(pos)`
instead. These give the same result and already exist in 1.21.4, so there's nothing to change for a backport. There were
about 7 places where the alternative was called.

### Menu drawing order

Since 1.21.6 menus are drawn purely in 2D, so there are no depth (z) values. Things that overlap are drawn in the order
they're called. Tooltips always go on top.

* `pose().pushPose()` and `popPose()` have been renamed to `pushMatrix()` and `popMatrix()`, and `translate` only takes
  x and y.
* Any places where the pose stack/matrix was being pushed just to translate the Z axis are no longer needed. The classes
  which saw this omission were primarily item slots, `VillagerTabButton` and `TradeSlotWidget`. Older versions still
  need them.

### Mouse clicks and key presses

Since 1.21.9 these methods get a dedicated event object (`MouseButtonEvent`, `KeyEvent` or `InputWithModifiers`) instead
of separate numbers.

* 26.3 renumbered the mouse buttons (left is now 1, not 0) and the key codes, so use `InputConstants.MOUSE_BUTTON_LEFT`,
  `event.isEscape()` and `event.isConfirmation()` (enter) inestead of numbers. `GLFW` key constants are gone.
* `Screen.hasControlDown()` no longer includes refers to the Cmd key on Mac. Instead, it refers explicitly to the Ctrl
  key on both Windows and Mac. The old behaviour has now moved to a new method `event.hasControlDownWithQuirk()` which
  refers to
  Windows Ctrl or Mac Cmd.
* On Mac, 1.21.4 always turned Ctrl + Left Click into a Right Click. In 26.3 this is a setting ("Right Click Emulation"
  in Controls), which is off by default.

### Container screens

* Since 26.1, the screen's size is passed to the constructor (`super(menu, inventory, title, width, height)`), as
  `imageWidth` and `imageHeight` are final.
* Since 26.1, `renderBg` has been removed. Draw the background in `extractBackground` instead, calling `super` first to
  darken the world behind the menu.
* Since 26.1, `renderTooltip` is now `extractTooltip`, and Minecraft calls it for us.
* Since 1.21.6, tabs need to be drawn in `extractContents` (called `renderContents` before 26.1) instead of
  `extractRenderState`. Otherwise, they'd cover the item on the player's cursor.
* Since 1.21.6, we should never call `extractBackground` ourselves, because Minecraft already does. Drawing it twice
  can crash the game, because the background can only be blurred once per frame.

### `CycleButton` api change

* Since 1.21.11, `CycleButton.builder` takes a starting value (`CycleButton.builder(names, value)`) in favour of the old
  builder method `withInitialValue`.

### Moved registry entries

* Since 26.2, coloured items are grouped by type: `Items.RED_BED` is now `Items.BED.pick(DyeColor.RED)`.
* Since 26.2, entity types are in `EntityTypes` instead of `EntityType`.
* `Items.CHAIN` is now `Items.IRON_CHAIN`.

### Saving and loading items to NBT

* `ItemStack.parseOptional` and `saveOptional` were removed in 1.21.5, and `parse` and `save` in 1.21.6. Items are now
  safely saved with `ItemStack.CODEC`, or `OPTIONAL_CODEC` if they can be empty. Safe saving of items has been moved a
  general util method `NbtHelper.readItem` and `writeItem`, so only those two methods need changing for a backport.
* Since 1.21.6, entities save to a `ValueOutput` and load from a `ValueInput` instead of a `CompoundTag`.
  `CivilizedVillager` now converts a `ValueOutput`/`ValueInput` to and from a compound tag. Role behaviours, hunger,
  mood and equipment didn't need
  to change. The three villager inventories use the new classes directly, as `SimpleContainer` now requires them.
* Since 26.1, `ItemStack.SINGLE_ITEM_CODEC` is removed. This was used in `TradeItem`, which has now switched to
  `ItemStack.CODEC` instead, which can still read the old data.
* **Important Notice for Old worlds:** the format of some items has changed since 1.21.4, and Minecraft doesn't convert
  the items in our own
  save files. Enchanted and dyed items load without their enchantments or colour, and chains disappear (renamed to
  `iron_chain`). Plain, damaged and renamed items and potions load fine.

### Recipes, fuel and item names

* Since 26.1, `recipe.assemble(input)` no longer needs a registry access (hell yeah)
* `itemStack.getItemHolder()` has been renamed to `typeHolder()` (26.1).
* `Item.getName()` has been removed (26.1). To get the name component of an `Item`, you now need to make an `ItemStack`
  out of it first, and then call `itemStack.getItemName()`. The new behaviour exists in older versions so it may be
  easily backported even to 1.21.4.
* Since 26.3, fuel is now item data component (`DataComponents.COOKING_FUEL`), and `level.fuelValues()` and
  `getBurnTime` are
  completely removed. Burn time can now depend on the furnace, so it can only be worked out on the server. We do this in
  the new static method `RecipeSlotType.getBurnTime`, so only this method as well as `RecipeSlotType.fuel()` (which used
  to previously invoke the old level.fuelValues()) need changing for a backport.
* Since 26.3, blasting and smoking recipes have the same cooking time as smelting (200 ticks, was 100), and the furnace
  halves it instead. Before 26.3, our fuel calculation only gave blast furnaces and smokers half the fuel they needed,
  so this is quite a nice fix.

### Player inventory

* Since 1.21.5, `Inventory.items` is private, so `TradingMenu` uses `getNonEquipmentItems()` instead. For a backport,
  change it back to `items`.

### Worker tool requirement checks

* `PickaxeItem` was removed in 1.21.5, and `AxeItem` and `HoeItem` in 26.3. Villagers now recognise which tool they
  should use with item tags instead (`itemStack.is(ItemTags.PICKAXES)`). These tags already exist since 1.21.4, the new
  mechanism no longer needs to be changed for a backport.
* Speras are new in 26.3, so we also added a check to `ToolsmithHouseState` to make sure that toolsmiths cannot produce
  spears.

### Villager save files

* `SavedData.Factory` and `SavedData.save()` were removed in 1.21.5. Each save file is now described by a
  `SavedDataType`, which uses a codec to save and load. Since 26.1, its name is an `Identifier` instead of a string.
  * Our new `CivilizedSavedData` base class handles this, which retains the original `save` and `load` so that only the
    implementation in `CivilizedSavedData` needs to change for a backport. All Store classes now inherit from this
    class.
* 26.1 also added storage for data that belongs to the whole server (`server.getDataStorage()`), which we now use
  instead of the overworld's storage. All mod save files have thus moved from `data/` to `data/civilized/` in the world
  folder, so villagers from older worlds won't be loaded unless their files are moved there too.
* `VillagerInfo`s that cannot be loaded due to an exception are skipped instead of letting the exception crash the game.
  This functionality should really existed from the start version, so it should be preserved for backports.

### Weighted lists

* Since 1.21.5, `SimpleWeightedRandomList` is `WeightedList` and `WeightedEntry` is removed. `WeightedRandom` takes a
  function that returns the weight instead (`Offer::weight`).
* `IntProvider.POSITIVE_CODEC` moved to `IntProviders` in 26.1, and `RegistryCodecs.homogeneousList` is `holderSet`
  since 26.3.

### Generic NeoForge API changes

* `DirectionalPayloadHandler` is removed. `playBidirectional` now takes both packet handlers, but **the server's comes
  first**, while `DirectionalPayloadHandler` took the client's first. Swapping them still compiles.
* `BlockEvent.BreakEvent` is now `BreakBlockEvent`, which also fires on the client instead of only on the server.
* `INBTSerializable` is now `ValueIOSerializable`, which `PlayerQuests` uses to save. Attachments that save with a
  codec now need a field name (`Codec.INT.fieldOf("value")`).
* `DataPackRegistryEvent.NewRegistry` is now `NewDatapackRegistryEvent`, and `TriState` moved to `net.minecraft.util`.

### Villager schedules

* `Schedule` was removed in 1.21.11 and replaced by timelines, which are data files. We actually already moved away from
  vanilla `Schedules` Civilized villagers before this migration, so the references to these classes have completely been
  removed and not be used at all in any version.
* Since 26.1, `/time set day` moves the clock forward to the next morning. It used to go back to the first day, which
  also set back the day count that the mod uses.
  * We have usually engineered proper handling and safeguards for code paths that are sensitive to the day time being
    set forwards or backwards anyway - just noting this because it's nice to know.

### Data Generation (Recipes and Merchants)

* Since 26.3, recipes are generated the same way as other datapack registries. `RecipeProvider.Runner` is removed, and
  `RecipeProvider` now takes a `BootstrapContext` for recipes and another for their advancements. The recipes themselves
  didn't need to change.
* In NeoForge for 26.3, `event.createDatapackRegistryObjects` is replaced by a separate
  `GatherDataRegistryEntriesEvent`, which is now where we add both the recipes and the merchant types.

### Villager rendering

* This section looks like it was quite annoying, but it mostly involved Java API changes relating to the new deferred
  way Minecraft is doing rendering (introduced in 1.21.9).
  * Since 1.21.9, `render` is now `submit`, and `MultiBufferSource` is
    replaced by a `SubmitNodeCollector`, which queues everything up and draws it later.
    * Models with the same order number can be drawn in any order, so the eyes, clothing and hair layers each have their
      own order number in `CivilizedVillagerRenderer`.
    * Text is submitted with `submitText`, which replaced `font.drawInBatch`.
  * Also since 1.21.9, each armour piece has its own model, grouped in an `ArmorModelSet`. `HumanoidArmorModel` is
    removed.
  * Minecraft now positions items held by babies to fit its new baby models. Our children are scaled down adults, so the
    renderer turns `isBaby` off and uses our own `isChild` instead.
  * `withFont` takes a `FontDescription` since 1.21.9, and `lightCoordsWithEmission` moved to `LightCoordsUtil` in 26.1.

### Building outlines and drag tool rendering

* `ShapeRenderer` was removed in 26.2. Boxes are now drawn with `Gizmos.cuboid` (added in 1.21.11), which takes in only
  world coordinates and a colour. This is nice because we no longer need the camera position or a `PoseStack` to render
  the box.
* `BuildingBoundsVisualizer.drawShape` is the only method that invokes gizmos. Only this method and the event below need
  to change for a backport.
* NeoForge's `RenderLevelStageEvent` no longer has `getStage()`. We now use `SubmitCustomGeometryEvent` instead, which
  is fired once per frame.

### Small once-off changes that were mostly one line

| Before                                          | Now                                                      | Since             |
|-------------------------------------------------|----------------------------------------------------------|-------------------|
| `arrow.getBaseDamage()`                         | Removed, so we use our own `AbstractArrowAccessor` mixin | 1.21.5            |
| `appendHoverText(..., List<Component>, ...)`    | Takes a `TooltipDisplay` and a `Consumer<Component>`     | 1.21.5            |
| `new SpawnEggItem(entityType, properties)`      | `new SpawnEggItem(properties.spawnEgg(entityType))`      | 1.21.9            |
| `NearestVisibleLivingEntitySensor.getMemory()`  | `getMemoryToSet()`                                       | 26.1              |
| `new ItemParticleOption(type, itemStack)`       | Takes an `ItemStackTemplate`                             | 26.1              |
| `minecraft.setScreen(...)`, `getToastManager()` | `minecraft.gui.setScreen(...)`, `gui.toastManager()`     | 26.2              |
| `BlockPos.withinManhattan(pos, x, y, z)`        | `BlockPos.withinBoxByManhattanDistance(pos, x, y, z)`    | 26.3              |
| `blockState.blocksMotion()`                     | Removed, so `Fish` uses `isSolid()`                      | 26.3              |
| `player.drop(itemStack, false)`                 | Also takes a `Prediction`                                | 26.3              |
| `FMLEnvironment.dist`                           | `FMLEnvironment.getDist()`                               | A NeoForge change |
| `ModConfig.Type.COMMON`                         | `ModConfig.Type.LOCAL`                                   | A NeoForge change |
| `LivingDamageEvent.Post.getNewDamage()`         | `getHealthDamage()`                                      | A NeoForge change |

* The config file is now called `civilized-local.toml` instead of `civilized-common.toml`, so old settings aren't
  carried over.
* Unlike `blocksMotion()`, `isSolid()` also counts cobwebs and bamboo shoots, so a fisherman can now stand on those.

### Packets

* 26.3 removed `readCollection`, `writeCollection` and `readList` from `FriendlyByteBuf`, in favour of
  `STREAM_CODEC.apply(ByteBufCodecs.list())`. This already exists in 1.21.4, so it does not need to be changed for a
  backport.
* Also since 26.3, `inventory.placeItemBackInInventory` takes a `Prediction` enum. We use `SERVER_ONLY` whenever the
  server gives the player an item without the client doing it too.

### Villager pathfinding

* 26.1 renamed some of the `PathType` values, e.g. `DAMAGE_FIRE` is now `FIRE` and `DANGER_TRAPDOOR` is now
  `ON_TOP_OF_TRAPDOOR`.
  * We used to reference these values because we had completely copy-pasted vanilla `VillagerWalkNodeEvaluator` (rather
    unnecessarily) so that we could add fence gate pathing support. We have since just called the rest of the super
    method `super.getPathType()` to avoid being affected by any code changes in the vanilla method. This is how it
    should be done in future backports.

### Building signs

* Since 26.3, sign text is a list of lines instead of an array. A sign's front and back are chosen with
  `SignTextSlot.FRONT` and `SignTextSlot.BACK` instead of a boolean, and `getFrontText()` is removed.
  * We have introduced several helper methods into `SignHelper`. Apart from `SignText.EMPTY` in `SignBlockEntityMixin`,
    only `SignHelper` needs to change for a backport.
* Since 1.21.6, block entities' `loadAdditional` method signature has changed to take in a `ValueInput` instead of a
  `CompoundTag`. `SignBlockEntityMixin` hooks into this method so it needs to updated (would have resulted in a Mixin
  runtime exception)

### Villager brain

The following changes were all introduced in 26.1.

* `brainProvider()` is no longer an overridable method, and `makeBrain` takes a `Brain.Packed` (the memories that were
  saved to disk) instead of a `Dynamic`.
* `addActivityWithConditions` and `addActivityAndRemoveMemoriesWhenStopped` are removed. There is one `addActivity`
  method, which always takes the conditions and the memories to erase, so we pass an empty `Set.of()` where there are
  none.
* `copyWithoutBehaviors` is removed. Vanilla villagers refresh their brain with `pack()` instead, but that only keeps
  memories that can be saved to disk, which none of our villagers' memories are at the moment. The new private method
  `CivilizedVillager.copyWithoutBehaviours` does what the old method did.
* Behaviour controls must implement `getRequiredMemories()`. `StatefulBehaviourControl` returns an empty set, because we
  still list all of our memories in `CivilizedVillager.brainProvider()`. This should maybe be changed later.

### Villager age and attack reach

* Since 26.2, `AgeableMob.isBaby()` is final and only looks at the entity's vanilla age, so we can no longer override
  it. Instead, `CivilizedVillager` now calls `setBaby(info.isChild())` every tick. This also works in
  1.21.4.
  * In this version, vanilla resizes the villager and tells clients when this changes, which is good because we no
    longer need `refreshSizeForLifeStage` (this method used to be quite cooked)
* Since 1.21.11, `Mob.getAttackBoundingBox` takes the mob's reach, because items (particularly spears) can now change
  it. The reach of our villagers is unchanged.

### Buttons and small screen fixes

* Since 1.21.11, buttons no longer have a `renderString` method to override. `ImageButtonWithText` draws its own label
  instead, and `TransparentButton` calls vanilla's `extractDefaultLabel`.
* NeoForge's `getFGColor()` is now called `getLabelTextColor()`, and its colours already include alpha.
* Since 1.21.6, `RenderType.guiTexturedOverlay` is removed. Whatever is drawn last is on top, so
  `RenderPipelines.GUI_TEXTURED` does the same job.
* Since 1.21.9, `GameProfile` is a record, so `getId()` and `getName()` are now `id()` and `name()`.
* `EditLoadoutTab` used to close the screen with `Minecraft.screen = null` when saving failed, which never told the
  server. It now calls `player.closeContainer()`, which also works in 1.21.4.

### Multi-line text widgets

* Since 1.21.11, vanilla's text widgets and labels no longer draw themselves with a colour. They pass their lines to an
  `ActiveTextCollector` instead.
  * Our three widgets were copies of vanilla classes, and primarily existed so that text shadows could be turned off. We
    have rewritten `ImprovedMultiLineTextWidget` to wrap and draw its own text, and deleted
    `ImprovedFittingMultiLineTextWidget` and
    `ImprovedMultilineLabel`. Only the drawing method's name should need to change for a backport.

### Text colours (non-compile error)

* Since 1.21.6, GUI text whose colour has no alpha is not drawn at all, where 1.21.4 treated it as fully opaque. All of
  our text colours are now `0xffRRGGBB` instead of
  `0xRRGGBB`, which works in all versions. All backported versions should explicitly define alpha color values.
  * `withColor(...)` on a `Component` ignores the alpha, so it works with or without the declared alpha value.

This migration was completed with the help of an agent, which also helped put together this document. Most of the
English in this document has been reworded by a human.

## Post-migration testing issues

### Desynced blocks caused by 26.3 breaking our SignBlockEntityMixin

* We observed desynced blocks after placing the rancher's house - opening the door opened the top half of the door but
  not the bottom.
  Breaking the door dropped the
  item the door seemed to stick around on the client. This then seemed to happen with other blocks too that were not
  part of any building (e.g. regular grass blocks)
  We saw a bunch of these logs when breaking blocks:
  ```
  [15:20:20] [Server thread/WARN]: Mismatch in destroy block pos: BlockPos{x=-370, y=88, z=64} BlockPos{x=-370, y=87, z=
  65}
  [15:20:21] [Server thread/WARN]: Mismatch in destroy block pos: BlockPos{x=-370, y=88, z=66} BlockPos{x=-370, y=87, z=
  66}
  [15:20:21] [Server thread/WARN]: Mismatch in destroy block pos: BlockPos{x=-370, y=88, z=66} BlockPos{x=-370, y=87, z=
  66}
  [15:20:26] [Server thread/WARN]: Mismatch in destroy block pos: BlockPos{x=-370, y=88, z=64} BlockPos{x=-370, y=87, z=
  65}
  [15:20:31] [Server thread/INFO]: Player bug420 standing on air - force-sending blocks below
  [15:20:43] [Server thread/INFO]: Player bug420 standing on air - force-sending blocks below
  [15:21:06] [Server thread/WARN]: Mismatch in destroy block pos: BlockPos{x=-370, y=88, z=66} BlockPos{x=-369, y=88, z=
  66}
  ```

We traced the above log messages to our SignMixin, which was patching SignBlockEntity's `getUpdateTag` method.
`getUpdateTag` is not allowed to be called while chunk updates are busy being broadcast, otherwise Minecraft does not
handle this and completely stops sending block changes for that chunk (a 16x16x16 area). In NeoForge 26.3, they have
made it so
that data components' `setData` (and even `getData`) now marks the block as changed, which we were calling in the
patched method.
The fix was to defer any lines of code containing `setData` or `getData` until chunk updates are sent, using `
MinecraftServer#schedule(server.wrapRunnable(action));
This was easy to reproduce on a test server.

### Saplings can survive check

* Since 26.3, the DIRT block tag no longer includes grass blocks. This affected the woodcutters deciding where to
  replant saplings, since they were checking blocks with this dirt tag only. They should have been using
  `sapling.canSurvive` this whole time, so this is the correct fix for all versions.
