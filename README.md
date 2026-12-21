# Optimise

A client-side Fabric utility mod for **Minecraft 26.3 (Wilderness Bound)** that aims to be
useful the whole time you are on an SMP — information when you want it, automation when you
grind, traps when someone walks into your base, and a clean dashboard to turn any of it on
or off.

Press **`#`** in game (the physical hash key, left of Enter on a UK layout) to open the
dashboard. Everything is a module; nothing runs that you have not switched on.

- **Client side only.** No server install, no mixins, no packets beyond what vanilla already
  sends. Fair-play friendly: ESP reads what your own client already renders, the builder
  and traps only perform ordinary right-clicks, and there is no aimbot or killaura
  anywhere.
- **Built for 26.3.** Targets the current stable release (Java 25, SDL keyboard), with the
  dashboard, HUD and keybinds wired through Fabric API's 0.170.0+26.3 surface.

## Every feature

### Dashboard (`#`)
1. Eight categories — **RENDER, HUD, PLAYER, PVP, TRAPS, FARMS, WORLD, BUILD** — one
   button per module with a live `[ON] / [off]` label, value modules cycle their setting on
   click, `Done` or `Esc` closes.
2. Quick keys stay bound alongside it: `#` dashboard, `H` player-ESP, `K` HUD master,
   `G` auto-tool, `B` builder, `T` trap arm/disarm, `Z` hold-zoom (all rebindable in
   Controls → Optimise).

### RENDER — overlays
3. **Player ESP** — green outlines on other players, name + distance label.
4. **Hostile ESP** — red outlines on monsters.
5. **Passive ESP** — aqua outlines on animals.
6. **Item ESP** — yellow outlines on dropped items.
7. **Container ESP** — orange outlines on chests/barrels/etc. inside the container range,
   rescanned automatically as you move.
8. **Waypoints** — magenta boxes + name/distance on every saved waypoint.
9. **Trap trigger box** — red outline on your configured trigger block.
10. **Trap block box** — orange outline on the lever/button/TNT the trap will fire.
11. **Grinder region box** — cyan outline around the monitored farm/grinder region.
12. **ESP range** (32/48/64/96) and **container range** (16–64) cycled from the same screen.
13. Projection is computed on the HUD from your own eye position and FOV, so outlines show
    through walls without touching the world render pipeline.

### HUD — the info layer
14. **Info stack** (top-left): XYZ, facing + yaw, FPS, ping, memory %, world clock, biome,
    horizontal speed, nearest waypoint with distance.
15. **Day counter + sunset timer** — "Day 42 – sunset in 4:32", then dusk/night.
16. **Nearby mob density** — hostile and passive counts within 32 blocks.
17. **Keystrokes + CPS** (bottom-left): WASD cells, LMB/RMB cells, live clicks-per-second.
18. **Armour + durability** (bottom-right): helmet/chest/legs/boots cells with a
    green→red durability bar each.
19. **Potion effects** (top-right): effect name, remaining time, amplifier.
20. **Stock counts**: totems, golden apples and ender pearls anywhere in your inventory.
21. **Attack cooldown bar** under the crosshair while it recharges.
22. **Trap status line** — "TRAP armed – Player on block at 12,64,-8", flips to
    "TRAP FIRED at …" for three seconds after a trigger.
23. **Grinder monitor line** — "Grinder: 4 hostile, 1 passive, 12 items" inside the region.
24. **Looking-at info** — block name and coordinates of whatever is under the crosshair.
25. **Low-health warning**: pulsing red screen flash below 6 HP.

### PLAYER — quality of life
26. **Auto tool** — while holding attack, swaps to the best tool for the block you are
    about to break (mining speed comparison, hotbar only).
27. **Auto sprint** — keeps you sprinting while moving forward with food to spare.
28. **Auto eat** — eats the food in your selected slot when hunger drops to 17 or below.
29. **Auto-totem** — under 10 HP, finds a totem in the hotbar and pulses the vanilla
    offhand-swap key to get it into your offhand, then restores your hotbar selection.
30. **Zoom** — hold `Z` for a smooth 30-FOV zoom, releases back to your setting.
31. **Fullbright** — raises gamma to the legal maximum while enabled, restores it after.

