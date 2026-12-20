# Changelog

All notable changes to Lantern Skies Core. Newest first. Versions before 2.4.0 were only released inside the Create: Lantern Skies modpack; see its changelog.

## 2.8.0

**Skybound Core.** A new part that joins Create and Oritech: a titanium sheet that takes a precision mechanism, a flux gate and an electron tube on a sequenced assembly line, then a press. Create: Lantern Skies 1.2.0 asks for it in rockets.

**Create Propulsion's fuel thrusters need air.** In the Overworld they keep full thrust up to y = 2000 and have none left at y = 4000, so leaving the planet takes a rocket. Ion thrusters, RCS and other dimensions don't change. The two heights are `motorCheioAte` and `motorParaEm` in `caminhos-server.toml`, under `[voo]`.

## 2.7.2

**Less wasted work on the render thread.**

- The noise behind Cosmonautics' sun texture is now computed on background threads. The render thread only builds and uploads the finished texture.
- Ars Nouveau drew the sky, the clouds and the rain a second time on every frame, for a hidden texture that only its Skyweave block shows. That now happens only while a Skyweave block is being drawn, or was in the last two seconds.

- Cosmonautics worked out the twinkle of every star on every frame, even by day, when their brightness is zero. By day it now skips them.
- Iron's Spells looked through the viewer's curio slots for its invisibility ring for every entity, name tag and radar dot on every frame. The client now looks once per tick.

In a client profile the first two went from 6.4% of the main loop's time to 0.2%.

**Flight limits, so that planes are worth building.**

- A firework rocket carries an elytra at 25 blocks a second instead of 33.5. Gliding and diving are unchanged.
- Oritech's jetpacks and Boosted Elytras, and the Cosmonautics jetpack, push a player sideways up to 25 blocks a second. Nothing changes where there is no gravity.
- Both speeds are in `caminhos-server.toml`, under `[voo]`.

## 2.7.1

**Smoother frame rate.** Cosmonautics redrew the plasma texture of its sun on the CPU every game tick, even with its custom sky turned off. A client profile showed it taking 13% of the render thread. The Core now redraws it every 10 ticks: it costs about 1%, and the sun still moves.

Xaero's World Map asked the graphics driver for its free video memory on every frame, a synchronous query on the render thread. It now asks once a second.

## 2.7.0

**One ore line across Create, Oritech and Thaumaturge, with no dead ends.** Every step smelts or melts, and each machine you add multiplies what you already get.

