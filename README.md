# Optimise

A client-side Fabric utility mod for **Minecraft 26.3 (Wilderness Bound)** that aims to be
useful the whole time you are on an SMP — information when you want it, automation when you
grind, combat assistance when you fight, traps when someone walks into your base, and a
clean dashboard to turn any of it on or off.

Press **`#`** in game (the physical hash key, left of Enter on a UK layout) to open the
dashboard. Everything is a module; nothing runs that you have not switched on.

- **Client side only.** No server install, no mixins, no modified packets — every action
  the mod takes is an ordinary click, swing or view write your own client could do.
- **Built for 26.3.** Targets the current stable release (Java 25, SDL keyboard), with the
  dashboard, HUD and keybinds wired through Fabric API's 0.170.0+26.3 surface.
- **Combat modules are opt-in and honest.** Killaura, triggerbot, aim assist and the auto
  clicker are included because you asked for the full set — they are off by default, and
  the guide and this README say plainly which of them servers object to.

## Every feature

### Dashboard (`#`)
1. Twelve categories — **RENDER, HUD, PLAYER, PVP, COMBAT, AUTOFIGHT, MOVE, TRAPS, FARMS,
   WORLD, BUILD, VISUALS** — one button per module with a live `[ON] / [off]` label, value
   modules cycle their setting on click, `Done` or `Esc` closes.
2. Quick keys stay bound alongside it: `#` dashboard, `H` player-ESP, `K` HUD master,
   `G` auto-tool, `B` builder, `T` trap arm/disarm, `Z` hold-zoom (all rebindable in
   Controls → Optimise).
3. The HUD tab carries **Open technique guide** — the in-mod encyclopedia (see below).

### RENDER — overlays
4. **Player ESP** — green outlines on other players, name + distance label.
5. **Hostile ESP** — red outlines on monsters.
6. **Passive ESP** — aqua outlines on animals.
7. **Item ESP** — yellow outlines on dropped items.
8. **Container ESP** — orange outlines on chests/barrels/etc. inside the container range,
   rescanned automatically as you move.
9. **Waypoints** — magenta boxes + name/distance on every saved waypoint.
10. **Trap trigger box** — red outline on your configured trigger block.
11. **Trap block box** — orange outline on the lever/button/TNT the trap will fire.
12. **Grinder region box** — cyan outline around the monitored farm/grinder region.
13. **ESP range** (32/48/64/96) and **container range** (16–64) cycled from the same screen.
14. Projection is computed on the HUD from your own eye position and FOV, so outlines show
    through walls without touching the world render pipeline.

### HUD — the info layer
15. **Info stack** (top-left): XYZ, facing + yaw, FPS, ping, memory %, world clock, biome,
    horizontal speed, nearest waypoint with distance.
16. **Day counter + sunset timer** — "Day 42 – sunset in 4:32", then dusk/night.
17. **Nearby mob density** — hostile and passive counts within 32 blocks.
18. **Keystrokes + CPS** (bottom-left): WASD cells, LMB/RMB cells, live clicks-per-second.
19. **Armour + durability** (bottom-right): helmet/chest/legs/boots cells with a
    green→red durability bar each.
20. **Potion effects** (top-right): effect name, remaining time, amplifier.
21. **Stock counts**: totems, golden apples and ender pearls anywhere in your inventory.
22. **Attack cooldown bar** under the crosshair while it recharges.
23. **Trap status line** — "TRAP armed – Player on block at 12,64,-8", flips to
    "TRAP FIRED at …" for three seconds after a trigger.
24. **Grinder monitor line** — "Grinder: 4 hostile, 1 passive, 12 items" inside the region.
25. **Looking-at info** — block name and coordinates of whatever is under the crosshair.
26. **Low-health warning**: pulsing red screen flash below 6 HP.
27. **Low-health / armour notices** (toggle): top-right banner when health drops to 6 or
    an armour piece falls under 10 durability — "Low health!", "Armor is nearly broken!".

### PLAYER — quality of life
28. **Auto tool** — while holding attack, swaps to the best tool for the block you are
    about to break (mining speed comparison, hotbar only).
29. **Auto sprint** — keeps you sprinting while moving forward with food to spare.
30. **Auto eat** — eats the food in your selected slot when hunger drops to 17 or below.
31. **Auto-totem** — under 10 HP, finds a totem in the hotbar and pulses the vanilla
    offhand-swap key to get it into your offhand, then restores your hotbar selection.
