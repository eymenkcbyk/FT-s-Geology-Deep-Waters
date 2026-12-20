<p align="center"><img src="docs/brand/banner-1200x400.png" alt="FT's Geology: Deep Waters" width="720"></p>

# FT's Geology: Deep Waters

An addon for **FT's Geology** that takes its sea down to its real depth.
The ocean floor falls from the continental shelf to abyssal plains near 4,000 m and into trenches past 6,000 m, and
getting there takes the gear and the care that real diving does.

Minecraft 1.21.1, NeoForge 21.1.x. (The Forge 1.20.1 version is on the `main` branch.)

## What it adds

- **A deep ocean.** A new world type whose sea goes down to Y=-512, about 6,500 m: shelves and slopes cut by canyons,
  abyssal hills, seamounts and flat-topped guyots, and arcs of trench into the hadal zone.
- **The sea floor's own rock.** Pillow basalt and gabbro under calcareous and siliceous ooze, abyssal clay with
  manganese nodules, terrigenous mud on the slopes, hadal mud in the trenches.
- **Diving that behaves like diving.** Gas loads the body's tissues at depth and has to come out on the way up, with
  decompression stops worked out by a Bühlmann model. Nitrogen narcosis, oxygen toxicity, the cold of deep water.
  Air, nitrox and trimix, blended and filled by a compressor.
- **Gear and instruments.** Mask and snorkel, fins, wetsuits, scuba sets, a depth gauge and a full dive computer, a fish
  finder, a side-scan sonar, a metal detector, a harpoon gun.
- **Vehicles.** Three submarines with a cabin you look out of, depth ratings and parts to fit, a work submarine with an
  arm and drill bits, a diving bell, an atmospheric diving suit, and a dock that charges and repairs.
- **Life at every depth.** 99 creatures where they really live, from reef fish to anglerfish, sea pigs and snailfish,
  and seven mythic bosses: the kraken, the megalodon, the leviathan, Charybdis, the sea serpent, the siren and the
  trench crawler.
- **Places to find.** Galleys, galleons and steamships of their ages, whale falls, blue holes, sea caves with air
  pockets, lighthouses on offshore skerries, and caves kept by guardians with a hoard at the end.
- **A way in.** The Diver's Handbook and a line of advancements from the first dive to the bottom of a trench.

Find the new places with `/locate structure fts_deepwaters:lighthouse` and `/locate structure fts_deepwaters:guarded_cave`.

## Requirements

| Mod | Version | |
|---|---|---|
| NeoForge | 21.1.x for 1.21.1 | required |
| FT's Geology | 0.12.0-beta.2 or newer 0.12.x, for NeoForge 1.21.1 | required |
| GeckoLib | 4.9 or newer, for NeoForge 1.21.1 | required |
| Iris with any shader pack | | optional, not yet tested on 1.21.1 |
| Flowing Fluids | | optional, supported |
| Immersive Aircraft, Small Ships | | optional, parts and the diving bell work with them |

New worlds and new servers are Deep Waters worlds by default. Existing worlds keep their shallow sea: the deep ocean
only appears in a world made with this mod installed.

## Settings

The server settings (`serverconfig/fts_deepwaters-server.toml` in the world) cover the whole diving model: it can be
turned off, and the gear it asks for and the length of decompression stops can be scaled. The client settings
(`config/fts_deepwaters-client.toml`) set how dark the deep looks.

## Building

You need Java 21. GeckoLib comes from its own Maven repository; FT's Geology is not on one the build can reach, so put
its jar in `libs/` before building:

```
libs/fts-geology-1.21.1-neoforge-0.12.0-beta.2.jar
```

Then:

```
./gradlew build
```

The mod is written to `build/libs/fts-deepwaters-neoforge-1.21.1-<version>.jar`. `./gradlew runClient` starts a development
client.

## License

Everything here (code, textures, models and sounds) is free software under the
[GNU General Public License, version 3](LICENSE). The textures, models and sounds were made for this mod, by hand and
with the scripts in `tools/`.

## Supporting the project

If you enjoy the mod and would like to support its development, the Sponsor button on this repository and the donation
link on the CurseForge page are the places to do it. Thank you.

## Credits

Made by Eymen Koçbıyık.
Thanks to Jelada Studios for FT's Geology.