- Create's crushed ores go in Oritech's fragment forge: 1 clump and 6 small clumps (1.67 clumps, a raw ore gives 1.33). Crushing wheels before the forge are worth 25% more.
- Thaumaturge clusters crush into 2.5 crushed ores on average in Create's crushing wheels, and give 2 clumps and 6 small clumps in the fragment forge. Create: Thaumaturgy's own cluster crushing should be turned off (the modpack does it).
- Clumps smelt into an ingot (Oritech's only went to the centrifuge), and clusters smelt into 2 ingots. The smeltery melts clumps, small clumps, gems, dusts and clusters.
- With JAOPCA installed, the recipes of the Core that overlapped JAOPCA's turn off: Oritech recipes for titanium, cobalt, lithium, thorium and zinc, plus crushing mithril and cobalt ores. In their place the Core adds:
  - heated Create mixer recipes (2 gems make 3 ingots) for every metal;
  - Oritech's refinery numbers for every metal (a raw ore and 250 mB of sheol fire give 2 clumps). Turn JAOPCA's own refinery recipe off in its config, since it gives 3 clumps.
- Thaumaturge's lead cluster also comes from raw lead, and smelts into 2 lead ingots.
- Per raw ore: furnace 1, fragment forge 1.33, cluster 2, centrifuge with acid 4, atomic forge 8, refinery line 12, and 25 for crucible, crushing wheels, fragment forge, acid and atomic forge.

**New Oritech resource nodes for the bedrock extractor.**

- Nodes come in groups of ores that belong together, and the rarer the ore, the smaller its share of the group and the rarer the group. They generate with Oritech's own node feature: a node patch on the bedrock and a boulder of the group's ores above.
  - Overworld: zinc 3 : lead 2 (1 in 380 chunks), lithium 2 : titanium 1 (1 in 450), thorium 2 : Oritech's uranium 1 (1 in 500), cinnabar 2 : mithril 1 (1 in 600).
  - Nether bedrock floor, under magma blocks: quartz 4 : Oritech's gold 3 : cobalt 2 (1 in 60), under a boulder of blackstone with nether quartz ore, gilded blackstone and the new cobalt ore in blackstone; and ancient debris alone (1 in 1500), under a basalt boulder with a few debris. The extractor mines ancient debris four times slower.
- New block: cobalt ore in blackstone. It has the same tags, drops and recipes as Modern Foundry's cobalt ore.
- The extractor gives the raw ore that Almost Unified keeps for each metal. Nodes only generate in new chunks.

**Ore Processing in EMI.** A page for each metal, after GregTech's: a tree from the raw ore through every step to ingots, with the yield of each step. Hover a machine for its numbers; click any slot for its real recipes. It only shows the steps the metal has.

**Create Ore Excavation veins** for the metals it lacks, in the node groups: lead and zinc, lithium and titanium (900 ticks, 256 stress), thorium and uranium, cinnabar and mithril, and cobalt and quartz in the Nether (1200 ticks, 512 stress, spread like its diamond veins). The second ore of a vein comes half the time. They are slower than the mod's own iron (600 ticks), so the Deep Drill on a node stays the fast late-game source.

**Quest book shortcuts.** The apostrophe key (change it in Controls) and a book button beside the inventory open the FTB Quests book.

**Starting Akashic Tome.** With Akashic Tome installed, every player gets once a tome that already holds the quest book, Materials and You and the Tattered Tome.

Server and players: update together with the modpack (1.1.0 or later).

## 2.6.0

**Mobs drop nuggets instead of whole ores, ingots and gems.** Spawner farms stay useful for metals, but as a side source.

- Any ore, raw ore, ingot or gem a mob drops becomes 1 to 3 nuggets of the same material. This covers every mob, including mobs from other mods and kills made by the ApotSpawner Nexus. For example, the Citadel Keeper of Iron's Spells now drops Debris Scrap (Modern Foundry's netherite scrap nugget) instead of netherite scrap.
- New diamond and emerald nuggets. Nine make a gem, a gem splits into nine, and each nugget melts into a ninth of a gem in the smeltery.
- Modpacks: the rule is the global loot modifier `caminhos:mob_nuggets` (`min` and `max` nuggets per item), so a datapack can change it or turn it off.
- Server and players: update together with the modpack (1.0.12 or later).

## 2.5.4

**The Create Style resource packs can be switched off again.**

- The three optional packs (AE2, Tinkers, Oritech Create Style) are now loaded as ordinary resource packs. Before, the Core added a forced copy of each, so they showed up twice in Options > Resource Packs and could not be turned off.
- The Core switches each pack on once, the first time it finds it in `resourcepacks/`, and remembers that in `config/lantern-skies-style-packs.txt`. After that your choice in Options is respected.
- Server and players: update together with the modpack (1.0.10 or later).

## 2.5.3

- Fixes the Meteorite Compass in Applied Energistics 2 (it was drawn with scrambled textures).
- **The Create Style art is no longer inside this jar.** It moved to three separate, optional resource packs (AE2, Tinkers, Oritech),
  each with its own licence and credits. Put their zips in `resourcepacks/` and the Core turns them on by itself; without them the
  mods look like their originals. The Core is now MIT-only, with no third-party art.

## 2.5.2

- The mod is now **MIT licensed** (it was All Rights Reserved), and its source is open.
- Internal cleanup only: classes renamed to English. Nothing changes in the game, and worlds, tools and configs from 2.5.1 work as they are. Updating is optional.

