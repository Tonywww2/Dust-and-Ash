# Dust and Ash 0.2.4

New on all versions:

- The Eternal Light Crystal, the Forever Dark Crystal and the Void Crystal can be made. Their recipes need other crystals that a fission reactor has filled with neutrons. The Light Forged Halo, the Dark Forged Halo and the Imaginary Ring, which need these crystals, can now be made in survival.
- New 3D models and textures for the Titanium Alloy Straight Sword, Titanium Alloy Great Sword, Gale Otaijutsu, Sunburn Mega Sword, 疾風迅雷, Lord Of Blood and Rotten Blade.
- New animations for the 疾風迅雷, the Lord Of Blood and the Gale Otaijutsu, with parts that shine in the dark:
  - The 疾風迅雷 aims, recoils and flashes when it shoots, and its shots can be seen as lightning. It draws lightning out of its target when it gains charges, and lightning strikes it when its charges are released. The blade shows whether it has charges and whether they are released.
  - The Lord Of Blood lights one of its points for every charge. It has new animations for its circle, for the strike at the end, for letting go early and for spending the charges.
  - The Gale Otaijutsu spreads its feathers in a whirl of wind when it throws its wielder into the air, and a hit out of a fall leaves a cut of wind.
- New textures for 37 items: dusts, crystals, gears and other machine parts, the Soul of Light, the Pure Darkness, the Nano Machine and trinkets. New textures for 11 blocks: Strengthened Cement, Titanium Sand Block, Energized Cobblestone, the Integrated Frames, the Centrifuge Accelerators and the Automatic Milling Recycler.
- Judgement has an icon of its own instead of the one of the Apotheosis Crystal.

Changed on all versions:

- Judgement, which is a necklace, is now made of a Titanium Tungsten Alloy instead of a Titanium Alloy Great Sword.

New in the guide book, which 26.4.1 does not have:

- A chapter on materials: metals, alloys, gems, solvents, energy and machine parts.
- A chapter on equipment: weapons, armor, tools, trinkets, crystals and the Nano Machine.
- Entries on the Item Sender, the vacuums, and the fuel and coolant of the fission reactor.
- The English pages now tell as much as the Chinese ones. The entry on building a fission reactor has all steps.

Fixed on all versions:

- The Item Sender sent Placeholders into the mod's own machines. They now always stay in the sender.
- When an Item Sender sent items into one of the mod's machines in another chunk, its own chunk was not always saved, so that the items could be in both places after the world was loaded again.

Fixed on 1.20.1 and 1.21.1:

- On a server, the Lord Of Blood went on with its circle after it was let go early.
- Two players with a Lord Of Blood saw both weapons move when one of them used it.

Fixed on 26.1.2 and 26.4.1:

- The icons of the Gale Otaijutsu and the Lord Of Blood were cut off at the edges of their slots.

Available for Minecraft 1.20.1 Forge and Minecraft 1.21.1, 26.1.2 and 26.4.1 NeoForge.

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