### PVP — read the fight
32. **Combo counter** — consecutive hits on the same target; resets when you take damage,
    switch targets, or ten seconds pass.
33. **Reach display** — distance to whatever you last hit or interacted with.
34. **Target box** — white outline on the entity under your crosshair.

### TRAPS — spring it when they step wrong
One trap profile, armed with `T` or the dashboard. All four triggers and all three actions
are client-legit: alerts are your own chat/actionbar, activations are normal right-clicks,
throws are normal use-item.

35. **Trigger: player on block** — set a block from the crosshair; fires when any other
    player's box touches that block expanded by the trigger radius (1–4).
36. **Trigger: pressure plate** — watch a placed plate; fires the moment its `powered`
    state flips true — a real redstone signal read straight from the block state.
37. **Trigger: approach** — fires when any player comes within radius × 4 blocks of the
    set position.
38. **Trigger: I'm hurt** — fires the moment you take damage (within 1.2 s), for
    retaliate-or-bottle reflexes.
39. **Action: alert** — actionbar banner plus a timestamped chat line naming the victim
    and position.
40. **Action: activate trap block** — right-clicks your configured lever/button/TNT the
    moment the trigger fires.
41. **Action: throw held item** — auto-faces the trigger point (plain view rotation) and
    uses the selected item: splash potions, ender pearls, snowballs, experience bottles.
42. **Cooldown** — 1/2/3/5/10 seconds between firings so it cannot spam.

### FARMS — grinders and automation
43. **Grinder monitor** — point at your farm/grinder, set the region, and watch hostile,
    passive and item counts inside it refresh twice a second (16–48 block radius).
44. **Auto bone meal** — keeps using the selected bone meal on the block under your
    crosshair while you hold the angle.
45. **Auto replant** — when the crosshair is on farmland with air above it and you are
    holding seeds (`*_seeds`), plants automatically.
46. **Auto water MLG** — tracking your own fall without any extra API: once you have
    fallen more than 6 blocks with a water bucket in the hotbar, it swaps to the bucket,
    places it on the block below you and swaps your selection back.

### WORLD — know the place
47. **Looking-at block info** (listed above in the HUD).
48. **Day counter + sunset timer** (listed above).
49. **Nearby mob density** (listed above).

### BUILD — schematic builder & waypoints
50. **Schematic builder** (`B`) — reads `config/optimise_schematic.txt` (plain
    `x y z block` lines, `#` comments, first line the structure name) and places each block
    with a normal right-click, in order, with a configurable delay between placements,
    refusing to act beyond four blocks of reach. A small hut is written on first run so you
    can see it work immediately.
51. **Placement delay** (1/2/3/5/8 ticks) — slower looks like a person, faster finishes
    the job.
52. **Waypoint manager** — add a waypoint at your feet, remove the nearest one, or clear
    all of them; stored in `config/optimise_waypoints.txt`.
53. **Reload schematic** — re-reads the file after you edit it.
54. **Death waypoint** — when you die, a `Death` waypoint is saved at that spot so you can
    find your gear.

### Under the hood
55. All switches persist to `config/optimise.properties` and load on startup — including
    trap and grinder positions.
56. Waypoints persist to `config/optimise_waypoints.txt`.
57. Everything renders through one Fabric HUD element — no mixins anywhere in the mod.

## Installing

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 26.3
   (0.20.1 or newer) and Fabric API (0.170.0+26.3 or newer).
2. Drop `optimise-1.1.0.jar` into your `mods` folder.
3. Launch the game, join a world, press `#`.

## Building

```bash
./gradlew build
```

Requires JDK 25. The jar lands in `build/libs/`.

## Fair play

Optimise is client-side and server-agnostic, but that does not make every module welcome
everywhere. ESP, the builder and the traps in particular may be against the rules of the
server you play on — check first, and when in doubt leave the modules off. Nothing in this
mod aims for you, moves for you, or fights for you: every combat-adjacent feature is a
readout or an ordinary interaction you could have done by hand, one step faster.

## License

MIT — see [LICENSE](LICENSE).