## 2.5.1

**Fixes upgrades that could not be added to Tinkers tools and armor.**

- Since 2.5.0 (one slot per upgrade), the Tinker Station could pick the "next level" recipe for a tool that did not have the upgrade yet, and answer "requires the tool to have at least ... I". It could also ask for a new slot when levelling an upgrade up. All upgrades now pick the recipe that matches the tool's level.
- Miner's Fervor: levels that share the same items now apply in order.
- Hydraulic (the small recipe) now takes Prismarine Shards. It was asking for Prismarine Crystals, which collided with Cooling.

Tools you already upgraded are not changed. Server and players should both update.

## 2.5.0

### Tinkers slots work like Apotheosis
- Every upgrade and defense modifier takes its slot only at level 1. The next levels cost materials only.
- Removing a modifier gives the slot back when its last level goes.
- Tools and armor made before this update get the slots of their extra levels back, once: as soon as they are in your inventory, in a chest or backpack you open, or on the table when you modify them.

### Defense follows Apothic Enchanting
- Defense modifiers stop where Apothic stops the enchantment they copy: Melee and Magic Protection, Dragonborn, Shulking and Turtle Shell at 8, Fire and Blast Protection at 9, Projectile Protection at 11, Revitalizing at 5.
- Each protection point now protects 2.5%, like Apothic's protection (was 4%). The total cap is still 80%.

- Item Frame, Minimap, Shield Strap and Tank have no level cap, so they still take one slot per level (they add capacity).

### Metal rebalance
Every metal this pack adds now has its own handle, bow and armor profile, and the strength follows what it costs to make:
- **Duratium** (platinum + netherite) is on par with Manyullyn: same 1250 durability, but a mining metal (8.5 speed, +20% mining handle) where Manyullyn is a weapon metal.
- **Prometheum** (atomic forge: Heisenberg compensator + 2 overcharged crystals) is far above everything else: 9000 durability, 9 attack, 20 mining speed, and a handle with +45% attack speed. Its Tinkers tools beat Oritech's promethium tools in durability, mining speed, damage per hit and damage per second.
- **Adamant** (nickel + diamond, no netherite) is a little below Manyullyn: 1150 durability, 3.25 attack, sturdy armor with 10% knockback resistance.
- Nethersteel (heavy hitter), Pyrium (quick strikes, fast bows) and Void Metal (glass cannon: 3.5 attack, 900 durability) now differ in handle, bow and armor.
- Cast Iron, Nickel, Thaumium, Biosteel, Energite and Mithril got their own handle, bow and armor profiles too.

### Tinkers books
- Netherite-tier metals of this pack (Titanium Alloy, Adamant, Duratium, Nethersteel, Pyrium, Void Metal, Prometheum) now show in Fantastic Foundry. The others already showed by tier.
- New pages for the Electric Heater (Mighty Smelting and Fantastic Foundry) and for the metals this pack adds to the smeltery.

