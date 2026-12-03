# Porting cheat sheet: Void Miners Remastered New Additions, 1.21.1 -> 26.1.2 (NeoForge 26.1.2.94, Java 25)

Derived from (a) `diff -ru` of the original 1.21.1 base vs. the user's already-ported 26.1.2 base, (b) `javap` against
`neoforge-26.1.2.94-universal.jar` + `minecraft-patched-26.1.2.94.jar`, (c) a probe compile of the whole Expansion
modules against 26.1.2 (642 first-wave errors, grouped below). Everything marked "VERIFIED" was read from the jars.

## 0. How to build / test here

```
cd "E:\modsmios\Void Miners Remastered - New Additions Ports\26.1.2"
./gradlew.bat compileJava --console=plain        # Gradle 9.2.1 wrapper, runs on Java 25: no JAVA_HOME tricks needed
./gradlew.bat runData --console=plain            # regenerates src/generated/resources (works, ~1.5 min)
```
* Run from Git Bash as `./gradlew.bat ...` (plain `gradlew.bat` through `cmd //c` fails).
* Only ONE agent may run Gradle at a time (shared `build/` dir). Do not launch `runClient`.
* `runData` needs `run/mods/better-advanced-tooltips-2601.1.0-build.9.jar` (copied from the base project's `run/mods`);
  without it KubeJS' bundled build.8 crashes Mixin on Java 25 ("Class version 69 ... JAVA_21"). `run/` is git-ignored.
* `build.gradle` already has `-Xmaxerrs 2000`, so javac shows all errors at once.
* javac reports errors in waves (missing classes first, then method/override errors). Re-run until green.
* javap helper used: `javap -p -cp "<neoforge-universal.jar>;<minecraft-patched-26.1.2.94.jar>" <class>`
  (jars: `~/.gradle/caches/modules-2/files-2.1/net.neoforged/neoforge/26.1.2.94/*/neoforge-26.1.2.94-universal.jar`,
  `build/moddev/artifacts/minecraft-patched-26.1.2.94.jar`).

## 1. Project-specific renames the user's 26.1.2 base already did (MUST follow in module code)

| 1.21.1 | 26.1.2 base |
|---|---|
| lang keys `tooltip.voidminers.*`, `gui.voidminers.*`, `jade.voidminers.*`, `client_message.voidminers.*`, `creativetab.voidminers.title`, `message.voidminers.*` | **`.voidminersremastered.`** everywhere (`sed -E 's/\.voidminers\./.voidminersremastered./g'`). Creative tab key is `creativetab.voidminersremastered.title`. Core lang providers + `CreativeCategory.langKey()` (`creativecategory.voidminersremastered.<id>`) already follow this |
| `util.ColorUtil` (`ColorUtil.RUBETINE_COLOR`, `ColorUtil.getColorForCrystal(n)`, `ColorUtil.getARGBForCrystal(n)`) | `util.CustomColorUtil` (same `getHexColor()/getTextColor()/fromHex`); constants and lookup moved: `ModRarities.RUBETINE_COLOR`..`ULTIMATE_COLOR`, `ModRarities.NULL_COLOR`, `ModRarities.getColorForCrystal(name)`; ARGB beam colour: `MiscUtil.colorMap.getOrDefault(name, 0xFFFFFFFF)` |
| `MiscUtil.TIER_MAP` | `MiscUtil.tierMap` |
| `MinerConfigLoader.ControllerConfig`, `getControllerConfig(name)` (also `SolarConfigLoader`) | `MinerConfigLoader.Config`, `getConfig(name)` (same in `SolarConfigLoader`) |
| `ModBlockEntities.MINER_CONTROLLER_BE` / `SOLAR_CONTROLLER_BE` | `ModBlockEntities.MINER_CONTROLLER_BASE_BE` / `SOLAR_BASE_BE` |
| `MinerControllerBE#setUpgradeItem(Item)` | `setAppliedUpgradeItem(Item)` |
| `MinerRecipe.Type.INSTANCE` / `MinerRecipe.Serializer.INSTANCE` | `MinerRecipe.TYPE` (registered via `ModRecipes.TYPES`/`MINER_TYPE`) / `MinerRecipe.SERIALIZER` (a `RecipeSerializer` record). `MinerRecipe.Type.INSTANCE` still exists (deprecated alias) |
| `WeightedStack.stack` (public field) | `WeightedStack.stack()` (lazy; **never call in datagen**) and `template()` (`ItemStackTemplate`). `new WeightedStack(Item, w)` / `(ItemStack, w)` still exist |
| `Block.appendHoverText` / `ColoredBlock` tooltips | `ModifierBlock#appendModifierTooltip(Consumer<Component>)`, `MinerControllerBlock#appendControllerTooltip`, `SolarControllerBlock#appendControllerTooltip`, all called from `ColoredBlockItem#appendHoverText`. A new block family that wants a tooltip must add a branch in `ColoredBlockItem` (or use its own BlockItem subclass) |
| `ColoredBlock(Properties, ColorUtil)` | `ColoredBlock(Properties, CustomColorUtil)` and `ColoredBlock(Properties)` (null colour) ; `ModifierBlock(Properties, String name, CustomColorUtil, ModifierType)` / `(Properties, String, ModifierType)` |
| JEI recipes from `Minecraft.getInstance().level.getRecipeManager()` | no client recipe manager: use `MinerRecipeSync.clientRecipes()` (`common/compat/jei`, opt-in recipe sync). Server side: `serverLevel.recipeAccess().recipeMap().byType(MinerRecipe.TYPE)` |
| Jade provider implementing server data + component | split: `XProvider` (server data only) + `XClientProvider` (tooltip, registered in `registerClient`). Since MC 1.21.6 Jade forbids both interfaces on one class |
| BER `render(...)` | `MinerControllerBER` / `SolarControllerBER` show the new extract/submit pattern (section 6) |
| `MinerControllerBlock` fields | `structure`/`name` are now `protected`; `featureKey()`, `tierName()`, `controllerConfig()` were added by the core port |

## 2. Registration

```java
// ModBlocks (26.1.2): Block.Properties must carry its registry id -> registerBlock(Function<Properties,T>, Supplier<Properties>)
public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
ModBlocks.registerBlock("name", Block::new, () -> BlockBehaviour.Properties.of().strength(5, 6).requiresCorrectToolForDrops());
ModBlocks.registerColoredBlock("name", p -> new MyBlock(p, args..., color), () -> BlockBehaviour.Properties.of()..., rarity, color); // also registers a ColoredBlockItem
// 1.21.1:  BLOCKS.register("name", () -> new MyBlock(BlockBehaviour.Properties.of()..., args))   <- throws "Block id not set"
```
```java
// Items: ITEMS.registerItem("id", factory(Properties), Supplier<Properties>)   (1.21.1: ITEMS.register("id", () -> new X(new Item.Properties())))
ModItems.ITEMS.<Item>registerItem("structure_builder", StructureBuilderItem::new, () -> new Item.Properties().stacksTo(1));
ModItems.ITEMS.<Item>registerItem("x", p -> new X(arg, p), () -> new Item.Properties().rarity(Rarity.EPIC));
// BlockItems registered by hand need .useBlockDescriptionPrefix() on their Properties (keeps the "block.<ns>.<id>" lang key)
```
* Own `DeferredRegister.Blocks`/`Items` on a mod bus are fine as long as the factory/`registerItem` variants are used.
* `DeferredRegister.createBlocks/createItems` return `DeferredBlock<T>` / `DeferredItem<T>`; `DeferredHolder<Block, T>` still works as a type.
* Block entity types:
```java
// 1.21.1: () -> BlockEntityType.Builder.of(X::new, blocks).build(null)
// 26.1.2: () -> new BlockEntityType<>(X::new, blocks)          (varargs Block... ; also (supplier, Set<Block>))
// Adding blocks to an existing type later: BlockEntityTypeAddBlocksEvent (mod bus) -> event.modify(type, blocks...)
// The 1.21.1 AT (public-f BlockEntityType.validBlocks) is NOT needed: no module code used it; the file was not ported.
```
* Recipe types must be registered (`DeferredRegister<RecipeType<?>>` on `Registries.RECIPE_TYPE`), serializers are `new RecipeSerializer<>(MapCodec, StreamCodec)` (record), see `MinerRecipe`.
* Reload listeners: `AddReloadListenerEvent` -> `AddServerReloadListenersEvent`, `event.addListener(Identifier id, listener)`.
* Creative tab registration is unchanged (`CreativeModeTab.builder().title().icon().displayItems()`); Fractal sub-tabs (section 10).
* Data components: unchanged registration (`DeferredRegister.createDataComponents`). `Item.Properties#component(type, value)` for defaults.
* Condition codec registration (`FeatureEnabledCondition`) compiled unchanged (`ICondition#test(IContext)`, `codec()`).
* `@EventBusSubscriber(modid=...)` (+ `value = Dist.CLIENT`) compiled unchanged in the core; `bus=` parameter does not exist any more (the bus is inferred from the event type).
* Mod constructor: `VoidMinersRemastered(IEventBus modEventBus, ModContainer container)`.

## 3. Names / mappings (mojmap 26.1)

| 1.21.1 | 26.1.2 |
|---|---|
| `net.minecraft.resources.ResourceLocation` | `net.minecraft.resources.Identifier` (same static factories: `fromNamespaceAndPath`, `parse`, `tryParse`, `withDefaultNamespace`) |
| `resourceKey.location()` | `resourceKey.identifier()` ; `level.dimension().location()` -> `.identifier()` |
| `BuiltInRegistries.X.get(id)` (returned T) | `BuiltInRegistries.X.getValue(id)` (T, null/default if missing) ; `getOptional(id)` -> `Optional<T>` ; `get(id)` now returns `Optional<Holder.Reference<T>>` |
| `Level.isClientSide` (field) | `Level.isClientSide()` |
| `Level.random` (field) | `level.getRandom()` |
| `level.getDayTime()` | `level.getDefaultClockTime()` |
| `propagatesSkylightDown(level,pos)` | `state.propagatesSkylightDown()` (no args) |
| `new ChunkPos(BlockPos)`, `chunkPos.x`, `.z`, `ChunkPos.asLong(x,z)`, `new ChunkPos(long)` | `ChunkPos.containing(BlockPos)`, `.x()`, `.z()`, `ChunkPos.pack(x,z)` / `pack(BlockPos)` / `cp.pack()`, `ChunkPos.unpack(long)`, `ChunkPos.getX(long)`, `getZ(long)` (record `ChunkPos(int,int)`) |
| `Entity.moveTo(Vec3)` / `moveTo(x,y,z[,yaw,pitch])` | `entity.snapTo(...)` (same overloads: `Vec3`, `x,y,z`, `x,y,z,yaw,pitch`, `BlockPos,yaw,pitch`) ; `setPos(Vec3)` for plain position |
| `EntityType.X.create(level)` | `EntityType.X.create(level, EntitySpawnReason.TRIGGERED)` (or `spawn(serverLevel, pos, EntitySpawnReason...)`) |
| `net.minecraft.Util` | `net.minecraft.util.Util` |
| `DirectionProperty.create("facing", ...)` | `EnumProperty<Direction>`; vanilla `BlockStateProperties.HORIZONTAL_FACING` is `EnumProperty<Direction>`; custom: `EnumProperty.create("facing", Direction.class, Direction.Plane.HORIZONTAL)` (VERIFIED: `Direction.Plane` is a `Predicate<Direction>`; overloads `(String, Class)`, `(String, Class, Predicate)`, `(String, Class, T...)`, `(String, Class, List)`) |
| `Player#displayClientMessage(Component, boolean)` | `serverPlayer.sendSystemMessage(Component, boolean overlay)`; wrap in `if (player instanceof ServerPlayer sp)` (core uses a private `message(...)` helper). Client-only code: use `Minecraft.getInstance().gui` APIs |
| `ItemStack#getDescriptionId()` | `stack.getItem().getDescriptionId()` |
| `ItemStack#save(provider)` / `ItemStack.parse(provider, tag)` / `parseOptional` / `saveOptional` | codecs: `ItemStack.CODEC`, `ItemStack.OPTIONAL_CODEC`, `ItemStack.MAP_CODEC`; with `ValueOutput#store("k", ItemStack.OPTIONAL_CODEC, stack)` / `ValueInput#read("k", ItemStack.OPTIONAL_CODEC)` |
| `Items.AIR` checks on registry `get` | use `getOptional(...)` / `getValue(...)` |
| `ItemLike`, `Rarity`, `TagKey`, `BlockTags` | unchanged |

## 4. Interactions (blocks / items)

```java
// Block: useItemOn returns InteractionResult (ItemInteractionResult is gone); sidedSuccess is gone.
protected InteractionResult useItemOn(ItemStack stack, BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit)
protected InteractionResult useWithoutItem(BlockState st, Level lvl, BlockPos pos, Player p, BlockHitResult hit)
// 1.21.1 ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION -> InteractionResult.TRY_WITH_EMPTY_HAND (fall through) / FAIL / CONSUME
// 1.21.1 ItemInteractionResult.sidedSuccess(client) / InteractionResult.sidedSuccess(client) -> client ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER
// Item.use: InteractionResultHolder<ItemStack> is gone:  public InteractionResult use(Level, Player, InteractionHand)
//    InteractionResultHolder.success(stack) -> InteractionResult.SUCCESS (or SUCCESS_SERVER) ; .fail(stack) -> InteractionResult.FAIL ; .pass(stack) -> InteractionResult.PASS ; .consume(stack) -> InteractionResult.CONSUME
//    (VERIFIED constants: SUCCESS, SUCCESS_SERVER, CONSUME, FAIL, PASS, TRY_WITH_EMPTY_HAND)
//    return a different stack: InteractionResult.SUCCESS.heldItemTransformedTo(newStack)  (check `InteractionResult$Success` if needed)
// Item.useOn(UseOnContext): InteractionResult (unchanged)
// Item.inventoryTick(ItemStack, ServerLevel, Entity, EquipmentSlot)            (was (stack, level, entity, slotId:int, selected:boolean))
// Item.appendHoverText(ItemStack, Item.TooltipContext, TooltipDisplay, Consumer<Component> tooltipAdder, TooltipFlag)   (list -> consumer; TooltipDisplay = net.minecraft.world.item.component.TooltipDisplay)
// Block#appendHoverText does not exist any more: do it from the BlockItem (see ColoredBlockItem)
// onRemove(state, level, pos, newState, moving) -> affectNeighborsAfterRemoval(BlockState, ServerLevel, BlockPos, boolean movedByPiston)  (only fires when the block really changed; drop inventories here)
// neighborChanged(state, level, pos, Block, Orientation, boolean)  (3rd arg after Block is now Orientation, was BlockPos fromPos)
// entityInside(state, level, pos, entity, InsideBlockEffectApplier, boolean)
// tick(state, ServerLevel, pos, RandomSource) unchanged ; getTicker(level, state, type) unchanged (EntityBlock)
// Block.getDrops(state, ServerLevel, pos, be, Entity, ItemInstance)   (ItemStack.EMPTY works as ItemInstance)
// Player cooldowns: player.getCooldowns().isOnCooldown(ItemStack) / addCooldown(ItemStack, ticks)   (was Item)
// Events: PlayerInteractEvent.RightClickBlock/RightClickItem compile unchanged; setCancellationResult(InteractionResult.FAIL) ok
// BlockEvent.BreakEvent -> net.neoforged.neoforge.event.level.block.BreakBlockEvent  (ctor (Level, BlockPos, BlockState, Player) unchanged)
```
* Armor / tools (nanobot): `ArmorItem`, `ArmorMaterial` (registered holder), `DiggerItem`, `Tiers` are GONE.
  * Armor: plain `Item` (or a subclass for custom behaviour) with `new Item.Properties().humanoidArmor(ArmorMaterial, ArmorType.HELMET|CHESTPLATE|LEGGINGS|BOOTS)`.
    `net.minecraft.world.item.equipment.ArmorMaterial` is a **record**, not registered:
    `new ArmorMaterial(int durability, Map<ArmorType,Integer> defense, int enchantValue, Holder<SoundEvent> equipSound, float toughness, float knockbackResistance, TagKey<Item> repairIngredient, ResourceKey<EquipmentAsset> assetId)`.
    It also needs data: `assets/<ns>/equipment/<assetId>.json` (equipment model) + worn texture `assets/<ns>/textures/entity/equipment/humanoid/<id>.png` (+ `humanoid_leggings/`). `ResourceKey<EquipmentAsset>` = `ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier)`; vanilla examples in `EquipmentAssets` / `ArmorMaterials`.
  * Tools: `Item.Properties#pickaxe(ToolMaterial, float attackDamage, float attackSpeed)` (also `axe/shovel/hoe/sword/tool(...)`). `ToolMaterial` is a record `(TagKey<Block> incorrectBlocksForDrops, int durability, float speed, float attackDamageBonus, int enchantValue, TagKey<Item> repairItems)`; constants `ToolMaterial.WOOD..NETHERITE` (`COPPER` exists). Custom behaviour: subclass `Item`.
  * Enchantability/attributes: `Item.Properties#enchantable(int)`, `.attributes(ItemAttributeModifiers)`, `.durability(int)`, `.repairable(TagKey/Item)`, `.equippable(EquipmentSlot)`.
* Mob effects: `new MobEffectInstance(Holder<MobEffect>, duration, amplifier, ambient, visible[, showIcon])` unchanged; `LivingEntity.addEffect/hasEffect/removeEffect/getEffect(Holder)` unchanged; `MobEffects.X` are `Holder<MobEffect>`. `LivingEntity.getItemBySlot(EquipmentSlot)` unchanged.
* Containers: `AbstractContainerMenu#clicked(int, int, ContainerInput, Player)` (ClickType -> `net.minecraft.world.inventory.ContainerInput`), `quickMoveStack(Player,int)`, `stillValid(Player)`, `addSlot`, `addDataSlots(ContainerData)`, `moveItemStackTo`, `Slot(Container,int,int,int)` unchanged. `MenuType` ctor `(MenuSupplier, FeatureFlagSet)`; NeoForge `IContainerFactory.create(IContainerFactory)` helper still exists and `IMenuTypeExtension`; `player.openMenu(MenuProvider, Consumer<RegistryFriendlyByteBuf>)` / `(MenuProvider, BlockPos)` via `IPlayerExtension` (VERIFIED: `openMenu` exists on `IMenuProviderExtension`/player extension; the `FriendlyByteBuf` is a `RegistryFriendlyByteBuf` now).
  Screens: `RegisterMenuScreensEvent#register(MenuType, ScreenConstructor)` unchanged.

## 5. Block entity save/load, sync, capabilities

```java
// 1.21.1                                                         // 26.1.2
protected void saveAdditional(CompoundTag tag, HolderLookup.Provider p)   ->  protected void saveAdditional(ValueOutput output)
protected void loadAdditional(CompoundTag tag, HolderLookup.Provider p)   ->  protected void loadAdditional(ValueInput input)
CompoundTag data = new CompoundTag(); ...; tag.put(MODID, data)          ->  ValueOutput data = output.child(MODID); data.putInt/Long/Float/Boolean/String(...)
CompoundTag data = tag.getCompound(MODID); data.getInt("x")              ->  Optional<ValueInput> d = input.child(MODID);  d.get().getIntOr("x", def) / getLongOr / getFloatOr / getBooleanOr / getStringOr / getString("x") (Optional) / getInt("x") (Optional)
tag.putUUID / getUUID, ListTag                                          ->  codecs: output.store("uuid", UUIDUtil.CODEC, uuid) / input.read("uuid", UUIDUtil.CODEC) ; lists: output.childrenList("L").addChild() / input.childrenListOrEmpty("L")
itemStack.save(provider) / ItemStack.parseOptional(provider, tag)        ->  output.store("res", ItemStack.OPTIONAL_CODEC, stack) / input.read("res", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY)
BlockEntity#getUpdateTag(Provider) { tag = super...; saveAdditional(tag,p) } -> return saveCustomOnly(provider);   (still returns CompoundTag)
handleUpdateTag(tag, provider) override                                   ->  delete (default already calls loadAdditional)
getUpdatePacket(): ClientboundBlockEntityDataPacket.create(this)          ->  unchanged
onLoad(), setChanged(), setRemoved(), invalidateCapabilities()            ->  unchanged (BE removal side effects: preRemoveSideEffects(BlockPos, BlockState))
```
* `CompoundTag` (still used in custom data / packets) getters return `Optional<T>`: use `getIntOr(k, def)`, `getLongOr`, `getFloatOr`, `getBooleanOr`, `getStringOr`, `getCompoundOrEmpty(k)`, `getListOrEmpty(k)`; `getList(k, type)` -> `getList(k)` (`Optional<ListTag>`) / `getListOrEmpty`. `tag.store("k", codec, value)` / `tag.read("k", codec)`. `NbtUtils.loadUUID/createUUID` gone -> `UUIDUtil` codecs.
* `HolderLookup.Provider` is still reachable: `ValueInput#lookup()`, `level.registryAccess()`.
* Block entity **item** inventory: `ItemStackHandler` / `IItemHandler` / `Capabilities.ItemHandler.BLOCK` are replaced by `ItemStacksResourceHandler` / `ResourceHandler<ItemResource>` / `Capabilities.Item.BLOCK`. See `MinerControllerBE.MinerItemHandler` (keeps the 1.21.1 NBT) and `getItemHandler()`:
```java
ItemUtil.getStack(handler, slot) ; handler.getResource(slot).isEmpty() ; handler.size() ; handler.getAmountAsLong(slot) ; handler.set(slot, ItemResource.of(stack), count)
ItemUtil.insertItemReturnRemaining(handler, slot, stack, false, null)   // opens+commits its own transaction; 'null' = root transaction
ResourceHandlerUtil.insertStacking(handler, ItemResource.of(stack), count, null) ; ResourceHandlerUtil.moveStacking(src, dst, resource -> true, Integer.MAX_VALUE, null)
level.getCapability(Capabilities.Item.BLOCK, pos, side)   // ResourceHandler<ItemResource>
```
* Block entity **energy**: `IEnergyStorage` / `EnergyStorage` / `Capabilities.EnergyStorage.BLOCK` -> `net.neoforged.neoforge.transfer.energy.EnergyHandler` / `SimpleEnergyHandler` / **`Capabilities.Energy.BLOCK`** (VERIFIED):
```java
interface EnergyHandler { long getAmountAsLong(); long getCapacityAsLong(); int getAmountAsInt(); int getCapacityAsInt();
                          int insert(int amount, TransactionContext tx); int extract(int amount, TransactionContext tx); }
// receiveEnergy(n, simulate)  -> try (var tx = Transaction.openRoot()) { int got = handler.insert(n, tx); if (!simulate) tx.commit(); }   // closing without commit = simulate
// null transaction = convenience root transaction in the util methods:  EnergyHandlerUtil.move(from, to, amount, null)  (extract+insert, commits)
// SimpleEnergyHandler(int capacity[, int maxInsert[, int maxExtract[, int energy]]]) : fields energy/capacity/maxInsert/maxExtract; hook protected void onEnergyChanged(int previousAmount); serialize(ValueOutput)/deserialize(ValueInput) (ValueIOSerializable)
// 64-bit buffers: implement EnergyHandler directly (insert/extract are int per call). Example: common/energy/SolarEnergyStorage.java  (uses SnapshotJournal<Long> for rollback)
// Capability registration: event.registerBlockEntity(Capabilities.Energy.BLOCK, type, (be, side) -> be.getEnergyStorage());  Capabilities.Item.BLOCK for items
// Item-stack energy (wireless cards / chargers): `Capabilities.Energy.ITEM` = ItemCapability<EnergyHandler, ItemAccess> (query with `stack.getCapability(Capabilities.Energy.ITEM, ItemAccess.forStack(stack))` or via the `ItemAccess` of the slot; VERIFY the exact accessor in `net.neoforged.neoforge.transfer.access.ItemAccess` and `IItemStackExtension`); item inventories: `Capabilities.Item.ITEM`. Also `Capabilities.Energy.ENTITY` (Direction context)
```
  Existing core helper names `getEnergyStored()/getMaxEnergyStored()` are kept on `MinerEnergyStorage`/`SolarEnergyStorage` for tooltips/Jade; `getLongEnergyStored()` etc. unchanged.
* Chunk loading (`BatteryChunkLoader`): `net.neoforged.neoforge.common.world.chunk.TicketController` still exists (VERIFIED), now `record TicketController(Identifier id, LoadingValidationCallback callback)`; ctor `(Identifier)` / `(Identifier, callback)` (was `ResourceLocation`); `forceChunk(ServerLevel, BlockPos|Entity|UUID owner, int chunkX, int chunkZ, boolean add, boolean ticking)` unchanged; `RegisterTicketControllersEvent#register(controller)` (mod bus) unchanged. `TicketHelper` `getBlockTickets()` etc. unchanged.

## 6. Rendering (BER, GUI, models)

### Block entity renderers (VERIFIED, working example: `client/render/block/MinerControllerBER.java`)
```java
public class XBER implements BlockEntityRenderer<XBE, XBER.XState> {
    public XBER(BlockEntityRendererProvider.Context ctx) { this.resolver = ctx.blockModelResolver(); }
    public XState createRenderState() { return new XState(); }
    public void extractRenderState(XBE be, XState s, float partial, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(be, s, partial, cam, crumbling);  /* copy everything the renderer needs into s */ }
    public void submit(XState s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) { ... }
    public boolean shouldRenderOffScreen() { return true; }                   // no BE argument any more
    public AABB getRenderBoundingBox(XBE be) { return AABB.INFINITE; }       // frustum cull opt-out
    public static class XState extends BlockEntityRenderState { ... }
}
event.registerBlockEntityRenderer(type, XBER::new);   // EntityRenderersEvent.RegisterRenderers; the generic `S` is inferred from the class
```
* `BlockRenderDispatcher#renderSingleBlock(...)` is gone. Resolve a block state once (in extract) with
  `BlockModelRenderState m = new BlockModelRenderState(); blockModelResolver.update(m, state, BlockDisplayContext.create());`
  and draw it in submit with `m.submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0)`. Cache resolved models (see `resolvePreview`).
* Custom geometry: `collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (PoseStack.Pose p, VertexConsumer vc) -> {...})`; vertex calls take the `PoseStack.Pose` directly: `vc.addVertex(pose, x,y,z).setColor(argb).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0,1,0)`.
  Replacements: `LightTexture.FULL_BRIGHT` -> `net.minecraft.util.LightCoordsUtil.FULL_BRIGHT`; `RenderType.gui()/translucent()` -> `RenderTypes.*` (`net.minecraft.client.renderer.rendertype.RenderTypes`; `debugQuads()` for coloured world quads); `ModelData` (NeoForge model data) is gone from this path.
* Translucent block layers are no longer set with `ItemBlockRenderTypes.setRenderLayer`; use the model JSON: texture entry `{"sprite": "...", "force_translucent": true}` (see `glass_panel.json`) / `render_type` in models (cutout etc. still accepted in model json).

### GUI (retained-mode "extract" API, VERIFIED)
```java
GuiGraphics -> net.minecraft.client.gui.GuiGraphicsExtractor     (JEI draw(...) also receives it)
g.drawString(font, comp|str, x, y, argb[, shadow])  -> g.text(font, comp|str|FormattedCharSequence, x, y, argb[, shadow])
g.drawCenteredString(font, x...)                     -> g.centeredText(font, comp|str, centerX, y, argb)
g.drawWordWrap(font, text, x, y, w, color)           -> g.textWithWordWrap(font, FormattedText, x, y, width, color)
g.fill(x1,y1,x2,y2,argb) / fillGradient / hLine/vLine -> g.fill(...) / g.fillGradient(...) / g.horizontalLine / g.verticalLine / g.outline(x,y,w,h,argb)
g.blit(tex, x,y,u,v,w,h, texW, texH)                 -> g.blit(RenderPipelines.GUI_TEXTURED, Identifier tex, x, y, float u, float v, w, h, texW, texH)   (RenderPipelines = net.minecraft.client.renderer.RenderPipelines)
g.blitSprite(sprite, x,y,w,h)                         -> g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier, x, y, w, h)
g.renderItem(stack, x, y) / renderItemDecorations    -> g.item(stack, x, y) / g.itemDecorations(font, stack, x, y)   (fakeItem(stack,x,y) = no entity context)
g.renderTooltip(font, comp|stack|list, mx, my)       -> g.setTooltipForNextFrame(font, comp|stack, mx, my) ; g.setComponentTooltipForNextFrame(font, List<Component>, mx, my) (renderComponentTooltip)
g.pose() is a Matrix3x2fStack (2D): pushPose()->pose().pushMatrix(), popPose()->popMatrix(), translate(x,y,z)->translate(x,y), scale(x,y,1)->scale(x,y)  (no Z, no mulPose with quaternions)
g.enableScissor / disableScissor                     -> same names
Screen/AbstractContainerScreen overrides:
  render(g, mx, my, pt)               -> extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt)   (call super.extractRenderState(...) first/last as before)
  renderBg(g, pt, mx, my)             -> extractBackground(GuiGraphicsExtractor, int mx, int my, float pt)  (what ContainerScreen overrides; AbstractContainerScreen has no renderBg any more)
  renderBackground(g,mx,my,pt) (Screen) -> extractBackground(...)  /  extractTransparentBackground(g) / extractMenuBackground(g)
  renderLabels(g, mx, my)             -> extractLabels(g, mx, my)
  renderSlot / renderTooltip          -> extractSlot / extractTooltip(g, mx, my)
  mouseClicked(double x, double y, int button)            -> mouseClicked(MouseButtonEvent ev, boolean doubleClick)   ev.x(), ev.y(), ev.button()
  mouseReleased / mouseDragged(x,y,btn,dx,dy)             -> mouseReleased(MouseButtonEvent) / mouseDragged(MouseButtonEvent, double dx, double dy)
  keyPressed(int key, int scan, int mods)                 -> keyPressed(KeyEvent ev)  ev.key(), ev.scancode(), ev.modifiers()
  mouseScrolled(x, y, scrollX, scrollY)                   -> unchanged (4 doubles)
  Button: Button.builder(Component, OnPress).bounds(x,y,w,h).build() unchanged; onPress receives InputWithModifiers
  AbstractContainerScreen: imageWidth/imageHeight are `protected final` -> pass them to the 5-arg constructor `super(menu, inv, title, imageWidth, imageHeight)`; leftPos/topPos still assigned in init()
```
  Reference conversions already in the base: `common/compat/jei/MinerCategory.java` (`GuiGraphicsExtractor`, `text`, `blit(RenderPipelines.GUI_TEXTURED, ...)`, `ITooltipBuilder`).
* Item textures in tooltips etc. no change. `Font#width(...)`, `font.lineHeight` unchanged; `Font#split` returns `List<FormattedCharSequence>` as before.

### Item models / blockstates (client item definitions!)
* **Every item needs `assets/<ns>/items/<id>.json`** (client item definition: `{"model":{"type":"minecraft:model","model":"<ns>:item/<id>"}}`). Block items too (`"model": "<ns>:block/<id>"`).
* Hand-written block models (`models/block/*.json`) keep the old format; `miner_base_full.json`/`solar_panel_base_full.json` were copied verbatim.
* Block state JSON is unchanged (variants/multipart); generated through `ModelProvider` (see below), not `BlockStateProvider`.

## 7. Datagen (VERIFIED, working in this project)

Entry point (`datagen/DataGenerators.java`): `GatherDataEvent.Client` only; `event.createProvider(X::new)`; `includeClient()/includeServer()/getPackOutput()/getExistingFileHelper()/getGenerator()` are gone and `ExistingFileHelper` no longer exists (delete it from all constructors).
```java
@SubscribeEvent public static void gatherData(GatherDataEvent.Client event) {
    event.createProvider(ModBlockStateProvider::new);        // (PackOutput)
    event.createProvider(ModItemModelProvider::new);
    event.createProvider(ModRecipeProvider.Runner::new);      // (PackOutput, CompletableFuture<HolderLookup.Provider>)
    event.createProvider(ModBlockTagGenerator::new);          // (PackOutput, CompletableFuture<HolderLookup.Provider>)
    event.createProvider(ModItemTagGenerator::new);           // no blocks provider / existing file helper
    event.createProvider(output -> new ModLanguageProvider(output, "en_us"));
    event.createProvider(ModLootTableProvider::create);
}
```
Module datagen classes may keep their own `@EventBusSubscriber(modid) ... GatherDataEvent.Client` handlers (several handlers are fine) or add providers to a list the lead wires. `DataProvider` implementations that wrote files with `output.getOutputFolder()`/`CachedOutput` keep working (`ModCompatRecipeProvider`, `ModConnectedTexturesProvider` compiled unchanged; `DataProvider#run(CachedOutput)` + `getName()`).
* **Recipes**: `RecipeProvider` is no longer a `DataProvider`:
```java
protected X(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }
@Override protected void buildRecipes() { this.shaped(RecipeCategory.MISC, result, count).pattern(..).define(..).unlockedBy("hasItem", this.has(item)).save(this.output); }
//   ShapedRecipeBuilder.shaped(...) -> this.shaped(...) ; ShapelessRecipeBuilder.shapeless -> this.shapeless ; has(...) is instance ; save(output) / save(output, ResourceKey<Recipe<?>> key)
//   key helper: ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(MODID, "path"))   (was ResourceLocation arg)
//   conditions: output.withConditions(new FeatureEnabledCondition("key")) -> still works (core `feature(output,key)` helper); `shaped(RecipeCategory, ItemLike)` / `(…, ItemLike, int)` take ItemLike (Block works)
public static final class Runner extends RecipeProvider.Runner { Runner(PackOutput, CompletableFuture<HolderLookup.Provider>) ; createRecipeProvider(registries, output) -> new X(registries, output) ; getName() }
```
  Output JSON format changed (done by vanilla): `"result": {"id": "..."}` (not `"item"`), keys are plain id strings; the miner recipe JSON (`output.stack`) is unchanged because `WeightedStack` writes `{id,count,components}` itself.
* **Models** (`ModBlockStateProvider`, `ModItemModelProvider` extend `net.minecraft.client.data.models.ModelProvider`):
  override `getKnownBlocks()/getKnownItems()` (what to complete), `registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels)`. Helpers in the core files: `layered(...)` (uses the mod's `_template/{dual,triple,quad}_layer` parent models through `ModelTemplate` + `TextureSlot.create("layer3")`), `cubeAll`, `existingModel` (= `UncheckedModelFile`), `simpleItem` (`itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM)`), `simpleItemWithTexture`.
  Items: `itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(modelId))`; block items: `blockModels.registerSimpleItemModel(block, modelId)`; blockstate: `blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(modelId)))`; facing/rotation: `MultiVariantGenerator.dispatch(block, MultiVariant).with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING)` (also `ROTATION_FACING`), `PropertyDispatch.initial(property).select(value, multiVariant)` / `PropertyDispatch.modify(property).select(value, VariantMutator)`, `BlockModelGenerators.createBooleanModelDispatch(prop, onVariant, offVariant)`, `multiVariant.with(VariantMutator)`; check vanilla `BlockModelGenerators` for the exact generator you need.
  Textures are `net.minecraft.client.resources.model.sprite.Material(Identifier)` / `TextureMapping.cube(...)`, `TextureMapping.layer0(material)`.
  `ModelProvider` tracks which blocks/items it must cover through `getKnownBlocks/Items()`; each provider must own a disjoint set (blocks vs. block-items vs. plain items) or datagen throws "multiple models". Module providers must therefore either extend the core filters or return disjoint sets (e.g. filter by `holder.value() instanceof BlockItem` and by registry path).
* **Tags**: `BlockTagsProvider(PackOutput, CompletableFuture<Provider>, modId)`, `ItemTagsProvider(PackOutput, lookup, modId)` (both `net.neoforged.neoforge.common.data.*`); `TagKey.create(Registries.BLOCK, Identifier)`; `.tag(key).add(Block...)`. `ExpansionModule#addBlockTags/addItemTags` hooks are wired in the core generators.
* **Loot**: `ModBlockLootTables` drops self for every block in `ModBlocks.BLOCKS` (register module blocks through `ModBlocks.registerBlock/registerColoredBlock` to get loot + block item, or add your own loot provider).
* **Lang**: `LanguageProvider(PackOutput, modId, locale)` unchanged; `add(Block|Item, String)`, `add(String,String)`. Remember the key rename (section 1). `ExpansionModule#addTranslations(lang, add)` is wired in `ModLanguageProvider` (en + es variants).
* **Fusion connected textures**: `ModConnectedTexturesProvider.record(modelName, template, textures)` is still called from `ModBlockStateProvider#layered` (module providers that want connected frames call `ModConnectedTexturesProvider.record(...)` too). The core provider now (a) inflates layer k by `k*0.002` on all faces and (b) connects every tier frame (`*/frame`, not `_core/`) with every other frame. On 26.1.2 the Fusion json no longer gets `render_type: cutout` (it is in the base model).
* Registry-aware data (recipe conditions etc.) use `ICondition` unchanged.

## 8. Networking / events

* `CustomPacketPayload.Type<T>(Identifier)`; `StreamCodec.composite(...)`, `ByteBufCodecs.*` unchanged; `RegisterPayloadHandlersEvent#registrar(version).playToClient/playToServer(type, codec, handler)` unchanged; `IPayloadContext#enqueueWork/player()` unchanged. `PacketDistributor.sendToPlayer(ServerPlayer, payload, extra...)` (VERIFIED), `sendToAllPlayers`, `sendToPlayersInDimension(ServerLevel, payload...)`, `sendToPlayersNear`, `sendToPlayersTrackingChunk(ServerLevel, ChunkPos, payload...)` unchanged.
* `ClientboundBlockEntityDataPacket.create(be)` unchanged.
* Game events VERIFIED present: `net.neoforged.neoforge.event.tick.{LevelTickEvent, PlayerTickEvent, EntityTickEvent}` (`.Pre/.Post`), `entity.living.{LivingIncomingDamageEvent, LivingDamageEvent.Pre/.Post, LivingDeathEvent, LivingEquipmentChangeEvent}`, `entity.player.PlayerEvent.*` (LoggedIn/LoggedOut/Clone/...), `entity.EntityStruckByLightningEvent#getLightning()`, `server.ServerStartingEvent/ServerStoppingEvent`, `EntityJoinLevelEvent`, `ItemTooltipEvent#getToolTip()` (still a `List<Component>`), `RegisterCapabilitiesEvent`, `RegisterMenuScreensEvent`, `EntityRenderersEvent.RegisterRenderers`, `AddPackFindersEvent`, `AddServerReloadListenersEvent`.
* `LightningBolt`: `EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED)` then `bolt.snapTo(Vec3)` (was `moveTo`); `setVisualOnly(boolean)`, `setCause(ServerPlayer)` unchanged; `level.addFreshEntity(bolt)` unchanged.
* Level: `level.getRandom()`, `isRaining()`, `isThundering()`, `getRainLevel(float)`, `isLoaded(BlockPos)`, `getBlockEntity`, `setBlock(pos,state,flags)`, `removeBlock(pos,false)`, `playSound(null, pos, SoundEvent, SoundSource, vol, pitch)`, `ServerLevel#sendParticles(opts,x,y,z,count,dx,dy,dz,speed)` unchanged.

## 9. Core files already ported (patterns to copy from)

| Area | File(s) |
|---|---|
| Registration | `init/ModBlocks`, `ModItems`, `CrystalSet`, `SolarSet`, `ModBlockEntities`, `ModRecipes` |
| Recipe type / codec / sync | `server/recipe/MinerRecipe`, `WeightedStack`, `common/compat/jei/MinerRecipeSync(+Client)` |
| BE save/load, item+energy transfer | `world/block/entity/MinerControllerBE`, `SolarControllerBE`, `common/energy/*` |
| Blocks / items interaction + tooltips | `world/block/*`, `world/item/*` |
| BER | `client/render/block/MinerControllerBER`, `SolarControllerBER` |
| JEI (GuiGraphicsExtractor) | `common/compat/jei/MinerCategory` |
| Jade | `common/compat/jade/*Provider`, `*ClientProvider`, `JadePlugin` |
| Datagen | `datagen/*` (see section 7) |
| Events | `event/GameBusEvent` (reload listener), `ModBusEvent` (capabilities), `ModBusClientEvent` (BER, packs) |
| New in the core port | `config/FeatureConfig`, `ToolsConfigLoader`, `common/condition/FeatureEnabledCondition`, `event/FeatureGuardEvents`, `StructureDeconstructorEvents`, `world/item/StructureDeconstructorItem`, `world/block/entity/StructureDeconstructable`, `init/ModFeatureBindings`, `expansion/ExpansionModule(s)`, `expansion/creative/*` |

## 10. Fractal (creative sub-tabs) 2.x API (VERIFIED from `de.dafuqs:fractal-neoforge:2.1.1+26.1-neoforge`)
```java
// 1.21.1 (Fractal 1.8): CreativeSubTab.SUBTABS.add(new MySubTab(parent, id, title, generator, DEFAULT_STYLE));  // subclass with public ctor
// 26.1 (Fractal 2.x): builder.  The vanilla builder carries title/icon/displayItems; Builder#build() attaches the tab to the parent AND adds it to CreativeSubTab.SUBTABS.
CreativeModeTab.Builder base = CreativeModeTab.builder().title(title).icon(supplierOfStack).displayItems((params, output) -> {...});
new CreativeSubTab.Builder(base, parentTab, Identifier id, Component displayName).styled(style).hideParentTitle().build();
((ICreativeTabParent)(Object) parentTab).fractal$getChildren();     // still works (interface injected by mixin)
subTab.buildContents(params); subTab.getDisplayItems();            // unchanged
```
Maven: `https://maven.is-immensely.gay/releases`, artifact `de.dafuqs:fractal-neoforge:2.1.1+26.1-neoforge` (newest NeoForge 26.1 build; `Fractal:2.1.2+26.2-neoforge` is the 26.2 one). Embedded with `jarJar "de.dafuqs:fractal-neoforge:[${fractal_version}]"` + `implementation`.

## 11. Known per-module gotchas (from the probe compile of the Expansion modules, first wave)

* energy: `GuiGraphics` (PanelKit, VoidBatteryScreen), `ExistingFileHelper`/`BlockStateProvider`/`ItemModelProvider` (datagen, 6 files), `EnergyStorage`/`IEnergyStorage` (18), `InteractionResultHolder` (WirelessCardItem), `ItemInteractionResult` (EnergyControllerBlock), `DirectionProperty`, `BlockRenderDispatcher`/`RenderType`/`LightTexture`/`ModelData` (EnergyMultiblockBER -> new BER pattern), `ChunkPos`, `moveTo`, `EntityType.create(level)`, `Level.random`, `CompoundTag` getters, `RecipeProvider` rewrite, menus (`EnergyMenus`, `VoidBatteryMenu`: `ContainerData`/`DataSlot` unchanged; `clicked` uses `ContainerInput`).
* nanobot: `ArmorItem/ArmorMaterial/DiggerItem/Tiers/net.minecraft.Util` (section 4), `InteractionResultHolder` (NaniteModuleItem), `DirectionProperty` (NanobotBeaconBlock), BER (NanobotBeaconBER), datagen (4 files), `NanobotGameEvents` (events ok; `Player#displayClientMessage`), `EquipmentSlot` ok, `MobEffect*` ok.
* mining: `GuiGraphics` (YieldOracleScreen -> `extractRenderState`/`extractBackground`/`text`), `RecipeManager` (YieldOracleScreen/YieldMath: client side -> `MinerRecipeSync.clientRecipes()`), `ItemInteractionResult` (MiningHooks), `Tiers` (MiningConfig), `InteractionResultHolder` (YieldOracleItem), datagen (MiningModelProvider/ItemModelProvider/DataGen), `PacketDistributor` ok, `MinerRecipe` needs the `kind` field (add to the 26.1.2 `MinerRecipe`: constructor, both codecs, stream codec `buffer.writeUtf/readUtf`, `Builder`; keep `WeightedStack`/`TYPE`/`SERIALIZER` as is), `MinerMultiblocks#registerVariant`, JEI `MinerCategory(kind)`/`JeiPlugin` categories per kind, `MinerProvider` (Jade, server side) + `MinerClientProvider`, `VoidMinerRecipeSchema` (KubeJS, `kind` field; `ResourceLocation`->`Identifier`).
* Core hooks left for the mining agent in the core files: `MinerControllerBlock` (`kind()`, `MiningHooks.useItemOnMiner` in `useItemOn`, laser/BE type), `MinerControllerBE` (kind modifiers, resonator NBT, heat via `HeatApi` with `kind().heatId`, `recipeKinds()`, protected ctor `(BlockEntityType<?>, pos, state)`, `StructureDeconstructable` already present), `MinerRecipe` (kind), `MinerMultiblocks` (`LAYOUTS` + `registerVariant`), `JeiPlugin`, `MinerCategory`.
* Core hooks left for the energy agent: `expansion/energy/heat/HeatApi` (currently a neutral stub with the final signatures), `CoolingBlock`, `EnergyConfig`.
