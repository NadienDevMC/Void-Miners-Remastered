# Porting cheat sheet: Void Miners Remastered 26.1.2 -> 26.2 (NeoForge 26.2.0.95, Java 25)

Continuation of `PORTING-1.21.1-to-26.1.2.md`. Derived with `javap` / the `minecraft-patched-26.2.0.95-sources.jar`
(in `build/moddev/artifacts/`, needs the `-merged.jar` on the javap classpath for vanilla classes). The whole project
(base + `expansion/*`) needed only the API changes below.

## Toolchain
* NeoForge `26.2.0.95` (newest stable on the NeoForge Maven, no `-beta`), Java 25, Gradle wrapper 9.2.1 (unchanged).
* ModDevGradle must be **2.0.149** (2.0.143 fails in `createMinecraftArtifacts`: the NeoForm recompile of the
  decompiled 26.2 sources dies with `contents() in HolderSet$1 cannot override ... weaker access`).
* Pack formats for 26.2: resources 88, data 107. The Fusion built-in resource pack uses `min_format/max_format` 88
  (was 84). The main `pack.mcmeta` was left as is (mod jars are not format-checked).
* `minecraft_version_range=[26.2,26.3)`, `neo_version_range=[26.2.0.0,)`.

## Dependencies (26.2)
| Dependency | Version | Source |
|---|---|---|
| JEI | `30.48.0.244` (`jei-26.2-*`) | Jared's maven |
| Jade | file id `8755115` (26.2.10 NeoForge) | CurseMaven `curse.maven:jade-324717` |
| Fractal | `2.1.2+26.2-neoforge`, artifact is now **`de.dafuqs:Fractal`** (was `fractal-neoforge`) | `maven.is-immensely.gay` |
| KubeJS / Rhino | **no 26.2 build exists** (latest `26.1.2-8.0.8`, rhino `2101.2.8-build.91`) | latvian maven |

KubeJS is therefore `compileOnly` only (not on the dev runtime, so `runData`/`runClient` run without it). The mod's
KubeJS code lives in `common/compat/kubejs` and is only loaded by KubeJS itself (optional dependency in
`neoforge.mods.toml`, range now `[${kubejs_version},)`). Once KubeJS publishes a 26.2 build, bump `kubejs_version`
(and `rhino_version`) and test the recipe schema.

## API changes (26.1.2 -> 26.2)
| 26.1.2 | 26.2 |
|---|---|
| `net.minecraft.advancements.Criterion` | `net.minecraft.advancements.triggers.Criterion` |
| `blockPos.getCenter()` | `Vec3.atCenterOf(blockPos)` |
| `EntityType.LIGHTNING_BOLT` (all vanilla entity type constants) | `EntityTypes.LIGHTNING_BOLT` (`net.minecraft.world.entity.EntityTypes`); `EntityType` keeps only the class API |
| `Items.LIGHTNING_ROD`, `Blocks.COPPER_BLOCK` | `WeatheringCopperCollection<Item/Block>`: use `.weathering().unaffected()` (also `.waxed()`; states `unaffected/exposed/weathered/oxidized`) |
| `Minecraft.getInstance().setScreen(screen)` | `Minecraft.getInstance().gui.setScreen(screen)` (retained-mode GUI rewrite; `Minecraft#setScreenAndShow` is the forced-tick variant) |
| Tag providers: `tag(key).add(Block/Item ...)` | `TagAppender` takes only `ResourceKey` (`add(ResourceKey<T>)`, vanilla also `BlockItemId`). Project helper `datagen/ElementTagAppender` resolves `element.builtInRegistryHolder().key()` so the generators keep `blocks(tag).add(block...)` / `items(tag).add(item...)` |

## Data format changes seen in `runData` output (generated, nothing to hand-edit)
* Recipes no longer write `"category": "misc"` (default is omitted).
* Loot tables no longer write `"bonus_rolls": 0.0`.
* No hand-written data/ JSON exists in `src/main/resources` (only block models, Fusion pack and textures), and the
  generated `assets/` (blockstates, item definitions, models, lang) are byte-identical to 26.1.2.

## Needs in-game testing
* GUIs (Void Battery, Yield Oracle, Nanobot / energy screens): `Minecraft.gui.setScreen` and the `extract*` render path.
* Block entity renderers (miner/solar controllers, energy multiblock, nanobot beacon): `shouldRenderOffScreen`/cull distance.
* Lightning capture in the Tempest Collector (`EntityTypes.LIGHTNING_BOLT.create(level, TRIGGERED)`).
* Jade, JEI (miner recipe category), Fractal creative tab sub-categories, Fusion connected textures.
* KubeJS integration is untested (no 26.2 build).
