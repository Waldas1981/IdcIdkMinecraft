# Optimise

A client-side Fabric utility mod for **Minecraft 26.3 (Wilderness Bound)** that aims to be
useful the whole time you are on an SMP — information when you want it, automation when you
grind, and a clean dashboard to turn any of it on or off.

Press **`#`** in game (the physical hash key, left of Enter on a UK layout) to open the
dashboard. Everything is a module; nothing runs that you have not switched on.

- **Client side only.** No server install, no mixins, no packets beyond what vanilla already
  sends. Fair-play friendly: ESP reads what your own client already renders, and the builder
  places blocks with ordinary right-clicks at normal reach.
- **Built for 26.3.** Targets the current stable release (Java 25, SDL keyboard), with the
  dashboard, HUD and keybinds wired through Fabric API's 0.170.0+26.3 surface.

## Every feature

### Dashboard (`#`)
1. Five categories — **RENDER, HUD, PLAYER, PVP, BUILD** — one button per module with a live
   `[ON] / [off]` label, value modules cycle their setting on click, `Done` or `Esc` closes.
2. Quick keys stay bound alongside it: `#` dashboard, `H` player-ESP, `K` HUD master,
   `G` auto-tool, `B` builder, `Z` hold-zoom (all rebindable in Controls → Optimise).

### RENDER — overlays
3. **Player ESP** — green outlines on other players, name + distance label.
4. **Hostile ESP** — red outlines on monsters.
5. **Passive ESP** — aqua outlines on animals.
6. **Item ESP** — yellow outlines on dropped items.
7. **Container ESP** — orange outlines on chests/barrels/etc. inside the container range,
   rescanned automatically as you move.
8. **Waypoints** — magenta boxes + name/distance on every saved waypoint.
9. **ESP range** (32/48/64/96) and **container range** (16–64) cycled from the same screen.
10. Projection is computed on the HUD from your own eye position and FOV, so outlines show
    through walls without touching the world render pipeline.

### HUD — the info layer
11. **Info stack** (top-left): XYZ, facing + yaw, FPS, ping, memory %, world clock, biome,
    horizontal speed, nearest waypoint with distance.
12. **Keystrokes + CPS** (bottom-left): WASD cells, LMB/RMB cells, live clicks-per-second.
13. **Armour + durability** (bottom-right): helmet/chest/legs/boots cells with a
    green→red durability bar each.
14. **Potion effects** (top-right): effect name, remaining time, amplifier.
15. **Stock counts**: totems, golden apples and ender pearls anywhere in your inventory.
16. **Attack cooldown bar** under the crosshair while it recharges.
17. **Low-health warning**: pulsing red screen flash below 6 HP.

### PLAYER — quality of life
18. **Auto tool** — while holding attack, swaps to the best tool for the block you are
    about to break (mining speed comparison, hotbar only).
19. **Auto sprint** — keeps you sprinting while moving forward with food to spare.
20. **Auto eat** — eats the food in your selected slot when hunger drops to 17 or below.
21. **Zoom** — hold `Z` for a smooth 30-FOV zoom, releases back to your setting.
22. **Fullbright** — raises gamma to the legal maximum while enabled, restores it after.

### PVP — read the fight
23. **Combo counter** — consecutive hits on the same target; resets when you take damage,
    switch targets, or ten seconds pass.
24. **Reach display** — distance to whatever you last hit or interacted with.
25. **Target box** — white outline on the entity under your crosshair.
26. **Low-health warning** toggle for the flash above.

### BUILD — schematic builder & world tools
27. **Schematic builder** (`B`) — reads `config/optimise_schematic.txt` (plain
    `x y z block` lines, `#` comments, first line the structure name) and places each block
    with a normal right-click, in order, with a configurable delay between placements,
    refusing to act beyond four blocks of reach. A small hut is written on first run so you
    can see it work immediately.
28. **Placement delay** (1/2/3/5/8 ticks) — slower looks like a person, faster finishes
    the job.
29. **Waypoint manager** — add a waypoint at your feet, remove the nearest one, or clear
    all of them; stored in `config/optimise_waypoints.txt`.
30. **Reload schematic** — re-reads the file after you edit it.
31. **Death waypoint** — when you die, a `Death` waypoint is saved at that spot so you can
    find your gear.

### Under the hood
32. All switches persist to `config/optimise.properties` and load on startup.
33. Waypoints persist to `config/optimise_waypoints.txt`.
34. Everything renders through one Fabric HUD element — no mixins anywhere in the mod.

## Installing

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 26.3
   (0.20.1 or newer) and Fabric API (0.170.0+26.3 or newer).
2. Drop `optimise-1.0.0.jar` into your `mods` folder.
3. Launch the game, join a world, press `#`.

## Building

```bash
./gradlew build
```

Requires JDK 25. The jar lands in `build/libs/`.

## Fair play

Optimise is client-side and server-agnostic, but that does not make every module welcome
everywhere. ESP and the builder in particular may be against the rules of the server you
play on — check first, and when in doubt leave the modules off.

## License

MIT — see [LICENSE](LICENSE).
