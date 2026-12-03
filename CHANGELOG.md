# ⚡ Void Miners Remastered — Changelog

## 🚀 [4.0.1-1.21.1] 02/12/2026 22:19

### Additions
-

### Fixes
- The Tempest Collector's Structure Builder, guide and missing-block list now place the tower behind the controller, following its facing.

### Changes
- The release announcement is now also posted to Discord.

### Lineas de codigo cambiadas
+57 −20

## 🚀 [4.0.0-1.21.1] 01/12/2026 22:41

### Additions
- **Tempest Collector**: a lightning-rod generator built as a slim tower (9 tiers). It pulls natural lightning onto its spire during thunderstorms. Its Rainfall Condenser and Ion Siphon modifiers generate power while it rains or in any weather.
- **Void Battery**: multiblock battery (9 tiers). Every outer face of the structure is an energy port that you set to input, output or input and output. It comes with its own GUI.
- **Wireless charging** inside the Void Battery: each player turns it on for themselves, and it charges the inventory, hotbar, armor and Curios. New Infinite Range Card (any distance in the same dimension) and Dimensional Card (across dimensions), which also keep the battery's chunk loaded.
- **Nanobots**: Nanite Spire (area beacon) and Nanite Tether (personal beacon), 16 stackable effect modifiers (including creative flight, flight speed, saturation and extra health), Nanite Weave armor, Nanite Excavator (area mining) and upgrade modules.
- **Void Resourceful Laser** (9 tiers) with three kind modifiers: Stone, Botanic and Mob Drops. It mines whatever its installed modifiers allow.
- Umbraline, the Resonators (miner catalysts) and the Yield Oracle, which shows the exact chance of every drop. JEI shows the exact percentages and lists the matching modifier as a catalyst in each section.
- **Structure Deconstructor**: sneak and right-click a controller to take its whole structure apart and get the blocks back.
- **Coolant vents and overheating** for the miners, solar panels and the new machines. Off by default (enable "cooling" in the features config).
- **Switches for everything**: config/voidminers-features.json5 turns any machine, tier or item on or off, and every new module has its own config file.
- **Creative tab sub-categories** (Fractal, embedded): General, Solar Panels, Solar Upgrades, Miners, Miner Upgrades, Lasers, Generators, Storage, Nanobots and Cooling.

### Fixes
- Translated tooltips no longer show raw %s and %d placeholders.
- Fixed flickering stripes on layered frames and modifiers.
- Frames of different tiers now connect to each other, so two structures next to each other join seamlessly.

### Changes
- The Void Miner and the Solar Panel can now be switched off per tier, and they support the new heat system.
- Miner recipes accept an optional kind (ore, resource, botanic, mob) for KubeJS.
- New Face Configurator, Yield Oracle and Structure Deconstructor textures.

### Breaking changes for addons
- `JeiPlugin#addRecipeToTier(int, List, IRecipeRegistration)` was replaced by `addRecipeToCategory(MinerCategory, List, IRecipeRegistration)`. The plugin now registers one JEI category per machine family and tier, and `MinerCategory` takes a `MinerKind`.
- Miner recipes now carry a `kind` (default `"ore"`). The Void Miner only uses `ore` recipes. Recipes of the other kinds are used only by the Void Resourceful Laser. `MinerRecipe` and its builder have new overloads that take the kind, so custom codecs that copy `MinerRecipe` must carry the field.
- `MinerControllerBE` has a new protected constructor that takes the block entity type. Its tick logic moved into a private `tickMiner` behind the feature switch and the heat system, so subclasses that override `tick` must call `super.tick(...)`.
- The recipes of the Void Miner and Solar Panel families, the Structure Builder, the Face Configurator and the storage upgrades now carry the `voidminersremastered:feature_enabled` condition. Datapacks that override them by id keep working.
- A Void Miner or Solar Panel tier switched off in `voidminers-features.json5` does nothing and is hidden from the creative tab and JEI.
- The layered block model templates (`dual_layer`, `triple_layer`, `quad_layer`) are now offset by 0.002 per layer to stop z-fighting. Resource packs that override them should do the same.

### Lineas de codigo cambiadas
+35969 −1679

## 🚀 [2.0.3-1.21.1] 26/10/2026 13:59

### Additions
- **Thaumaturge support**: miners can mine Amber, Cinnabar and Quartz ores (stone and deepslate) and Essentia Crystals of Aer, Aqua, Ignis, Ordo, Perditio and Terra.

### Fixes
-

### Changes
-

### Lineas de codigo cambiadas
+853 −60
