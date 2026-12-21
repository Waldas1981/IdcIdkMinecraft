# Optimise

A small client-side Fabric mod for Minecraft **1.20.1** with a few quality-of-life
and PvP helpers. Everything is toggleable in game, no commands, no server side
required.

## Features

| Feature | Default key | What it does |
| --- | --- | --- |
| Player ESP | `H` | Draws a box around nearby players, visible through walls |
| Auto-builder | `B` | Builds the schematic from `config/optimise_schematic.txt`, bottom-up, within reach |
| PvP HUD | `K` | FPS, coordinates, LMB/RMB CPS, attack cooldown bar, keystrokes |
| Auto-tool | `G` | Swaps to the fastest hotbar tool for the block you are breaking |

See [SPEC.md](SPEC.md) for the detailed behaviour of each feature.

## Installing

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 1.20.1.
2. Drop `optimise-0.1.0.jar` and [Fabric API](https://modrinth.com/mod/fabric-api)
   into your `mods` folder.
3. Launch the game. First run creates `config/optimise.properties` and a sample
   schematic at `config/optimise_schematic.txt`.

Requires Java 17 (the one the vanilla launcher ships works fine).

## Configuration

`config/optimise.properties`:

```properties
esp=true
hud=true
autoTool=true
espColour=FF4040
espRange=64
hudColour=FFFFFF
builderPacing=3
```

Colours are plain RGB hex, `espRange` is the radius in blocks the ESP scans,
`builderPacing` is the number of ticks between placements.

## Schematic format

One block per line, `x y z`, relative to the block you are standing on when you
press `B`. Lines starting with `#` are comments. A 4th column is reserved for
block ids (not used yet - the builder takes whatever block is in your hotbar).
A small example hut is generated on first run so you can try it immediately.

## Building from source

```bash
./gradlew build
```

The jar ends up in `build/libs/`.

## Fair play note

ESP and the auto-builder are client-side only, but plenty of servers (especially
competitive ones) treat them as cheating. Check the rules of wherever you play
before toggling things on.

## License

MIT - see [LICENSE](LICENSE).
