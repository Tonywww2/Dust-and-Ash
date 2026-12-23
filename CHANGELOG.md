# Dust and Ash 0.2.3

New versions:

- Added Minecraft 26.1.2 and 26.4.1 on NeoForge. The version for 26.4.1 needs the beta builds of NeoForge and Curios, and it has no guide book because Patchouli is not available there yet.

Fixed on 1.21.1:

- The recipes of the Integrated Block, Energized Cobblestone, Empty Fuel Container, Cobblestone With Moss, gravel, moss blocks, netherrack and soul sand, and the Ionizer recipe of the End Portal Frame, asked for items that do not exist.
- The guide book showed a loading error instead of its pages.
- The advancements had no name and icon and did not appear in the advancement screen.
- Cutting a coral block gave one coral or coral fan instead of two.
- The mod's pickaxes, axe, shovel, hoe and armor could not be enchanted.
- Machine screens darkened the background twice.
- The liquid on the Ionizer's screen was opaque and covered the electrodes.

Fixed on all versions:

- Ionizer recipes that give Ash gave a barrier until the first `/reload`.
- A centrifuge lost what it was working on when the world was closed or its chunk was unloaded. It now goes on where it was. A centrifuge that is broken while it works drops the material and the catalyst.
- The heat, neutron and energy bars on the screen of the Fission Reactor Controller were invisible.
- Several tags had each other's contents:
  - The Nano Machine made reactor fuel and coolant unbreakable, so that they were never used up. It refuses them again.
  - The Integrated Block collected storage blocks instead of dusts and other materials.
  - The neutron slot of the Fission Reactor Controller also took fuel, coolant and Nano Machines, which no recipe needs with neutrons.
  - Gray Stained Glass and Gray Concrete were no valid walls of a fission reactor. They are again, and storage blocks still are.
- The config file described `galeOtaijutsuDamageRate` as something else and named a wrong default for `dustSourceChancePerTick`.

Available for Minecraft 1.20.1 Forge and Minecraft 1.21.1, 26.1.2 and 26.4.1 NeoForge.

# Dust and Ash 0.2.2

- Added four tiers of Centrifuge Accelerators. Adjacent centrifuges process recipes in 65%, 35%, 15%, or 10% of the original time; only the strongest adjacent accelerator applies.
- Added the Automatic Milling Recycler, which collects scrap from disabled cells of the milling machine directly behind it. Includes a configurable 5x5 grid and 18 inventory slots with item automation on all sides.
- Added crafting recipes, scrap item tags, English and Chinese descriptions, and guidebook entries for both machines.
- Added machine models aligned to Minecraft's 16-unit block grid and consistent texture scale.
- Tier II accelerators require one Ash Steel Structural Component. Recycler grid buttons have no hover highlighting or tooltips.

Available for Minecraft 1.20.1 Forge and Minecraft 1.21.1 NeoForge.