32. **Zoom** — hold `Z` for a smooth 30-FOV zoom, releases back to your setting.
33. **Fullbright** — raises gamma to the legal maximum while enabled, restores it after.

### PVP — read the fight
34. **Combo counter** — consecutive hits on the same target; resets when you take damage,
    switch targets, or ten seconds pass.
35. **Reach display** — distance to whatever you last hit or interacted with.
36. **Target box** — white outline on the entity under your crosshair.

### COMBAT — automated offense (off by default)
Every module here fires normal attack packets with your own view rotation; nothing is
injected and nothing is faked. Servers that ban automation will still object — the guide's
category 49 says the same thing in game.
37. **Killaura** — attacks the nearest valid target within 4.5 blocks (players and/or
    mobs, separate filters), rotates your view toward it first, respects the click-speed
    limit and the attack cooldown.
38. **Triggerbot** — the conservative variant: only attacks while your crosshair is
    actually over the target.
39. **Aim assist** — soft rotation toward nearby targets; no snap, no lock.
40. **Auto clicker** — swings on a timer while you hold attack, at a configurable rate
    (6–20 CPS cycle button).
41. **W-tap** — briefly releases forward after each landed hit to refresh knockback,
    exactly like the manual technique.
42. **Crit boost** — gives you the upward hop on the tick you attack from the ground, so
    the hit lands as a critical.

### AUTOFIGHT — the auto-build family (crystal, surround, trap, hole, web)
43. **Auto crystal** — basic loop: finds a spot at/next to the target's feet, places
    obsidian when the spot is empty, parks an end crystal on it, breaks it when it exists.
    Refuses to run below 10 hearts. Flagged honestly: no damage calculation, no
    surround-aware placement — it is the simple version.
44. **Surround** — fills the eight blocks around your feet with obsidian (hotbar selection
    is automatic; tells you when you are out of obsidian).
45. **Auto trap** — boxes the nearest player within 4.5 blocks: four sides at feet, four
    sides at head, one on top.
46. **Hole filler** — scans six blocks out for 1×1 holes (air with a floor and four solid
    sides) and plugs the first one it finds.
47. **Auto web** — drops a cobweb on the nearest player's feet block while it is air.

### MOVE — movement assistance
48. **Fly** — flips the vanilla abilities flags the way creative does (mayfly + flying),
    so you fly with normal flight controls; restores the flags when you switch it off.
    Flagged honestly: vanilla servers see the unusual movement — expect kicks where
    staff or anticheat watch.
49. **High jump** — boosts your first upward motion each jump by half again.
50. **Safe walk** — cancels horizontal movement at the edge of a block so you cannot walk
    off (the classic edge guard; the scaffold companion).

### TRAPS — spring it when they step wrong
One trap profile, armed with `T` or the dashboard. All four triggers and all three actions
are client-legit: alerts are your own chat/actionbar, activations are normal right-clicks,
throws are normal use-item.
51. **Trigger: player on block** — set a block from the crosshair; fires when any other
    player's box touches that block expanded by the trigger radius (1–4).
52. **Trigger: pressure plate** — watch a placed plate; fires the moment its `powered`
    state flips true — a real redstone signal read straight from the block state.
53. **Trigger: approach** — fires when any player comes within radius × 4 blocks of the
    set position.
54. **Trigger: I'm hurt** — fires the moment you take damage (within 1.2 s), for
    retaliate-or-bottle reflexes.
55. **Action: alert** — actionbar banner plus a timestamped chat line naming the victim
    and position.
56. **Action: activate trap block** — right-clicks your configured lever/button/TNT the
    moment the trigger fires.
57. **Action: throw held item** — auto-faces the trigger point (plain view rotation) and
    uses the selected item: splash potions, ender pearls, snowballs, experience bottles.
58. **Cooldown** — 1/2/3/5/10 seconds between firings so it cannot spam.

### FARMS — grinders and automation
59. **Grinder monitor** — point at your farm/grinder, set the region, and watch hostile,
    passive and item counts inside it refresh twice a second (16–48 block radius).
60. **Auto bone meal** — keeps using the selected bone meal on the block under your
    crosshair while you hold the angle.
61. **Auto replant** — when the crosshair is on farmland with air above it and you are
    holding seeds (`*_seeds`), plants automatically.
62. **Auto water MLG** — tracking your own fall without any extra API: once you have
    fallen more than 6 blocks with a water bucket in the hotbar, it swaps to the bucket,
    places it on the block below you and swaps your selection back.

