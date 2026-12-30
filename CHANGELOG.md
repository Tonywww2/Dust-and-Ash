# Dust and Ash 0.4.2

Changed on all versions:

- The Neutron Port, the Neutron Guide, the Crystal Bend, the three Neutron Containers, the Bombardment Chamber and the Death Ray have descriptions. They say what the block does, with Alt how to use it, and with Shift the exact numbers.
- New textures for these eight blocks. Where neutrons go in and where they come out looks alike on all of them.
- The Neutron Guide has raised edges.

Available for Minecraft 1.20.1 Forge and Minecraft 1.21.1, 26.1.2 and 26.4.1 NeoForge.

# Dust and Ash 0.4.1

Changed on all versions:

- The JEI page of the Integrated Block shows the ×2 of the beacon next to the result, with an arrow from the beacon to it.

Fixed on all versions:

- With a shader pack and a mod that generates frames, such as GGTU, the Outside was plain black in the frames it generated.
- With a shader pack and a mod that culls what is hidden, such as SketchRender, the Outside was plain black on the ground and around creatures.
- With a shader pack, the Outside slowed the game down on ground full of grass and flowers. Now it takes only a small part of that time. What covers the plants is a little rougher, above all from farther away, and the Outside casts no shadow.

Available for Minecraft 1.20.1 Forge and Minecraft 1.21.1, 26.1.2 and 26.4.1 NeoForge.

# Dust and Ash 0.4.0

New on all versions:

- Reactor Simulator: a handheld terminal that tries out the core of a fission reactor before anything is built. It shows temperature, efficiency, neutrons, energy and the materials at once. Used on the Controller of a finished reactor, it takes over that core.
- Control rods weaken or stop the reaction. The arrows on the screen of the Fission Reactor Controller or a redstone signal move them.
- A comparator reads the temperature from the Fission Reactor Controller: 8 is the ideal temperature, 15 the highest.
- Cooling Cells glow blue while they carry heat away.
- The neutrons of a reactor can be led away, stored and used:
  - A Neutron Port in the wall lets them out as a beam.
  - A Neutron Guide leads the beam straight on without loss, a Crystal Bend leads it around a corner. Without a guide the beam also passes through air, metal and stone, but it gets weaker and is gone after three blocks. Water and ice stop it. It hurts whoever stands in it, whatever armor they wear.
  - A Neutron Container holds over 67 million neutrons. Half of them decay every ten minutes, and electrons and hydrogen remain. The Light-Lined Neutron Container keeps them ten times as long, the Formless Neutron Container for ever. The configuration has `neutronHalfLife` and `neutronHalfLifeInLight`.
  - A Bombardment Chamber exposes up to a stack of items at once. The dose decides what they become.
- In the Bombardment Chamber metals become heavier ones, from aluminum to uranium, and leave an electron each.
- Neutrons as a weapon:
  - A Death Ray at the end of a beam shoots a ray 64 blocks long while it has a redstone signal. The more neutrons it gets, the more it hurts.
  - The Neutron Ray Gun shoots one 32 blocks long. It is charged in a Bombardment Chamber, and its neutrons decay as well.
  - The rays go through armor, shields, stone and metal and pierce one creature after the other. Water stops them. Creatures with little water in them, such as skeletons and golems, take half the damage; the tag `dustandash:holds_little_water` lists them.
  - Six plugins for the gun: Light-Lined Cell, Formless Cell, Activation Amplifier, Activation Filter, Steering Crystal and Beam Collimator. Two fit at a time. They go in and out with a right click in the inventory.
  - What a ray hits becomes radioactive, blocks included. It is hurt for a while and heals only half as much. Items on the ground are bombarded, but they absorb few neutrons.
  - With Mekanism or NuclearCraft (from 1.21.1 on its mod Nuclear Radiation), these handle the radiation instead.
  - The configuration has options for the damage, the gun, its plugins and radioactivity.
- The guide book has entries on the layout of the core, on leading neutrons out, on storing them and on neutron rays.
- Illumiarms: weapons of light that are taken apart and put together by hand. Hold one, sneak and press the use key.
  - Bodies of ash steel and titanium-tungsten, each in a balanced and a melee shape. They set how much light there is and how much fits.
  - Heads give the form: Pierce is a beam that goes through a whole line, Blade three slashes and a dash. With two forms, a key changes between them during a fight.
  - Mirrors change the way of the light: further, split in three, or all on one target.
  - Cores give it one of the five elements, or two of them. Hits leave a mark, and a hit with another element on a marked target sets off one of ten reactions.
  - Petals make something more happen at a certain moment. They grow on Lamp Flowers; the dust they are fed and the light around them decide which petal it will be.
  - Attacks bring back light, skills use it. Whoever uses too much of it at once hits harder, but suffers more, and is overexposed in the end. Hits right after a change of form fill the bloom.
- Every part of an Illumiarm is a file of a data pack, which can be changed, removed or added to. Other mods can bring their own actions, triggers, effects and sources of light, see `docs/ILLUMIARM.md`. The rules for all of them are in the configuration.
- JEI shows what each part of an Illumiarm does, all reactions, and how each petal is grown. The guide book has a chapter on Illumiarms.
- Connected textures with the optional mod Athena: twelve blocks join into one surface when they stand side by side. They are the Fission Reactor Casing, Strengthened Cement, the Block of Ash Steel, the three Integrated Frames, the Ash Collector, Smooth Cobblestone, the Cooled Magma Block, Energized Cobblestone, Netherite Mud and Cobblestone with Moss. Without Athena they look as before.

