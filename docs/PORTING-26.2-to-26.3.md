# Porting cheat sheet: Void Miners Remastered 26.2 -> 26.3 (NeoForge 26.3.0.119, Java 25)

Continuation of `PORTING-26.1.2-to-26.2.md`. Derived against `minecraft-patched-26.3.0.119-sources.jar`
(`build/moddev/artifacts/`) and the `neoforge-26.3.0.119-sources.jar` from the Gradle cache.

## Toolchain
* NeoForge `26.3.0.119` (newest on the NeoForge Maven; the `-beta` suffix is gone, it is a normal release).
* ModDevGradle `2.0.149` (still the newest on the Gradle plugin portal), Gradle wrapper 9.2.1, Java 25 (unchanged).
  No ASM/LWJGL toolchain problem showed up (ModDevGradle, not Architectury Loom).
* Pack formats for 26.3: resources 97, data 121. The Fusion built-in pack uses `min_format/max_format` 97 (was 88).
* `minecraft_version_range=[26.3,26.4)`, `neo_version_range=[26.3.0.0,)`.

## Dependencies (26.3)
| Dependency | Version | Source |
|---|---|---|
| JEI | `31.24.0.132` (`jei-26.3-*`) | Jared's maven |
| Jade | file id `9042207` (26.3.5 NeoForge) | CurseMaven `curse.maven:jade-324717` |
| Fractal | **no 26.3 artifact published**; kept `2.1.2+26.2-neoforge` (its mods.toml accepts MC `[26.2.0,)`). The `26.3-neoforge` branch of the Fractal repo (`2.2.0+26.3-neoforge`) is not on the Maven | `maven.is-immensely.gay` |
| KubeJS / Rhino | no 26.2/26.3 build (latest `26.1.2-8.0.8`), still compile-only / optional | latvian maven |
| Curios (optional, reflection only) | 26.3 build exists (`17.0.2+26.3`) | |

## API / data changes (26.2 -> 26.3)
| 26.2 | 26.3 |
|---|---|
| `RecipeProvider(HolderLookup.Provider, RecipeOutput)` + `RecipeProvider.Runner` registered with `event.createProvider` | Recipes (and their advancements) are datapack-registry entries: `RecipeProvider(BootstrapContext<Recipe<?>>, BootstrapContext<Advancement>)`, registered in `GatherDataRegistryEntriesEvent` with `event.add(RecipeProvider.asBootstrap(MyProvider::new))` (or `event.recipe(...)`). `this.output` still exists inside `buildRecipes()` |
| `LootTableProvider(output, ..., registries)` through `createProvider`; `BlockLootSubProvider(.., HolderLookup.Provider)` | `event.lootTable(new LootTableProvider.SubProviderEntry(Factory, ParamSet))` in `GatherDataRegistryEntriesEvent`; `BlockLootSubProvider` takes a `LootTableSubProvider.Context` |
| `PoseStack.mulPose(Quaternionf)` | `PoseStack.rotate(Quaternionf)` |
| `BlockBehaviour.Properties.isViewBlocking((state, getter, pos) -> ...)` | 4 args: `(state, getter, pos, box)` |
| `Inventory.placeItemBackInInventory(stack)` | `placeItemBackInInventory(stack, Prediction.PREDICTED)` (`net.minecraft.util.Prediction`) |
| `ItemAbilities.DEFAULT_SHOVEL_ACTIONS` / `DEFAULT_AXE_ACTIONS` (and strip/scrape/flatten abilities) | Removed: only `SHOVEL_DIG`, `SHOVEL_DOUSE`, `AXE_DIG`, `PICKAXE_DIG`, `HOE_DIG`... remain (strip/flatten moved to data maps). Nanite Excavator now answers those three |
| `net.neoforged.neoforge.items.IItemHandlerModifiable` (legacy handler) | Gone. Curios 26.3 returns `ResourceHandler<ItemResource>` from `getEquippedCurios()`; `WirelessCharger` wraps each slot with `HandlerItemAccess` (the project class `SlotItemAccess` was deleted) |

## Generated data changes (runData does them, nothing hand-edited)
* Advancements: `"recipe"` -> `"recipes"` in the recipe_unlocked trigger.
* Loot tables: `"conditions":[{"condition":...}]` -> `"condition":{"type":...}`, rolls `1.0` -> `1`.
* Recipes, blockstates, models, lang: identical to 26.2 (no hand-written `data/` exists in `src/main/resources`).

## Other
* `TempestCollectorBE.structureRotation()` (build tower behind the controller's FACING) carried over from the 26.2 fix.

## Needs in-game testing
* **Fractal 2.1.2+26.2 on 26.3** (creative tab sub-categories): never run against 26.3.
* Curios wireless charging (new `ResourceHandler` path), Nanite Excavator abilities, Structure Deconstructor item return.
* BER rotations (`PoseStack.rotate`), glass panel view blocking, Jade, JEI, Fusion connected textures (pack format 97).
* Loot tables and recipe advancements load in a world (new generated format).