### WORLD — know the place
63. **Looking-at block info** (listed above in the HUD).
64. **Day counter + sunset timer** (listed above).
65. **Nearby mob density** (listed above).

### BUILD — schematic builder & waypoints
66. **Schematic builder** (`B`) — reads `config/optimise_schematic.txt` (plain
    `x y z block` lines, `#` comments, first line the structure name) and places each block
    with a normal right-click, in order, with a configurable delay between placements,
    refusing to act beyond four blocks of reach. A small hut is written on first run so you
    can see it work immediately.
67. **Placement delay** (1/2/3/5/8 ticks) — slower looks like a person, faster finishes
    the job.
68. **Waypoint manager** — add a waypoint at your feet, remove the nearest one, or clear
    all of them; stored in `config/optimise_waypoints.txt`.
69. **Reload schematic** — re-reads the file after you edit it.
70. **Death waypoint** — when you die, a `Death` waypoint is saved at that spot so you can
    find your gear.

### VISUALS — the extra overlay layer
71. **Tracers** — dashed lines from the bottom of the screen to players, hostiles and
    animals inside the ESP range, coloured by bucket.
72. **Name tags** — players and mobs within 48 blocks get a floating label with health,
    distance, and (for players) ping — drawn through walls from the same projection.
73. **Hole ESP** — outlines 1×1 holes within six blocks: green for bedrock-floor holes,
    orange for deepslate/stone floors.
74. **Pearl trajectory arc** — with an ender pearl in hand, dots trace the throw path and
    a gold marker sits where it would land.
75. **Target panel** — small box under the crosshair with the combat target's name and
    health while a combat module has a target.
76. **Logout spot markers** — red dots where players were last seen; the marker clears if
    they come back online.
77. **Notifications** — the low-health and armour notices from the HUD section, with a
    3.5-second banner and edge triggering (one notice per event, not a stream).

### TECHNIQUE GUIDE — the in-mod encyclopedia
78. **All 55 categories, 446 entries**, verbatim from the reference list: movement and
    controls, parkour, clutches, bridging, water and boats, Elytra, vehicles, fall damage,
    catches, mining, farm routes, trading, travel, structures, PvP movement, the Nether,
    the End, the overworld, fast-travel systems, teams, escape routes, harassment and
    pressure, mind games, PvP fundamentals, sword/axe/spear/mace/trident/bow/crossbow kits,
    crystal/anchor/bed/cart PvP, attribute swapping, knockback, baiting, traps, inventory
    pressure, healing, totems, gear condition, escapes, team coordination, feints,
    clicking, the five hack-client categories (49–53), ten combination chains and the
    master checklist.
79. **Browser UI** — category paging (`<cat` / `cat>`), entry paging, text paging, and a
    **search box** that jumps to the next entry containing your query; `Back` returns to
    the dashboard. Opened from the HUD tab: "Open technique guide".
80. **Honest flags in the content** — categories 49–53 (killaura, aimbot, triggers,
    movement hacks, render/world/utility) each carry a banner saying they are client-side,
    server-dependent and often bannable, and which of them Optimise actually ships.

### Under the hood
81. All switches persist to `config/optimise.properties` and load on startup — including
    trap and grinder positions and every new combat/visual toggle.
82. Waypoints persist to `config/optimise_waypoints.txt`.
83. Everything renders through one Fabric HUD element — no mixins anywhere in the mod.

## Installing

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 26.3
   (0.20.1 or newer) and Fabric API (0.170.0+26.3 or newer).
2. Drop `optimise-1.2.0.jar` into your `mods` folder.
3. Launch the game, join a world, press `#`.

## Building

```bash
./gradlew build
```

Requires JDK 25. The jar lands in `build/libs/`.

## Fair play

Optimise is client-side and server-agnostic, but that does not make every module welcome
everywhere. ESP, the builder and the traps may be against the rules of the server you
play on — check first, and when in doubt leave the modules off. The COMBAT and AUTOFIGHT
tabs go further: killaura, triggerbot and the auto clicker send ordinary attack packets,
so they *work* on vanilla servers, but automation is automation — most SMPs ban it, and
the guide says so in game. Fly, high jump and safe walk change how you move; expect
attention on servers with staff or anticheat. Nothing in this mod aims for you when its
toggles are off, and every combat-adjacent feature uses the same rotation and swing paths
your own hands would.

## License

MIT — see [LICENSE](LICENSE).