### Fixes
- **Mending on Tinkers tools works again.** Experience orbs now repair a damaged Tinkers tool or armor piece with Mending, 2 durability per point, like vanilla.
- **Broken textures:** Luck and Experienced (and some other modifiers) showed a purple and black square on swords, hand axes, kamas, mattocks, pickadzes and other tools. Every modifier now has its texture.
- **Experienced** now works on all armor pieces (helmet, chestplate, leggings and boots), not only leggings.
- The enchantment modifiers (Mending, Life Mending, Miner's Fervor, Capturing and the rest) no longer give the enchantment glint. Each one draws its own mark on the tool instead.

### Iron's Spells 'n Spellbooks
- The 11 upgrade orbs are Tinkers modifiers: Fire, Ice, Lightning, Holy, Ender, Blood, Evocation, Nature, Mana, Cooldown and Protection. Each level gives the same bonus as at the arcane anvil (+5% spell power of the school; Mana: +50 max mana), up to 3. Armor while worn, tools while held.
- The arcane anvil imbues spells into any Tinkers tool or armor piece.

### Ars Nouveau
- New armor modifiers **Mana Boost** (+25 max mana per level) and **Mana Regen** (+2 mana regen per level), up to 7 like the enchantments with Apothic Enchanting. Level 1 takes an upgrade slot.

### Thaumaturge
- New modifier **Vis Attunement** for Tinkers armor: 2% vis discount per level, up to 3 per piece.
- Goggles of Revealing go onto a Tinkers helmet at the infusion matrix.
- Runic shielding works on Tinkers armor.

### Electric Heater: heating coils
- The Electric Heater now needs a **heating coil** inside, never used up. **Heating Coil** (copper, redstone, iron): 1000 degrees. **Blazing Heating Coil** (a Heating Coil wrapped in blaze rods and gold): 1500 degrees, as before.
- Right-click the heater with a coil to put it in (swaps out the old one); sneak with an empty hand to take it out. Breaking the heater drops the coil.
- **Existing heaters have no coil after the update and stop heating until you put one in.**

### Performance
- Tool levelling: the per-tick check of every inventory no longer copies each Tinkers tool's data twice per tick; it reads it in place and only does work when a tool needs Improvable or has a level up to show.
- Slot refund, ring charging and the Electric Heater spread their periodic work across ticks, the ring charge rules are parsed once instead of every second, and the refund check reads the tool's mark without copying its data.

### Create Style resource pack (built in, always on)
- **Applied Energistics 2** in Create's look, with the textures of Create Energistics 1.1.2 by Halex (MIT). The pieces made for an older AE2 that would draw broken on AE2 19 (covered, smart and dense cables, charger, inscriber, crafting CPU lights and a few more) keep AE2's own look.
- **Tinkers smeltery and foundry** in Create's style: the original grain and detail on warmer tones, bevelled bricks and casings, riveted copper fittings on the smeltery and brass on the foundry.
- **Oritech machines** recoloured to Create's brass (copper for the heat machines: foundry, powered furnace, generators, steam engine, atomic forge), dark wood and andesite, including the machine paint colours (softened).
- It loads on top of other resource packs and shows as "Lantern Skies: Create Style" in the resource pack list.

## 2.4.0

### Tinkers modifiers reach Apothic Enchanting's levels
Modern Foundry modifiers that mirror a vanilla enchantment now go as high as Apothic Enchanting takes that enchantment (its default config). Same recipes as before; only the level cap is higher, and each level still costs its slot and materials.

| Modifier | Was | Now | Enchantment |
|---|---|---|---|
| Sharpness | 5 | 9 | Sharpness |
| Smite, Bane of Sssss | 5 | 10 | Smite, Bane of Arthropods |
| Antiaquatic, Killager, Cooling | 5 | 10 | Impaling (and the same damage-vs-mob family) |
| Haste | 5 | 9 | Efficiency |
| Power | 5 | 9 | Power |
| Reinforced | 5 | 8 | Unbreaking (90% at level 8) |
| Armor Pierce | 3 | 8 | Breach |
| Arrow Pierce | 4 | 8 | Piercing |
| Lure | 3 | 8 | Lure |
| Depth Strider, Respiration, Soulspeed | 3 | 7 | Depth Strider, Respiration, Soul Speed |
| Knockback, Punch, Thorns | 3 | 5 | Knockback, Punch, Thorns |
| Quick Charge | 4 | 5 | Quick Charge |
| Sweeping Edge | 3 | 4 | Sweeping Edge (at 4 the sweep already deals the full hit) |
| Luck | 5 | 8 | Fortune and Looting |

- Luck levels 6 to 8 take a rabbit's foot with diamond and emerald blocks, netherite, a totem of undying and a nether star. Only level 1 takes a slot, as before.
- The enchantment modifiers follow their Apothic levels too: Capturing and Nature's Blessing go to 7, Icy Thorns and Rebounding to 5.