Changed on all versions:

- The fission reactor has new rules. What the neutrons of a Fuel Cell meet first in each of the six directions decides everything:
  - The wall: they leave the core as output.
  - Another Fuel Cell behind exactly one Cooling Cell: both cells become more active.
  - Another Fuel Cell with nothing in between: more heat and nothing else.
  - Anything else: they are lost.
- The reactor makes energy from the heat that its Cooling Cells carry away, no longer from neutrons. Existing reactors go on running, but a core full of Fuel Cells yields very little now.
- The temperature settles by itself. The closer it is to the ideal temperature of the fuel, the higher the efficiency.
- The Bombardment Chamber takes the place of the neutron slot of the Fission Reactor Controller and of the nine crafting recipes for items full of neutrons. Materials, electrons, products and the dose of 1,280 neutrons are the same. Items that already hold neutrons count in the chamber, and what lies in the slot comes out by itself.
- JEI shows the recipes of the Bombardment Chamber, with the dose and the time, instead of the page about the neutron slot.
- A large reactor takes less than a third of the server time it took before.
- The blocks of the fission reactor look new.
- The configuration has `fissionReactorNeutronRate`, `fissionReactorEnergyRate` and `fissionReactorMinimumEfficiency` instead of the old options of the reactor.

Available for Minecraft 1.20.1 Forge and Minecraft 1.21.1, 26.1.2 and 26.4.1 NeoForge.

# Dust and Ash 0.3.1

New on all versions:

- JEI shows how items are filled with neutrons: which items the neutron slot of the Fission Reactor Controller takes, and how many neutrons they need.
- Items that are full of neutrons have a golden mark on their icon, in the inventory, in JEI and in the hotbar.

Changed on all versions:

- The JEI pages of the machines explain the recipes with pictures instead of words:
  - Integrated Block: which frames a recipe needs, where they stand, and where the beacon goes that doubles the result.
  - Milling & Assembly Machine: which workpiece to cut, which pieces to take out afterwards, and what to put in their place.
  - Centrifuge: how many seconds a recipe takes, without an accelerator and with each of them.
  - Ionizer: how many seconds a recipe takes, the block below the machine before and after, and whether the electrodes are used up.
- JEI shows a result that a recipe gives several times as one stack.

Fixed on all versions:

- With a shader pack in use, the Outside was plain black: on the ground, in the air, on the boss and on items, also in the hotbar and the inventory. It now shows its stars and red threads there as well.
- The Fission Reactor Interface piled up empty containers without a limit. From 1.21.1 on, with more than 99 of them in a slot it was no longer saved and lost everything inside. When a slot is full, they now drop out above the Controller.

Fixed on 1.20.1:

- Without a shader pack, pieces of the Outside in the sky of the boss fight that should be see-through were opaque.

Available for Minecraft 1.20.1 Forge and Minecraft 1.21.1, 26.1.2 and 26.4.1 NeoForge.

# Dust and Ash 0.3.0

New on all versions:

- A final boss, the Avatar of Azathoth. It has four phases, strikes to the beat of a drum, and changes its pace and its body after the way its opponents fight. Every further player who fights it gives it more health.
- A ritual that calls it. The Hollowed Guide, made of the guide book and Pure Darkness, tells how it is done. Without Patchouli, as on 26.4.1, it is made of an ordinary book. The ritual lifts the blocks around it out of the way and puts them back in the end.
- Two rewards for everyone who has fought it:
  - The Rift to the Outside, a trinket for the charm slot. Once its wearer has hurt a target enough, the Outside opens around that target. It slows everyone in it but the wearer, and from time to time deals a part of the damage taken in it to all of them.
  - The Imprint of a Shape, a small copy of what was built for the ritual. It can be set down on level ground.
- Four advancements for the book, the ritual and the boss.
- The weapons, Rock Solid, Indestructible, the vacuums and the machines have sounds and subtitles of their own instead of vanilla sounds. The client option `useLegacySounds` brings the old sounds back.
- Animated textures for 24 items: most crystals, the Soul of Light, the Pure Darkness, the Pure Energy, the Nano Machine, trinkets and weapons.

Changed on all versions:

- The 疾風迅雷, the Lord Of Blood and the Gale Otaijutsu also move in inventory slots.
- The tooltip of an item with neutrons looks like the screen of the Fission Reactor Controller and says when the item is full.

For servers and modpacks:

- Server and clients have to update together: 0.3.0 does not connect to older versions.
- The new section `Boss` of the common config sets the health of the boss, the damage of each move and the dimensions it can be called in. The one of the client config sets its effects, the camera shake and the sky.
- A data pack can change the ritual in `data/dustandash/rites/avatar_of_azathoth.json` and the rewards in the loot table `dustandash:gameplay/avatar_of_azathoth`. Other mods can add steps to the ritual.
- The Rift to the Outside spares entities in the tag `dustandash:outside_rift_immune`, which holds the boss.

New in the guide book, which 26.4.1 does not have:

- An entry on the Rift to the Outside, which appears once the boss is defeated.

Available for Minecraft 1.20.1 Forge and Minecraft 1.21.1, 26.1.2 and 26.4.1 NeoForge.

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
